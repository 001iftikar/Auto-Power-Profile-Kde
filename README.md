# Auto Power Profile KDE

A lightweight Kotlin/JVM background service for KDE Plasma that automatically adjusts your laptop's power profile, display refresh rate, and brightness based on its power source and currently running applications.

## Features

- **Automatic power profile switching:** Changes between Performance, Balanced, and Power Saver profiles depending on whether the laptop is connected to AC power or running on battery.
- **Performance application detection:** Detects configured applications through KWin window tracking and adjusts the power profile accordingly.
- **Automatic refresh rate switching:** Changes the display refresh rate depending on the power source.
- **Automatic brightness adjustment:** Adjusts screen brightness when switching between AC and battery power.
- **Background service:** Runs as a systemd user service, starts with the KDE graphical session, and restarts automatically if the application crashes.
- **Configurable settings:** Allows users to configure performance applications, power profiles, refresh rates, and brightness.

## Requirements

The following are required to run the application:

- Linux distribution using **systemd**.
- **KDE Plasma 6** desktop environment.
- **Java 21** runtime.
- **UPower** for monitoring AC/battery status.
- **power-profiles-daemon** for switching power profiles.
- **kscreen-doctor** for changing display refresh rates.
- **brightnessctl** for controlling display brightness.
- **D-Bus** for communication with system services and KWin.

## Installation

### 1. Download

Download the latest Linux release from the [Releases](../../releases) page.

Extract the downloaded archive.

### 2. Run the installer

Open a terminal inside the extracted directory and execute:

```bash
chmod +x install.sh
./install.sh
```

The installer automatically:

- Installs the application under `~/Iftikar/`.
- Installs the required KWin script files.
- Creates the systemd user service.
- Enables automatic startup with the KDE graphical session.
- Starts the application immediately.

No manual systemd configuration is required.

### 3. Verify installation

Check whether the service is running:

```bash
systemctl --user status auto-power-profile-kde
```

View application logs:

```bash
journalctl --user -u auto-power-profile-kde -f
```

## Configuration

On its first launch, the application automatically creates its configuration file at:

```text
~/.config/auto-power-profile-kde/config.json
```

You can edit this file to configure:

- Performance applications to monitor.
- Power profiles for AC and battery states.
- Display refresh rates.
- Brightness levels.

Changes to the configuration file are read when the application starts. Restart the service after modifying it:

```bash
systemctl --user restart auto-power-profile-kde
```

## Uninstallation

Run the provided uninstall script:

```bash
chmod +x uninstall.sh
./uninstall.sh
```

This stops and disables the systemd service and removes the installed application.

