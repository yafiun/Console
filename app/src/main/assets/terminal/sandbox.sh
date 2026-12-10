# shellcheck disable=SC2034
force_color_prompt=yes

if [ -z "$TMPDIR" ]; then TMPDIR="${TMP_DIR:-$PRIVATE_DIR/files/.terminal-tmp}"; fi
export TMPDIR
mkdir -p "$TMPDIR" 2>/dev/null || true

ARGS="--kill-on-exit"
ARGS="$ARGS -w /home"

for system_mnt in /apex /odm /product /system /system_ext /vendor \
 /linkerconfig/ld.config.txt \
 /linkerconfig/com.android.art/ld.config.txt \
 /plat_property_contexts /property_contexts; do

 if [ -e "$system_mnt" ]; then
  system_mnt=$(realpath "$system_mnt")
  ARGS="$ARGS -b ${system_mnt}"
 fi
done
unset system_mnt

ARGS="$ARGS -b /sdcard"
ARGS="$ARGS -b /storage"
ARGS="$ARGS -b /dev"
ARGS="$ARGS -b /data"
ARGS="$ARGS -b /dev/urandom:/dev/random"
ARGS="$ARGS -b /proc"
ARGS="$ARGS -b $HOST_HOME:/home"
ARGS="$ARGS -b $HOST_HOME:/root"
ARGS="$ARGS -b $PRIVATE_DIR"
ARGS="$ARGS -b /sys"

if [ -e "/proc/self/fd" ]; then
  ARGS="$ARGS -b /proc/self/fd:/dev/fd"
fi

# Only bind stdin/stdout/stderr when the descriptor resolves to a real path.
# During a non-interactive setup they are pipes (pipe:[...]) and proot cannot
# sanitize them, which produced "can't sanitize binding" warnings.
for fd in 0 1 2; do
  fd_target="$(readlink "/proc/self/fd/$fd" 2>/dev/null)"
  case "$fd_target" in
    /*)
      case "$fd" in 0) fd_name=stdin; ;; 1) fd_name=stdout; ;; 2) fd_name=stderr; ;; esac
      ARGS="$ARGS -b /proc/self/fd/$fd:/dev/$fd_name"
      ;;
  esac
done

if [ ! -d "$ROOTFS/tmp" ]; then
 mkdir -p "$ROOTFS/tmp"
 chmod 1777 "$ROOTFS/tmp"
fi

ARGS="$ARGS -b $ROOTFS/tmp:/dev/shm"

ARGS="$ARGS -r $ROOTFS"
ARGS="$ARGS -0"
ARGS="$ARGS --link2symlink"
ARGS="$ARGS --sysvipc"
ARGS="$ARGS -L"

chmod -R +x "$SCRIPTS_DIR" 2>/dev/null || true

if [ $# -gt 0 ]; then
    /system/bin/env -i \
        LD_LIBRARY_PATH="$NATIVE_LIB_DIR" \
        "PROOT_LOADER=$PROOT_LOADER" \
        "PROOT_LOADER_32=$PROOT_LOADER_32" \
        "PROOT_TMP_DIR=$PROOT_TMP_DIR" \
        HOME=/home USER=root LOGNAME=root SHELL=/bin/bash TERM=xterm-256color LANG=C.UTF-8 \
        PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin \
        "CONSOLE_DNS_SERVERS=$CONSOLE_DNS_SERVERS" \
        "SCRIPTS_DIR=$SCRIPTS_DIR" \
        "PRIVATE_DIR=$PRIVATE_DIR" \
        "WKDIR=$WKDIR" \
        "$LINKER" "$PROOT" $ARGS /bin/bash --rcfile "$SCRIPTS_DIR/init" -i -c "$*"
else
    /system/bin/env -i \
        LD_LIBRARY_PATH="$NATIVE_LIB_DIR" \
        "PROOT_LOADER=$PROOT_LOADER" \
        "PROOT_LOADER_32=$PROOT_LOADER_32" \
        "PROOT_TMP_DIR=$PROOT_TMP_DIR" \
        HOME=/home USER=root LOGNAME=root SHELL=/bin/bash TERM=xterm-256color LANG=C.UTF-8 \
        PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin \
        "CONSOLE_DNS_SERVERS=$CONSOLE_DNS_SERVERS" \
        "SCRIPTS_DIR=$SCRIPTS_DIR" \
        "PRIVATE_DIR=$PRIVATE_DIR" \
        "WKDIR=$WKDIR" \
        "$LINKER" "$PROOT" $ARGS /bin/bash --rcfile "$SCRIPTS_DIR/init" -i
fi
