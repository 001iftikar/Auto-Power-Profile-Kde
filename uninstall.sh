
    
  
#!/usr/bin/env bash

set -Eeuo pipefail

APP_NAME="auto-power-profile-kde"
EXECUTABLE="auto-power-profile-kde"
SERVICE_NAME="$APP_NAME.service"
SERVICE_FILE="$HOME/.config/systemd/user/$SERVICE_NAME"
PROGRAM_PATH="$HOME/Iftikar"

log() {
    printf '[INFO] %s\n' "$1"
}

warn() {
    printf '[WARN] %s\n' "$1" >&2
}

command -v systemctl >/dev/null 2>&1 || {
    warn "systemctl was not found. Cannot safely stop the service."
    exit 1
}

systemctl --user show-environment >/dev/null 2>&1 || {
    warn "Cannot contact the systemd user manager. Run this script from your logged-in KDE session."
    exit 1
}

log "Stopping and disabling $SERVICE_NAME..."
# A normal stop sends SIGTERM, allowing the JVM shutdown hook to run.
systemctl --user disable --now "$SERVICE_NAME" 2>/dev/null || true

log "Removing systemd unit..."
rm -f -- "$SERVICE_FILE"

systemctl --user daemon-reload
systemctl --user reset-failed "$SERVICE_NAME" 2>/dev/null || true

log "Removing installed application..."
if [[ -d "$PROGRAM_PATH" ]]; then
    found=0

    while IFS= read -r -d '' executable_path; do
        app_root="$(dirname -- "$(dirname -- "$executable_path")")"

        # Safety check: only remove an app root discovered under ~/Iftikar
        # that contains this application's expected launcher.
        case "$app_root/" in
            "$PROGRAM_PATH"/*/)
                if [[ -f "$executable_path" ]]; then
                    log "Removing $app_root"
                    rm -rf -- "$app_root"
                    found=1
                fi
                ;;
            *)
                warn "Skipping unexpected path: $app_root"
                ;;
        esac
    done < <(find "$PROGRAM_PATH" -type f -path "*/bin/$EXECUTABLE" -print0)

    if [[ "$found" -eq 0 ]]; then
        warn "No installed $APP_NAME distribution was found under $PROGRAM_PATH."
    fi
else
    warn "Installation directory $PROGRAM_PATH does not exist."
fi

log "Uninstallation complete."
CONFIG_DIR="${XDG_CONFIG_HOME:-$HOME/.config}/$APP_NAME"
echo
echo "Your configuration was preserved at:"
printf '  %s\n' "$CONFIG_DIR"
echo
echo "To remove the configuration as well:"
printf '  rm -rf %q\n' "$CONFIG_DIR"

