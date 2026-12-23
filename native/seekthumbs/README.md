# Seek thumbnails, native part

A thin JNI wrapper around [AIOStreams/media](https://github.com/AIOStreams/media) by Viren070 (AGPL-3.0-only, like this folder). It reads a film's index over HTTP ranges, fetches one keyframe and decodes it with the FFmpeg that ships with mpv-android-lib. The Kotlin side is `NuvioCSeekThumbs.kt`.

- Built library: `app/src/main/jniLibs/armeabi-v7a/`. Rebuild with `build.sh` after any change here.
- FFmpeg is found at run time and must be libavcodec 59 to 66 (mpv-android-lib 0.2.2 has 63). Check this when that library is updated.
- Test on a real file: `SEEK_FILE=film.mkv cargo test --release -- --nocapture`.
