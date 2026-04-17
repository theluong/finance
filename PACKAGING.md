# Desktop Packaging

This project is a JavaFX desktop app. It cannot be packaged as an Android `.apk`.

## Linux app image

Build a portable desktop image:

```bash
./scripts/package-linux.sh
```

This generates:

- `target/FinanceTracker/`: self-contained app image
- `dist/run-finance-tracker.sh`: launcher script
- `dist/FinanceTracker.desktop`: desktop entry for Linux app menus

## Launch

Run directly:

```bash
./target/FinanceTracker/bin/FinanceTracker
```

Or click:

- `dist/FinanceTracker.desktop`

To show it in your Linux app menu:

```bash
mkdir -p ~/.local/share/applications
cp dist/FinanceTracker.desktop ~/.local/share/applications/
```

## Data file

The SQLite file is still created in the current working directory as `finance-tracker.db`.
If you want, move that next into a fixed user data directory later.
