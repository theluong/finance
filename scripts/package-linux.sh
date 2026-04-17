#!/usr/bin/env bash

set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DIST_DIR="$PROJECT_DIR/dist"
MAVEN_REPO_DIR="$PROJECT_DIR/.m2"
APP_NAME="FinanceTracker"
APP_IMAGE_DIR="$PROJECT_DIR/target/$APP_NAME"
APP_BIN="$APP_IMAGE_DIR/bin/$APP_NAME"
LAUNCHER_SCRIPT="$DIST_DIR/run-finance-tracker.sh"
DESKTOP_FILE="$DIST_DIR/$APP_NAME.desktop"
ICON_SOURCE="$PROJECT_DIR/src/main/resources/com/example/finance/finance-tracker-icon.svg"
ICON_FILE="$DIST_DIR/finance-tracker-icon.svg"

cd "$PROJECT_DIR"

mkdir -p "$MAVEN_REPO_DIR"

./mvnw -Dmaven.repo.local="$MAVEN_REPO_DIR" -DskipTests clean org.openjfx:javafx-maven-plugin:0.0.8:jlink

mkdir -p "$DIST_DIR"

cp "$ICON_SOURCE" "$ICON_FILE"

cat > "$LAUNCHER_SCRIPT" <<EOF
#!/usr/bin/env bash
set -euo pipefail
SCRIPT_DIR="\$(cd "\$(dirname "\${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="\$(cd "\$SCRIPT_DIR/.." && pwd)"
exec "\$PROJECT_DIR/target/$APP_NAME/bin/$APP_NAME"
EOF

chmod +x "$LAUNCHER_SCRIPT"

cat > "$DESKTOP_FILE" <<EOF
[Desktop Entry]
Version=1.0
Type=Application
Name=Finance Tracker
Comment=Track daily income and expenses
Exec=$LAUNCHER_SCRIPT
Icon=$ICON_FILE
Path=$PROJECT_DIR
Terminal=false
Categories=Office;Finance;
StartupNotify=true
EOF

chmod +x "$DESKTOP_FILE"

echo "Built app image: $APP_IMAGE_DIR"
echo "Launcher script: $LAUNCHER_SCRIPT"
echo "Application icon: $ICON_FILE"
echo "Desktop entry: $DESKTOP_FILE"
echo "Copy $DESKTOP_FILE to ~/.local/share/applications/ if you want it in the app menu."
