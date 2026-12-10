#!/system/bin/sh
# Installs the one-time additional packages inside the Linux container.
# Called by setup.sh during the setup wizard and by the app before opening a session.

MARKER="$ROOTFS/.cache/.packages_ensured_v3"
if [ -f "$MARKER" ]; then
    echo "Additional packages already installed."
    exit 0
fi

PKGS="command-not-found sudo xkb-data libjemalloc-dev adb fastboot usbutils libatomic1 libstdc++6 ripgrep jq"

HOME=/root LD_LIBRARY_PATH="$NATIVE_LIB_DIR" $LINKER "$PROOT" \
    -r "$ROOTFS" -0 --link2symlink --sysvipc -L \
    -b /dev -b /proc -b /sys -b /data -b /sdcard -b /storage \
    -b /dev/urandom:/dev/random \
    -w /root \
    /usr/bin/env -i HOME=/root PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin /bin/bash -c "export HOME=/root; export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin; export DEBIAN_FRONTEND=noninteractive; export DPKG_FRONTEND=noninteractive; echo 'Recovering interrupted dpkg...'; rm -f /var/lib/dpkg/updates/* 2>/dev/null || true; dpkg --configure -a || true; apt-get update -y; echo 'Switching to GNU coreutils...'; apt-get install -y --allow-remove-essential coreutils-from-gnu coreutils-from-uutils- || true; apt-get -o Dpkg::Options::=--force-confdef -o Dpkg::Options::=--force-confold install -f -y || true; dpkg --configure -a || true; apt-get -o Dpkg::Options::=--force-confdef -o Dpkg::Options::=--force-confold install -y $PKGS && (update-command-not-found || true)"
ret=$?

if [ "$ret" -eq 0 ]; then
    mkdir -p "$ROOTFS/.cache"
    touch "$MARKER"
    echo "Additional packages installed."
fi

exit "$ret"
