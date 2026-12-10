# Custom Bootstrap Build for app.console

## Overview

This document describes how to build a fully native Console bootstrap with `app.console` paths compiled directly into all binaries.

## Current Approach: Build from Source (Recommended)

The recommended approach builds all critical packages from source with native paths compiled in:

### Prerequisites

- Docker installed
- console-packages repository cloned

### Build Steps

```bash
# 1. Start Docker container
docker run -d --name console-package-builder \
    -v ~/console-packages:/home/builder/console-packages \
    console/package-builder tail -f /dev/null

# 2. Configure for app.console
docker exec console-package-builder bash -c '
cd /home/builder/console-packages
# Edit scripts/properties.sh
sed -i "s/CONSOLE_APP__PACKAGE_NAME=\"app.console\"/CONSOLE_APP__PACKAGE_NAME=\"app.console\"/" scripts/properties.sh
'

# 3. Build critical packages for each architecture
for arch in aarch64 arm x86_64 i686; do
    docker exec console-package-builder bash -c "
        cd /home/builder/console-packages
        ./build-package.sh -a $arch apt
        ./build-package.sh -a $arch dpkg
        ./build-package.sh -a $arch console-exec
        ./build-package.sh -a $arch console-tools
        ./build-package.sh -a $arch console-core
    "
done
```

### Packages Built with Native Paths

| Package | Version | Description |
|---------|---------|-------------|
| apt | 2.8.1-2 | APT package manager with correct methods path |
| dpkg | 1.22.6-5 | Debian package manager |
| console-exec | 1:2.4.0-1 | LD_PRELOAD shebang fix |
| console-tools | 1.46.0+really1.45.0-1 | Core console utilities (pkg, console-info, etc.) |
| console-core | 0.4.0-1 | Core console libraries |
| console-api | 0.59.1-1 | Terminal API client |
| console-am | 0.8.0-2 | Activity manager (arch-independent) |

### Integration into Bootstrap

After building, extract and integrate packages:

```bash
# Extract packages
cd /root/console-kotlin-bootstrap/aarch64-packages
for deb in /path/to/output/*.deb; do
    dpkg-deb -x "$deb" .
done

# Copy to bootstrap
cp -a usr/* /path/to/bootstrap/usr/
cp -a var/* /path/to/bootstrap/var/ 2>/dev/null || true
```

### Path Rewriting for Text Files

Some text files still need path rewriting. Use the provided script:

```bash
./scripts/rewrite-paths.sh /path/to/bootstrap
```

This modifies ~270 text files, replacing:
- `app.console` → `app.console`
- `/data/data/app.console/files/usr` → `/data/data/app.console/files/usr`

## Legacy Approach: Post-Processing Only

The old approach of only post-processing the upstream bootstrap is **no longer recommended** because:

1. **APT methods path is compiled into the apt binary** - causes Error #12
2. **LD_PRELOAD paths are compiled into console-exec** - may cause shell issues
3. **Many tools have hardcoded paths in binaries** - can't be fixed without rebuild

## Files in This Repository

### Scripts

- `scripts/build-bootstrap.sh` - Full bootstrap build script
- `scripts/rewrite-paths.sh` - Text file path rewriting
- `scripts/generate-repo.sh` - Generate APT repository indices

### Workflows

- `.github/workflows/build-console-tools.yml` - CI workflow for rebuilding packages
- `.github/workflows/build-bootstrap.yml` - CI workflow for bootstrap generation

### Package Repository

- `repo/` - Custom package repository with rebuilt packages
  - `aarch64/`, `arm/`, `x86_64/`, `i686/`, `all/` - Architecture directories
  - `Packages`, `Packages.gz` - APT indices
  - `Release` - Repository metadata

## Verification

After building, verify paths are correct:

```bash
# Check APT methods path
strings bootstrap/usr/bin/apt | grep "app.console"
# Should show: /data/data/app.console/files/usr

# Check console-exec
strings bootstrap/usr/lib/libconsole-exec.so | grep "app.console"
# Should show: /data/data/app.console/files/usr

# Test on device
adb install app.apk
# Launch app, then run:
pkg update
# Should work without Error #12
```

## Build Times

Approximate build times per architecture:
- apt: ~20-30 minutes (many dependencies)
- dpkg: ~5-10 minutes
- console-exec: ~1 minute
- console-tools: ~2 minutes
- console-core: ~1 minute
- console-api: ~2 minutes

Total: ~30-45 minutes per architecture, ~2-3 hours for all 4 architectures.

## Troubleshooting

### Build Lock Issues
```bash
# Clear build lock if builds fail
docker exec console-package-builder rm -f /home/builder/.console-build/_lock
```

### Package Already Built
```bash
# Force rebuild of a package
docker exec console-package-builder rm -f /data/data/.built-packages/<package-name>
```

### Missing Dependencies
The build system handles dependencies automatically. If a build fails, check Docker logs for missing tools.
