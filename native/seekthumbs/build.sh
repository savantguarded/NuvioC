#!/usr/bin/env bash
# Rebuilds app/src/main/jniLibs/armeabi-v7a/libnuvio_c_seekthumbs.so. Needs Rust and an Android NDK (r29 used):
#   ANDROID_NDK=/path/to/android-ndk-r29 native/seekthumbs/build.sh
set -euo pipefail
cd "$(dirname "$0")"
bin="$ANDROID_NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
target=armv7-linux-androideabi
rustup target add "$target"
export CC_armv7_linux_androideabi="$bin/armv7a-linux-androideabi24-clang"
export AR_armv7_linux_androideabi="$bin/llvm-ar"
export CARGO_TARGET_ARMV7_LINUX_ANDROIDEABI_LINKER="$CC_armv7_linux_androideabi"
cargo build --release --locked --target "$target"
install -Dm644 "target/$target/release/libnuvio_c_seekthumbs.so" ../../app/src/main/jniLibs/armeabi-v7a/libnuvio_c_seekthumbs.so
