#!/bin/sh
# console-device: Linux-native device controls (replaces the old Console:API).
#
# Most operations use Android system tools that are bind-mounted at /system inside the
# Ubuntu container. USB/ADB use the Linux-native `adb`, `fastboot` and `lsusb` tools,
# which are installed automatically on first shell start.

SYS=/system/bin

usage() {
    cat <<'EOF'
Usage: console-device <command> [args]

Commands:
  battery                     Show battery status (dumpsys battery)
  clipboard get               Read the clipboard
  clipboard set <text>        Write the clipboard
  notify <title> <body>       Post a notification
  vibrate [ms]                Vibrate the device
  wifi                        Wi-Fi status
  brightness <0-255>          Set screen brightness
  screenshot <file>           Capture the screen to <file>
  display                     Show display info
  usb                         List USB devices (lsusb) and /dev/bus/usb
  adb <args...>               Run adb (e.g. console-device adb devices)
  fastboot <args...>          Run fastboot
EOF
}

case "$1" in
    battery)
        exec "$SYS/dumpsys" battery
        ;;
    clipboard)
        case "$2" in
            get) exec "$SYS/cmd" clipboard get ;;
            set)
                shift 2
                printf '%s' "$*" | exec "$SYS/cmd" clipboard set
                ;;
            *) usage ;;
        esac
        ;;
    notify)
        shift
        title="${1:-Console}"
        shift || true
        exec "$SYS/cmd" notification post -t "$title" console "$*"
        ;;
    vibrate)
        ms="${2:-200}"
        exec "$SYS/cmd" vibrator vibrate "$ms"
        ;;
    wifi)
        exec "$SYS/cmd" wifi status
        ;;
    brightness)
        [ -z "$2" ] && usage
        exec "$SYS/settings" put system screen_brightness "$2"
        ;;
    screenshot)
        [ -z "$2" ] && usage
        exec "$SYS/screencap" -p "$2"
        ;;
    display)
        exec "$SYS/dumpsys" display
        ;;
    usb)
        command -v lsusb >/dev/null 2>&1 && lsusb
        echo "--- /dev/bus/usb ---"
        ls -l /dev/bus/usb 2>/dev/null || echo "no /dev/bus/usb (USB host access needs root/adb)"
        ;;
    adb)
        shift
        exec adb "$@"
        ;;
    fastboot)
        shift
        exec fastboot "$@"
        ;;
    *)
        usage
        ;;
esac
