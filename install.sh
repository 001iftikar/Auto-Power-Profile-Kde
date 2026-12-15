#!/usr/bin/env bash

set -Eeuo pipefail

APP_NAME="auto-power-profile-kde"
EXECUTABLE="auto-power-profile-kde"
SERVICE_NAME="$APP_NAME.service"

PROGRAM_PATH="$HOME/Iftikar"
SERVICE_DIR="$HOME/.config/systemd/user"
SERVICE_FILE="$SERVICE_DIR/$SERVICE_NAME"

PROJECT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"

# --------------------------------------------------
# Helpers
# --------------------------------------------------

log() {
    echo "[INFO] $1"
}

error() {
    echo "[ERROR] $1" >&2
    exit 1
}

# --------------------------------------------------
# Check requirements
# --------------------------------------------------

log "Checking requirements..."

command -v java >/dev/null 2>&1 ||
    error "Java runtime is required."

command -v systemctl >/dev/null 2>&1 ||
    error "systemd is required."

systemctl --user show-environment >/dev/null 2>&1 ||
    error "Cannot access systemd user manager."

[[ -x "$PROJECT_DIR/gradlew" ]] ||
    error "Gradle wrapper not found or not executable."

[[ -d "$PROJECT_DIR/kwin" ]] ||
    error "KWin script directory not found."

# --------------------------------------------------
# Build application
# --------------------------------------------------

log "Building application..."

"$PROJECT_DIR/gradlew" -p "$PROJECT_DIR" clean installDist

# --------------------------------------------------
# Locate distribution
# --------------------------------------------------

BUILD_DIR="$PROJECT_DIR/build/install"

[[ -d "$BUILD_DIR" ]] ||
    error "Gradle distribution directory not found."

mapfile -t DIST_DIRS < <(
    find "$BUILD_DIR" -mindepth 1 -maxdepth 1 -type d
)

[[ ${#DIST_DIRS[@]} -eq 1 ]] ||
    error "Expected exactly one Gradle distribution, found ${#DIST_DIRS[@]}."

DIST_DIR="${DIST_DIRS[0]}"

[[ -x "$DIST_DIR/bin/$EXECUTABLE" ]] ||
    error "Application executable not found."

# --------------------------------------------------
# Install application and KWin scripts
# --------------------------------------------------

APP_ROOT="$PROGRAM_PATH/$(basename "$DIST_DIR")"

log "Installing application to $APP_ROOT..."

mkdir -p "$PROGRAM_PATH"

# Replace the previous application installation.
rm -rf -- "$APP_ROOT"

mkdir -p "$APP_ROOT"

cp -a "$DIST_DIR/." "$APP_ROOT/"

# Keep kwin alongside bin and lib.
cp -a "$PROJECT_DIR/kwin" "$APP_ROOT/"

EXECUTABLE_PATH="$APP_ROOT/bin/$EXECUTABLE"

chmod +x "$EXECUTABLE_PATH"

log "Application installed successfully."

# --------------------------------------------------
# Create systemd user service
# --------------------------------------------------

log "Creating systemd user service..."

mkdir -p "$SERVICE_DIR"

cat > "$SERVICE_FILE" <<EOF
[Unit]
Description=Auto Power Profile KDE
After=graphical-session.target
PartOf=graphical-session.target

[Service]
Type=exec

WorkingDirectory=$APP_ROOT
ExecStart=$EXECUTABLE_PATH

Restart=on-failure
RestartSec=5

[Install]
WantedBy=graphical-session.target
EOF

# --------------------------------------------------
# Enable and start service
# --------------------------------------------------

log "Reloading systemd..."

systemctl --user daemon-reload

log "Enabling service..."

systemctl --user enable "$SERVICE_NAME"

log "Starting service..."

systemctl --user restart "$SERVICE_NAME"

# --------------------------------------------------
# Finished
# --------------------------------------------------

echo
echo "=========================================="
echo "  $APP_NAME installed successfully!"
echo "=========================================="
echo

systemctl --user status "$SERVICE_NAME" --no-pager || true

echo
echo "Useful commands:"
echo
echo "  Check status:"
echo "    systemctl --user status $SERVICE_NAME"
echo
echo "  View logs:"
echo "    journalctl --user -u $SERVICE_NAME -f"
echo
echo "  Restart:"
echo "    systemctl --user restart $SERVICE_NAME"
echo
echo "  Stop:"
echo "    systemctl --user stop $SERVICE_NAME"
echo
echo "  Uninstall service:"
echo "    systemctl --user disable --now $SERVICE_NAME"
echo
