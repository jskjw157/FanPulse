#!/bin/sh
# Android-only local API forwarding. Set ANDROID_SERIAL when selecting among devices.
set -eu

project_dir="$(CDPATH='' cd "$(dirname "$0")" && pwd)"
device_file="$project_dir/.gradle/fanpulse-debug-device"
mode="${1:-}"
usage() {
    echo "사용법: sh connect-local.sh [--enable-debug | --disable-debug | --watch | --status]" >&2
    exit 2
}

[ "$#" -le 1 ] || usage
case "$mode" in
    --disable-debug)
        if [ -f "$device_file" ]; then : > "$device_file"; fi
        echo "이 프로젝트의 Debug 빌드 자동 연결을 해제했습니다. 기존 포트 전달은 유지됩니다."
        exit 0 ;;
    --auto)
        # The per-user LaunchAgent runs an installed copy, outside the checkout.
        # Read the registration on every tick and never fall back to a different phone.
        device_file="${FANPULSE_DEVICE_FILE:?missing registration path}"
        [ -s "$device_file" ] || exit 0
        ;;
    ''|--enable-debug|--watch|--status|--debug) ;;
    *) usage ;;
esac

adb_path="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Library/Android/sdk}}/platform-tools/adb"
if command -v adb >/dev/null 2>&1; then adb_path="$(command -v adb)"; fi
if [ ! -x "$adb_path" ]; then
    echo "Android SDK platform-tools의 adb를 찾을 수 없습니다." >&2
    exit 1
fi

check_fanpulse_api() {
    curl --noproxy '*' -fsS --max-time 4 http://127.0.0.1:8080/api/v1/auth/me 2>/dev/null |
        grep -Eq '"authenticated"[[:space:]]*:[[:space:]]*false[[:space:]]*[,}]'
}

# USB and paired Wi-Fi transports may have different names after a reconnect.
# Only consider the registered physical device, never the first available device.
find_device() {
    # adb separates the serial and state with a tab. A Wi-Fi service name can
    # contain spaces after an mDNS collision, e.g. "adb-ID-key (2)._adb-tls-connect._tcp".
    "$adb_path" devices | awk -F '\t' -v id="$device_id" '
        $2 == "device" && ($1 == id ||
            (index($1, "adb-" id "-") == 1 && $1 ~ /[.]_adb-tls-connect[.]_tcp$/)) {
            print $1; exit
        }'
}

connect_fanpulse_device() {
    if [ -z "$serial" ]; then
        echo "등록한 기기가 연결되지 않았습니다. USB 또는 무선 디버깅을 확인해 주세요." >&2
        return 1
    fi
    routes="$("$adb_path" -s "$serial" reverse --list)" || return 1
    target="$(printf '%s\n' "$routes" | awk '$2 == "tcp:8080" {print $3}' | tr -d '\r')"
    if [ -n "$target" ] && [ "$target" != tcp:8080 ]; then
        echo "기기 8080이 다른 포트에 연결되어 있어 기존 설정을 유지합니다." >&2
        return 1
    fi
    # The background job only maintains ADB. Interactive checks must also
    # probe the Mac because the route survives Docker Desktop shutting down.
    if [ "$target" = tcp:8080 ] && [ "$mode" = --auto ]; then return 0; fi
    if [ "$mode" = --auto ]; then
        actual_id="$("$adb_path" -s "$serial" shell getprop ro.serialno | tr -d '\r')"
        [ "$actual_id" = "$device_id" ] || return 1
    fi
    if ! check_fanpulse_api; then
        if [ "$target" = tcp:8080 ]; then
            echo "기기 포트 전달은 설정되어 있지만 맥의 FanPulse API가 응답하지 않습니다." >&2
        else
            echo "맥의 8080에서 FanPulse API 응답을 확인하지 못했습니다." >&2
        fi
        if [ -d /Applications/Docker.app ] && [ ! -S "$HOME/.docker/run/docker.sock" ]; then
            echo "Docker Desktop 연결을 찾지 못했습니다. 맥에서 Docker Desktop을 실행해 주세요." >&2
        else
            echo "Docker에서 fanpulse-postgres와 fanpulse-spring의 실행 상태를 확인해 주세요." >&2
        fi
        return 1
    fi
    if [ "$target" = tcp:8080 ]; then return 0; fi
    if [ "$mode" = --status ]; then
        echo "FanPulse API 정상, 기기 8080 포트 전달 없음" >&2
        return 1
    fi
    "$adb_path" -s "$serial" reverse --no-rebind tcp:8080 tcp:8080 >/dev/null || return 1
    echo "FanPulse 기기 포트 전달을 복구했습니다 (8080)."
}

device_id=""
if [ -s "$device_file" ]; then device_id="$(cat "$device_file")"; fi
case "$mode" in
    --enable-debug)
        serial="$("$adb_path" get-serialno)"
        device_id="$("$adb_path" -s "$serial" shell getprop ro.serialno | tr -d '\r')"
        case "$device_id" in
            ''|unknown|*[!A-Za-z0-9_.-]*) echo "기기 식별자를 확인할 수 없습니다." >&2; exit 1 ;;
        esac
        case "$serial" in
            "$device_id"|adb-"$device_id"-*._adb-tls-connect._tcp) ;;
            *) echo "USB 또는 페어링된 무선 디버깅으로 실기기를 연결해 주세요." >&2; exit 1 ;;
        esac
        umask 077
        mkdir -p "$project_dir/.gradle"
        printf '%s\n' "$device_id" > "$device_file"
        echo "현재 기기를 이 프로젝트의 Debug 빌드 자동 연결 대상으로 등록했습니다."
        ;;
    --auto)
        [ -n "$device_id" ] || exit 0
        serial="$(find_device)"
        [ -n "$serial" ] || exit 0
        connect_fanpulse_device
        exit 0
        ;;
    --debug|--status|--watch)
        if [ -n "$device_id" ]; then
            serial="$(find_device)"
        elif [ "$mode" = --debug ]; then
            exit 0
        else
            serial="$("$adb_path" get-serialno)"
        fi
        if [ "$mode" = --status ]; then
            if [ -n "$device_id" ]; then echo "Debug 자동 연결 켜짐"; else echo "Debug 자동 연결 꺼짐"; fi
            if [ -n "$device_id" ] && launchctl print "gui/$(id -u)/com.aos.fanpulse.adb-reverse" >/dev/null 2>&1; then
                echo "맥 로그인 후 8080 자동 복구 켜짐 (10초 간격)"
            fi
        fi
        ;;
    '') serial="$("$adb_path" get-serialno)" ;;
esac

if [ "$mode" = --watch ]; then
    echo "기기 연결과 포트 전달을 확인합니다. 종료하려면 Ctrl+C를 누르세요."
    previous=""
    while :; do
        if [ -n "$device_id" ]; then serial="$(find_device)"; fi
        if message="$(connect_fanpulse_device 2>&1)"; then
            message="FanPulse 로컬 API 및 기기 8080 포트 전달 정상"
        fi
        if [ "$message" != "$previous" ]; then echo "$message"; previous="$message"; fi
        sleep 5
    done
fi
connect_fanpulse_device
echo "FanPulse 로컬 API 및 ADB 포트 연결을 확인했습니다."
