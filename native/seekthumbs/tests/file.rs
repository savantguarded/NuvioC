//! `SEEK_FILE=<url or path> cargo test --release -- --nocapture`: opens a real file and saves one picture.
use nuvio_c_seekthumbs::File;

#[test]
fn makes_a_picture() {
    let Ok(url) = std::env::var("SEEK_FILE") else { return };
    let file = File::open(&url, vec![], 480).unwrap();
    let times = file.times();
    assert!(times.windows(2).all(|w| w[0] < w[1]));
    let t = std::time::Instant::now();
    for i in [times.len() / 3, times.len() / 2] {
        // two downloads at once, and the first is not lost
        std::thread::scope(|s| {
            s.spawn(|| file.fetch(i).unwrap());
            s.spawn(|| file.fetch(i + 1).unwrap());
        });
        let jpeg = file.render(i).unwrap();
        file.discard(i + 1);
        assert_eq!(&jpeg[..2], &[0xFF, 0xD8]);
        std::fs::write(std::env::temp_dir().join("seek.jpg"), jpeg).unwrap();
    }
    println!("{} keyframes, two pictures in {:?}", times.len(), t.elapsed());
    assert!(file.render(0).is_err());
    file.release();
    assert!(file.fetch(times.len()).is_err());
}

#[test]
fn a_missing_file_is_an_error() {
    assert!(File::open("http://127.0.0.1:9/none.mkv", vec![], 480).err().unwrap().starts_with("net: "));
}
