# shellcheck disable=SC2034
force_color_prompt=yes
shopt -s checkwinsize

export PATH=/bin:/sbin:/usr/bin:/usr/sbin:/usr/games:/usr/local/bin:/usr/local/sbin:$SCRIPTS_DIR:$PATH
export SHELL="bash"
# Termux-style PREFIX must not leak into the Linux shell (nvm rejects it).
unset PREFIX
unset LD_LIBRARY_PATH

# Keep DNS in sync with the current device network (with public fallbacks).
if [ -n "$CONSOLE_DNS_SERVERS" ]; then
    {
        for ns in $CONSOLE_DNS_SERVERS; do echo "nameserver $ns"; done
        echo "nameserver 1.1.1.1"
        echo "nameserver 8.8.8.8"
    } > /etc/resolv.conf 2>/dev/null || true
fi
export PS1="\[\e[1;32m\]Console\[\e[0m\]:\[\e[1;34m\]\w\[\e[0m\] \\$ "

source "$SCRIPTS_DIR/utils"

if [ -f "$PRIVATE_DIR/.sandbox_degraded" ]; then
    warn "Running in degraded mode. Some features may not work"
fi

# Set timezone
CONTAINER_TIMEZONE="UTC"

ln -snf "/usr/share/zoneinfo/$CONTAINER_TIMEZONE" /etc/localtime
echo "$CONTAINER_TIMEZONE" > /etc/timezone
DEBIAN_FRONTEND=noninteractive dpkg-reconfigure -f noninteractive tzdata >/dev/null 2>&1

# Provide a default profile so tools like nvm can find a shell profile.
if [ ! -f "$HOME/.bashrc" ]; then
    printf '%s
' '[ -f /etc/bash.bashrc ] && . /etc/bash.bashrc' > "$HOME/.bashrc"
fi
if [ ! -f "$HOME/.profile" ]; then
    printf '%s
' '[ -n "$BASH_VERSION" ] && [ -f "$HOME/.bashrc" ] && . "$HOME/.bashrc"' > "$HOME/.profile"
fi

if [[ -f ~/.bashrc ]]; then
    # shellcheck disable=SC1090
    source ~/.bashrc
fi


if [ -f /var/lib/command-not-found/commands.db ] && { [ -x /usr/lib/command-not-found ] || [ -x /usr/share/command-not-found/command-not-found ]; }; then
    function command_not_found_handle {
        if [ -x /usr/lib/command-not-found ]; then
            /usr/lib/command-not-found -- "$1"
            return $?
        elif [ -x /usr/share/command-not-found/command-not-found ]; then
            /usr/share/command-not-found/command-not-found -- "$1"
            return $?
        else
            printf "%s: command not found\n" "$1" >&2
            return 127
        fi
    }
fi

alias ls='ls --color=auto'
alias grep='grep --color=auto'
alias egrep='egrep --color=auto'
alias fgrep='fgrep --color=auto'
alias pkg='apt'

if [[ -f /initrc ]]; then
    # shellcheck disable=SC1090
    source /initrc
fi

# Prompt: Console:~ #
export PS1="\[\e[1;32m\]Console\[\e[0m\]:\[\e[1;34m\]\w\[\e[0m\] \\$ "

# shellcheck disable=SC2164
cd "$WKDIR" || cd "$HOME"
