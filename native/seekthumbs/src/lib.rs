//! JNI for `com.nuvio.tv.core.nuvioc.NuvioCSeekThumbsNative`. Every call blocks and does one thing; which picture is
//! wanted, when to stop and what to keep is decided in Kotlin (`NuvioCSeekThumbs.kt`).

use std::collections::HashMap;
use std::panic::{AssertUnwindSafe, catch_unwind};
use std::sync::Mutex;
use std::sync::atomic::{AtomicBool, Ordering};
use std::time::Duration;

use aiostreams_container::Options;
use aiostreams_thumbs::{Renderer, Settings, Source};
use jni::JNIEnv;
use jni::objects::{JClass, JObjectArray, JString};
use jni::sys::{jboolean, jbyteArray, jint, jlong, jlongArray};

pub struct File {
    /// One per download that may run at the same time.
    sources: Vec<Mutex<Source>>,
    times: Vec<i64>,
    renderer: Mutex<Renderer>,
    /// Whether the decoders were made while the film played.
    playing: AtomicBool,
    /// Keyframes downloaded and not yet made, by their index.
    packets: Mutex<HashMap<usize, Vec<u8>>>,
}

impl File {
    pub fn open(url: &str, headers: Vec<(String, String)>, width: usize) -> Result<File, String> {
        let options = Options {
            headers,
            timeout: Duration::from_secs(12),
            connect_timeout: Duration::from_secs(6),
            ..Options::default()
        };
        let source = Source::open(url, options).map_err(text)?;
        // Two decoders only ever hold half a picture each, which takes less memory than one that holds it all.
        let settings = Settings { width, workers: 2, ..Settings::default() };
        let renderer = source.renderer(settings);
        let times = source.keyframes().entries.iter().map(|k| k.time_ms as i64).collect();
        let second = source.fork();
        Ok(File {
            sources: vec![Mutex::new(source), Mutex::new(second)],
            times,
            renderer: Mutex::new(renderer),
            playing: AtomicBool::new(false),
            packets: Mutex::new(HashMap::new()),
        })
    }

    pub fn times(&self) -> &[i64] {
        &self.times
    }

    /// How tall every picture of this file is; the width is the one asked for.
    pub fn height(&self) -> usize {
        lock(&self.renderer).height()
    }

    /// Downloads one keyframe and keeps it for `render`. Two threads may be in here at once.
    pub fn fetch(&self, index: usize) -> Result<(), String> {
        if index >= self.times.len() {
            return Err("no such keyframe".into());
        }
        let mut source = self.sources.iter().find_map(|s| s.try_lock().ok()).unwrap_or_else(|| lock(&self.sources[0]));
        let packet = source.packet(index).map_err(text)?;
        lock(&self.packets).insert(index, packet);
        Ok(())
    }

    /// The JPEG of a keyframe fetched before.
    pub fn render(&self, index: usize) -> Result<Vec<u8>, String> {
        let packet = lock(&self.packets).remove(&index).ok_or("nothing fetched")?;
        lock(&self.renderer).render(&packet).map_err(text)
    }

    /// Sets the calling thread's priority, and the decoders' with it.
    pub fn yield_to_playback(&self, playing: bool) {
        below_playback(playing);
        if self.playing.swap(playing, Ordering::Relaxed) != playing {
            lock(&self.renderer).release();
        }
    }

    /// Forgets a keyframe that is no longer wanted.
    pub fn discard(&self, index: usize) {
        lock(&self.packets).remove(&index);
    }

    pub fn release(&self) {
        lock(&self.packets).clear();
        lock(&self.renderer).release();
        purge();
    }
}

/// `is_transient` errors are the network's: Kotlin tells them from a file without pictures by the prefix.
fn text(e: aiostreams_thumbs::Error) -> String {
    if e.is_transient() { format!("net: {e}") } else { format!("file: {e}") }
}

fn lock<T>(m: &Mutex<T>) -> std::sync::MutexGuard<'_, T> {
    m.lock().unwrap_or_else(|e| e.into_inner())
}

/// Just below playback while the film is paused, far below it while it plays on (a Watch Party): with a software video
/// decoder both share the processor. The decoders' own threads take the priority of the thread that makes them.
fn below_playback(playing: bool) {
    #[cfg(unix)]
    unsafe {
        libc::setpriority(libc::PRIO_PROCESS, 0, if playing { 17 } else { 4 });
    }
}

/// Hands freed memory back to the system at once (M_PURGE; ignored before Android 9).
fn purge() {
    #[cfg(target_os = "android")]
    unsafe {
        unsafe extern "C" {
            fn mallopt(param: libc::c_int, value: libc::c_int) -> libc::c_int;
        }
        mallopt(-101, 0);
    }
}

/// Runs `f`, turning an error or a panic into an IOException: a bad file must never take the app down.
fn guarded<T>(env: &mut JNIEnv, or: T, f: impl FnOnce(&mut JNIEnv) -> Result<T, String>) -> T {
    let result = catch_unwind(AssertUnwindSafe(|| f(env))).unwrap_or_else(|_| Err("file: panic".into()));
    result.unwrap_or_else(|e| {
        let _ = env.throw_new("java/io/IOException", e);
        or
    })
}

fn file<'a>(handle: jlong) -> Result<&'a File, String> {
    unsafe { (handle as *const File).as_ref() }.ok_or_else(|| "file: closed".into())
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_open(
    mut env: JNIEnv, _class: JClass, url: JString, headers: JObjectArray, width: jint,
) -> jlong {
    guarded(&mut env, 0, |env| {
        let e = |e: jni::errors::Error| format!("file: {e}");
        let url: String = env.get_string(&url).map_err(e)?.into();
        let count = env.get_array_length(&headers).map_err(e)?;
        let mut flat = Vec::with_capacity(count as usize);
        for i in 0..count {
            let item = JString::from(env.get_object_array_element(&headers, i).map_err(e)?);
            flat.push(String::from(env.get_string(&item).map_err(e)?));
        }
        let headers = flat.chunks_exact(2).map(|p| (p[0].clone(), p[1].clone())).collect();
        Ok(Box::into_raw(Box::new(File::open(&url, headers, width as usize)?)) as jlong)
    })
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_times(
    mut env: JNIEnv, _class: JClass, handle: jlong,
) -> jlongArray {
    guarded(&mut env, std::ptr::null_mut(), |env| {
        let times = file(handle)?.times();
        let array = env.new_long_array(times.len() as i32).map_err(|e| format!("file: {e}"))?;
        env.set_long_array_region(&array, 0, times).map_err(|e| format!("file: {e}"))?;
        Ok(array.into_raw())
    })
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_height(
    mut env: JNIEnv, _class: JClass, handle: jlong,
) -> jint {
    guarded(&mut env, 0, |_| Ok(file(handle)?.height() as jint))
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_fetch(
    mut env: JNIEnv, _class: JClass, handle: jlong, index: jint,
) {
    guarded(&mut env, (), |_| file(handle)?.fetch(index.max(0) as usize))
}

/// Call on a thread of its own: it moves that thread below playback.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_render(
    mut env: JNIEnv, _class: JClass, handle: jlong, index: jint, playing: jboolean,
) -> jbyteArray {
    guarded(&mut env, std::ptr::null_mut(), |env| {
        file(handle)?.yield_to_playback(playing != 0);
        let jpeg = file(handle)?.render(index.max(0) as usize)?;
        Ok(env.byte_array_from_slice(&jpeg).map_err(|e| format!("file: {e}"))?.into_raw())
    })
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_discard(
    mut env: JNIEnv, _class: JClass, handle: jlong, index: jint,
) {
    guarded(&mut env, (), |_| {
        file(handle)?.discard(index.max(0) as usize);
        Ok(())
    })
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_release(
    mut env: JNIEnv, _class: JClass, handle: jlong,
) {
    guarded(&mut env, (), |_| {
        file(handle)?.release();
        Ok(())
    })
}

/// The handle must not be used again, by any thread.
#[unsafe(no_mangle)]
pub extern "system" fn Java_com_nuvio_tv_core_nuvioc_NuvioCSeekThumbsNative_close(
    _env: JNIEnv, _class: JClass, handle: jlong,
) {
    if handle != 0 {
        drop(unsafe { Box::from_raw(handle as *mut File) });
        purge();
    }
}
