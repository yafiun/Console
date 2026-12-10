set -e

if [ -z "$TMPDIR" ]; then TMPDIR="${TMP_DIR:-$PRIVATE_DIR/files/.terminal-tmp}"; fi
export TMPDIR
mkdir -p "$TMPDIR" 2>/dev/null || true

source "$SCRIPTS_DIR/utils"

info "Extracting the Linux root filesystem..."

DEGRADED_MARKER="$PRIVATE_DIR/.sandbox_degraded"
COMMAND="(mkdir -p '$ROOTFS' && cd '$ROOTFS' && tar -xzf '$TMP_DIR/sandbox.tar.gz')"

# Some Android app-data filesystems do not allow hard links. Probe first and use the
# link2symlink helper when needed (it emulates hard links as symlinks).
HL_OK=0
rm -f "$TMP_DIR/.hl_probe" "$TMP_DIR/.hl_probe2"
: > "$TMP_DIR/.hl_probe"
if ln "$TMP_DIR/.hl_probe" "$TMP_DIR/.hl_probe2" 2>/dev/null; then
    HL_OK=1
fi
rm -f "$TMP_DIR/.hl_probe" "$TMP_DIR/.hl_probe2"

set +e
if [ "$HL_OK" -eq 1 ]; then
    /system/bin/sh -c "$COMMAND"
else
    info "Hard links are not supported here; using link2symlink emulation."
    LD_PRELOAD="$NATIVE_LIB_DIR/liblink2symlink.so" /system/bin/sh -c "$COMMAND"
fi
ret=$?
unset LD_PRELOAD
set -e

if [ "$ret" -ne 0 ]; then
    warn "Extraction failed (exit code $ret), trying proot extraction..."

    ARGS="--kill-on-exit -w /"
    for mnt in /system /system_ext /product /vendor /apex /odm /dev /proc /sys /data /sdcard /storage "$PRIVATE_DIR"; do
        [ -e "$mnt" ] && ARGS="$ARGS -b $mnt"
    done
    [ -e /dev/urandom ] && ARGS="$ARGS -b /dev/urandom:/dev/random"

    set +e
    timeout 120 env LD_LIBRARY_PATH="$NATIVE_LIB_DIR" "$LINKER" "$PROOT" $ARGS -r / -0 --link2symlink --sysvipc -L /system/bin/sh -c "$COMMAND"
    ret=$?
    set -e

    if [ "$ret" -ne 0 ]; then
        warn "Extraction failed (exit code $ret), continuing in degraded mode"
        warn "The Linux environment may be incomplete and some features may not work"
        touch "$DEGRADED_MARKER"
    fi
fi

if [ ! -x "$ROOTFS/bin/bash" ] && [ ! -x "$ROOTFS/usr/bin/bash" ]; then
    error "Linux root filesystem is incomplete (bash not found)"
    exit 1
fi

echo "@@PROGRESS:0.70"

SANDBOX_DIR="$ROOTFS"

info "Setting up the Linux container..."

if [ -z "$DNS_SERVERS" ]; then
    DNS_SERVERS="8.8.8.8 1.1.1.1 9.9.9.9"
fi

hosts="127.0.0.1   localhost.localdomain localhost

# IPv6.
::1         localhost.localdomain localhost ip6-localhost ip6-loopback
fe00::0     ip6-localnet
ff00::0     ip6-mcastprefix
ff02::1     ip6-allnodes
ff02::2     ip6-allrouters
ff02::3     ip6-allhosts"

mkdir -p "$SANDBOX_DIR/etc"

printf '%s\n' "Console" > "$SANDBOX_DIR/etc/hostname"

: > "$SANDBOX_DIR/etc/resolv.conf"
for ns in $DNS_SERVERS; do
    printf 'nameserver %s\n' "$ns" >> "$SANDBOX_DIR/etc/resolv.conf"
done

printf '%s\n' "$hosts" > "$SANDBOX_DIR/etc/hosts"

groupFile="$SANDBOX_DIR/etc/group"
aid="$(id -g)"

linesToAdd="
inet:x:3003
everybody:x:9997
android_app:x:20455
android_debug:x:50455
android_cache:x:$((10000 + aid))
android_storage:x:$((40000 + aid))
android_media:x:$((50000 + aid))
android_external_storage:x:1077
"

[ -f "$groupFile" ] || : > "$groupFile"

existing="$(cat "$groupFile")"

echo "$linesToAdd" | while IFS= read -r line; do
    [ -z "$line" ] && continue
    gid="${line##*:}"
    case "$existing" in
        *:"$gid"*) : ;;
        *) printf '%s\n' "$line" >> "$groupFile" ;;
    esac
done

rm -f "$TMP_DIR/sandbox.tar.gz"

info "Installing Node.js APT hook..."

mkdir -p "$SANDBOX_DIR/etc/apt/apt.conf.d"
mkdir -p "$SANDBOX_DIR/usr/local/bin"

cat > "$SANDBOX_DIR/etc/apt/apt.conf.d/99node-hook" << 'EOF'
DPkg::Post-Invoke {
    "if [ -x /usr/bin/node ]; then /usr/local/bin/node-postinstall.sh; fi";
};
EOF

cat > "$SANDBOX_DIR/usr/local/bin/node-postinstall.sh" << 'EOF'
#!/bin/sh
set -e

echo "[node-hook] Running Node.js post-install hook..."

JEMALLOC=""

for path in \
    /usr/lib/*/libjemalloc.so* \
    /usr/lib/libjemalloc.so* \
    /lib/*/libjemalloc.so* \
    /lib/libjemalloc.so*; do

    if [ -e "$path" ]; then
        JEMALLOC="$path"
        break
    fi
done

if [ -z "$JEMALLOC" ]; then
    exit 0
fi

if [ ! -e /usr/bin/node ]; then
    exit 0
fi

if [ -e /usr/bin/node.distrib ]; then
    exit 0
fi

if [ -e /usr/bin/node ]; then
    mv /usr/bin/node /usr/bin/node.distrib
    cat > /usr/bin/node << WRAP
#!/bin/sh
LD_PRELOAD=$JEMALLOC exec /usr/bin/node.distrib "\$@"
WRAP
    chmod +x /usr/bin/node
fi
EOF

chmod +x "$SANDBOX_DIR/usr/local/bin/node-postinstall.sh"

if [ -f "$SCRIPTS_DIR/console-device" ]; then
    mkdir -p "$SANDBOX_DIR/usr/local/bin"
    cp "$SCRIPTS_DIR/console-device" "$SANDBOX_DIR/usr/local/bin/console-device"
    chmod +x "$SANDBOX_DIR/usr/local/bin/console-device"
fi

echo "@@STATUS:Installing additional packages…"
echo "@@PROGRESS:0.72"

# The rootfs itself is ready at this point; mark it installed before optional packages.
touch "$PRIVATE_DIR/.terminal_setup_ok"

if [ -f "$SCRIPTS_DIR/packages" ]; then
    info "Installing additional packages (one-time)…"
    set +e
    /system/bin/sh "$SCRIPTS_DIR/packages"
    pkgs_ret=$?
    set -e
    if [ "$pkgs_ret" -ne 0 ]; then
        error "Package installation failed (exit $pkgs_ret). See the log above for details."
        exit 1
    fi
fi

echo "@@PROGRESS:0.94"

mkdir -p "$SCRIPTS_DIR"
chmod -R +x "$SCRIPTS_DIR" 2>/dev/null || true

touch "$PRIVATE_DIR/.terminal_setup_ok"

info "Linux container is ready."
