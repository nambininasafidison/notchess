#!/usr/bin/env bash
# Builds Stockfish from its official sources, at a pinned and verified version.
#
#   tools/build-stockfish.sh           for the Android app (needs the NDK):
#                                        app/src/main/jniLibs/<abi>/libstockfish.so
#                                        app/src/main/assets/nnue/<network>.nnue
#   tools/build-stockfish.sh --host    for this computer, used by the :core tests:
#                                        build/stockfish-host/stockfish (+ the network)
#                                        (SF_HOST_ARCH=native for a faster binary)
#
# The NNUE network (~98 MB) is not embedded in the binary: the app copies it once to
# its private folder and launches Stockfish from there, where it finds it.
set -euo pipefail

SF_TAG="sf_19"
SF_COMMIT="edb0d9db6731067ec50ce619ff372b463bc4dd5d"
NET="nn-1a298aa575a0.nnue"
NET_SHA256="1a298aa575a085434d29027978dc36867fe9c5bcea9376654b7a8eba1e52dfc2"
ANDROID_API=26
ABIS=(arm64-v8a armeabi-v7a x86_64)

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$ROOT/build/stockfish-src"
NET_CACHE="$ROOT/build/stockfish-net/$NET"
JOBS="$(getconf _NPROCESSORS_ONLN 2>/dev/null || echo 2)"

say() { printf '\033[1m» %s\033[0m\n' "$*"; }
die() { printf 'Error: %s\n' "$*" >&2; exit 1; }

sha256_of() {
  if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1" | cut -d' ' -f1; else shasum -a 256 "$1" | cut -d' ' -f1; fi
}

fetch_source() {
  if [ ! -d "$WORK/.git" ]; then
    say "Stockfish sources ($SF_TAG)"
    rm -rf "$WORK"
    git clone --quiet --depth 1 --branch "$SF_TAG" https://github.com/official-stockfish/Stockfish.git "$WORK"
  fi
  local actual
  actual="$(git -C "$WORK" rev-parse HEAD)"
  [ "$actual" = "$SF_COMMIT" ] || die "the $SF_TAG sources do not match the expected commit ($actual)"
}

fetch_net() {
  if [ -f "$NET_CACHE" ] && [ "$(sha256_of "$NET_CACHE")" = "$NET_SHA256" ]; then return; fi
  say "NNUE network $NET"
  mkdir -p "$(dirname "$NET_CACHE")"
  local url
  for url in \
    "https://tests.stockfishchess.org/api/nn/$NET" \
    "https://media.githubusercontent.com/media/official-stockfish/networks/master/$NET"; do
    if curl -fsSL --retry 3 --max-time 600 -o "$NET_CACHE.part" "$url" &&
      [ "$(sha256_of "$NET_CACHE.part")" = "$NET_SHA256" ]; then
      mv "$NET_CACHE.part" "$NET_CACHE"
      return
    fi
    echo "  failed from $url"
  done
  rm -f "$NET_CACHE.part"
  die "could not download a valid $NET network"
}

# build <ARCH> <COMP> <compiler or empty> <EXTRALDFLAGS> <destination>
build() {
  local arch="$1" comp="$2" cxx="$3" ldflags="$4" out="$5"
  local args=(ARCH="$arch" COMP="$comp" EXTRACXXFLAGS="-DNNUE_EMBEDDING_OFF" EXTRALDFLAGS="$ldflags")
  [ -n "$cxx" ] && args+=(COMPCXX="$cxx")
  make -C "$WORK/src" clean >/dev/null
  # The Makefile checks the network before building: give it the one already verified.
  cp "$NET_CACHE" "$WORK/src/$NET"
  make -C "$WORK/src" -j"$JOBS" build "${args[@]}" >"$WORK/build-$arch.log" 2>&1 ||
    { tail -40 "$WORK/build-$arch.log"; die "the $arch build failed"; }
  make -C "$WORK/src" strip "${args[@]}" >/dev/null 2>&1 || true
  mkdir -p "$(dirname "$out")"
  cp "$WORK/src/stockfish" "$out"
  chmod 755 "$out"
}

find_ndk() {
  local ndk="${ANDROID_NDK_HOME:-${ANDROID_NDK_LATEST_HOME:-${ANDROID_NDK_ROOT:-}}}"
  if [ -z "$ndk" ] && [ -d "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/nonexistent}}/ndk" ]; then
    ndk="$(ls -d "${ANDROID_HOME:-$ANDROID_SDK_ROOT}"/ndk/* | sort -V | tail -1)"
  fi
  [ -n "$ndk" ] && [ -d "$ndk" ] || die "Android NDK not found (ANDROID_NDK_HOME)"
  local host
  case "$(uname -s)" in
    Darwin) host="darwin-x86_64" ;;
    *) host="linux-x86_64" ;;
  esac
  echo "$ndk/toolchains/llvm/prebuilt/$host/bin"
}

build_android() {
  local toolchain
  toolchain="$(find_ndk)"
  export PATH="$toolchain:$PATH"
  local libs="$ROOT/app/src/main/jniLibs"
  local page16k="-Wl,-z,max-page-size=16384"
  for abi in "${ABIS[@]}"; do
    say "Stockfish for $abi (Android $ANDROID_API+)"
    case "$abi" in
      arm64-v8a) build armv8 ndk "aarch64-linux-android${ANDROID_API}-clang++" "$page16k" "$libs/$abi/libstockfish.so" ;;
      armeabi-v7a) build armv7-neon ndk "armv7a-linux-androideabi${ANDROID_API}-clang++" "" "$libs/$abi/libstockfish.so" ;;
      x86_64) build x86-64-sse41-popcnt ndk "x86_64-linux-android${ANDROID_API}-clang++" "$page16k" "$libs/$abi/libstockfish.so" ;;
      *) die "unknown ABI: $abi" ;;
    esac
  done
  local assets="$ROOT/app/src/main/assets"
  mkdir -p "$assets/nnue" "$assets/licenses"
  rm -f "$assets"/nnue/*.nnue
  cp "$NET_CACHE" "$assets/nnue/$NET"
  cp "$WORK/Copying.txt" "$assets/licenses/stockfish-COPYING.txt"
  say "Ready: $(du -sh "$libs" | cut -f1) of binaries, network $(du -h "$assets/nnue/$NET" | cut -f1)"
}

build_host() {
  local out="$ROOT/build/stockfish-host"
  # Portable binary by default: CI caches it and runs it again on other machines.
  local arch="${SF_HOST_ARCH:-}"
  if [ -z "$arch" ]; then
    case "$(uname -m)" in
      x86_64 | amd64) arch="x86-64-sse41-popcnt" ;;
      *) arch="native" ;;
    esac
  fi
  local comp="gcc"
  [ "$(uname -s)" = "Darwin" ] && comp="clang"
  say "Stockfish for this computer ($arch)"
  build "$arch" "$comp" "" "" "$out/stockfish"
  cp "$NET_CACHE" "$out/$NET"
  "$out/stockfish" <<<"quit" | head -1
}

case "${1:-}" in
  --host) fetch_source; fetch_net; build_host ;;
  --source-only) fetch_source ;;
  "") fetch_source; fetch_net; build_android ;;
  *) die "usage: $0 [--host]" ;;
esac
