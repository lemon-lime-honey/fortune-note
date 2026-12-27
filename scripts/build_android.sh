#!/usr/bin/env bash
set -euo pipefail

CARGO_BIN_DIR="${CARGO_HOME:-${HOME}/.cargo}/bin"
export PATH="${CARGO_BIN_DIR}:${PATH}"

# ==============================================================================
# Fortune Note - Cross-Platform Android Native Library & UniFFI Binding Builder
# ==============================================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
CRATE_DIR="${ROOT_DIR}/crates/fortune-backend"
TARGET_DIR="${CARGO_TARGET_DIR:-${ROOT_DIR}/target}"

DEFAULT_JNILIBS_DIR="${ROOT_DIR}/android/app/src/main/jniLibs"
DEFAULT_KOTLIN_DIR="${ROOT_DIR}/android/app/src/main/java"

JNILIBS_OUT="${DEFAULT_JNILIBS_DIR}"
KOTLIN_OUT="${DEFAULT_KOTLIN_DIR}"
INSTALL_TOOLS=0
SELECTED_ABIS=()
POSITIONAL=()

while [[ $# -gt 0 ]]; do
    case "$1" in
        --abi)
            if [[ $# -lt 2 ]]; then
                echo "ERROR: --abi requires an argument (arm64-v8a | armeabi-v7a | x86_64 | x86)" >&2
                exit 1
            fi
            SELECTED_ABIS+=("$2")
            shift 2
            ;;
        --install-tools)
            INSTALL_TOOLS=1
            shift
            ;;
        --jnilibs-out)
            JNILIBS_OUT="$2"
            shift 2
            ;;
        --kotlin-out)
            KOTLIN_OUT="$2"
            shift 2
            ;;
        *)
            POSITIONAL+=("$1")
            shift
            ;;
    esac
done

if [[ ${#POSITIONAL[@]} -ge 1 ]]; then
    JNILIBS_OUT="${POSITIONAL[0]}"
fi
if [[ ${#POSITIONAL[@]} -ge 2 ]]; then
    KOTLIN_OUT="${POSITIONAL[1]}"
fi
if [[ ${#SELECTED_ABIS[@]} -eq 0 ]]; then
    SELECTED_ABIS=("arm64-v8a" "armeabi-v7a" "x86_64" "x86")
fi

echo "================================================================="
echo " Building Fortune Backend for Android (UniFFI & Native Libraries)"
echo "================================================================="
echo "Root Directory       : ${ROOT_DIR}"
echo "Cargo Target Dir     : ${TARGET_DIR}"
echo "Native Output Target : ${JNILIBS_OUT}"
echo "Kotlin Output Target : ${KOTLIN_OUT}"
echo "Target ABIs          : ${SELECTED_ABIS[*]}"
echo "-----------------------------------------------------------------"

# 1. Detect Android NDK across Linux, macOS, and Windows SDK layouts
detect_latest_ndk() {
    local base_dir="$1"
    if [[ -d "${base_dir}" ]]; then
        ls -1d "${base_dir}"/* 2>/dev/null | sort -V | tail -n1 || true
    fi
}

if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
    for candidate_root in \
        "${ANDROID_HOME:-}/ndk" \
        "${ANDROID_SDK_ROOT:-}/ndk" \
        "${HOME}/Android/Sdk/ndk" \
        "${HOME}/Library/Android/sdk/ndk" \
        "${LOCALAPPDATA:-}/Android/Sdk/ndk"; do
        latest="$(detect_latest_ndk "${candidate_root}")"
        if [[ -n "${latest}" && -d "${latest}" ]]; then
            export ANDROID_NDK_HOME="${latest}"
            break
        fi
    done
fi

if [[ -z "${ANDROID_NDK_HOME:-}" || ! -d "${ANDROID_NDK_HOME}" ]]; then
    echo "ERROR: Android NDK not found." >&2
    echo "Set ANDROID_NDK_HOME or install NDK via sdkmanager (e.g. sdkmanager \"ndk;27.2.12479018\")." >&2
    exit 1
fi
echo "Using Android NDK: ${ANDROID_NDK_HOME}"

# 2. Verify cargo-ndk without silent global mutation unless --install-tools is set
if ! command -v cargo-ndk &> /dev/null; then
    if [[ "${INSTALL_TOOLS}" -eq 1 ]]; then
        echo "Installing cargo-ndk (--install-tools)..."
        cargo install cargo-ndk
    else
        echo "ERROR: cargo-ndk is not installed. Run 'cargo install cargo-ndk' or pass --install-tools." >&2
        exit 1
    fi
fi

# 3. Map selected ABIs to Rust target triples and verify installation
abi_to_rust_target() {
    case "$1" in
        arm64-v8a) echo "aarch64-linux-android" ;;
        armeabi-v7a) echo "armv7-linux-androideabi" ;;
        x86_64) echo "x86_64-linux-android" ;;
        x86) echo "i686-linux-android" ;;
        *)
            echo "ERROR: Unsupported Android ABI '$1'" >&2
            exit 1
            ;;
    esac
}

NDK_ARGS=()
INSTALLED_TARGETS="$(rustup target list --installed)"
for abi in "${SELECTED_ABIS[@]}"; do
    rust_target="$(abi_to_rust_target "${abi}")"
    NDK_ARGS+=("-t" "${abi}")
    if ! echo "${INSTALLED_TARGETS}" | grep -q "^${rust_target}$"; then
        if [[ "${INSTALL_TOOLS}" -eq 1 ]]; then
            echo "Adding rustup target: ${rust_target}"
            rustup target add "${rust_target}"
        else
            echo "ERROR: Rust target '${rust_target}' is missing. Run 'rustup target add ${rust_target}' or pass --install-tools." >&2
            exit 1
        fi
    fi
done

# 4. Build host release library for UniFFI bindings generation
UNAME_S="$(uname -s)"
case "${UNAME_S}" in
    Darwin*) HOST_LIB_NAME="libfortune_backend.dylib" ;;
    MINGW*|MSYS*|CYGWIN*) HOST_LIB_NAME="fortune_backend.dll" ;;
    *) HOST_LIB_NAME="libfortune_backend.so" ;;
esac

echo "Building host release library (${HOST_LIB_NAME}) for UniFFI bindgen..."
cargo build --manifest-path "${CRATE_DIR}/Cargo.toml" --release

HOST_LIB="${TARGET_DIR}/release/${HOST_LIB_NAME}"
if [[ ! -f "${HOST_LIB}" ]]; then
    echo "ERROR: Host release library not found at ${HOST_LIB}" >&2
    exit 1
fi

# 5. Generate Kotlin bindings
echo "Generating Kotlin bindings via uniffi-bindgen..."
mkdir -p "${KOTLIN_OUT}"
cargo run --manifest-path "${CRATE_DIR}/Cargo.toml" \
    --features cli \
    --bin uniffi-bindgen -- \
    generate "${HOST_LIB}" \
    --language kotlin \
    --no-format \
    --out-dir "${KOTLIN_OUT}"

# 6. Cross-compile for selected Android ABIs using cargo-ndk
echo "Compiling Android native libraries (.so) for ABIs: ${SELECTED_ABIS[*]}..."
mkdir -p "${JNILIBS_OUT}"

cargo ndk \
    --manifest-path "${CRATE_DIR}/Cargo.toml" \
    "${NDK_ARGS[@]}" \
    -o "${JNILIBS_OUT}" \
    build --release

echo "================================================================="
echo " SUCCESS: Android native libraries and Kotlin bindings built."
echo " JNI Libraries : ${JNILIBS_OUT}"
echo " Kotlin Source : ${KOTLIN_OUT}"
echo "================================================================="
