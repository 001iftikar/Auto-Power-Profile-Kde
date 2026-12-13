/*
 * Auto Power Profile KDE — KWin 6 script package.
 *
 * KWin owns window detection and this script's lifecycle. The Kotlin daemon
 * owns all power-state decisions and profile changes. The script sends
 * lifecycle events over the session bus and periodically reconciles its
 * in-memory map so a daemon restart cannot leave stale performance-window
 * state behind.
 */
(function () {
    "use strict";

    var PREFIX = "AutoPowerProfileKDE\t";
    var DAEMON_BUS_NAME = "io.github.iftikar.AutoPowerProfileKDE";
    var DAEMON_OBJECT_PATH = "/io/github/iftikar/AutoPowerProfileKDE";
    var DAEMON_INTERFACE = "io.github.iftikar.AutoPowerProfileKDE.Tracker";

    // Keyed by KWin's stable per-window UUID. Values contain the latest
    // desktopFileName, which can be resolved after windowAdded is emitted.
    var windows = Object.create(null);

    var daemonReachable = false;
    var syncInFlight = false;

    // Identifies each individual D-Bus synchronization attempt.
    // Prevents an old callback from modifying the state of a newer attempt.
    var syncAttemptSequence = 0;
    var activeSyncAttempt = 0;

    function windowId(win) {
        try {
            return String(win.internalId);
        } catch (error) {
            return "";
        }
    }

    function appId(win) {
        try {
            return String(win.desktopFileName || "").trim();
        } catch (error) {
            return "";
        }
    }

    function caption(win) {
        try {
            return String(win.caption || "").replace(/[\t\r\n]/g, " ");
        } catch (error) {
            return "<unavailable>";
        }
    }

    function isCandidateWindow(win) {
        try {
            return !!win &&
                !win.deleted &&
                !win.specialWindow &&
                !win.popupWindow &&
                !win.transient &&
                !win.transientFor;
        } catch (error) {
            return false;
        }
    }

    function emitDebug(id, message) {
        print(PREFIX + "DEBUG\t" + id + "\t" + message);
    }

    function buildSnapshot() {
        var snapshot = [];
        var ids = Object.keys(windows);

        for (var i = 0; i < ids.length; i++) {
            var entry = windows[ids[i]];

            if (entry && entry.app) {
                snapshot.push({
                    windowId: ids[i],
                    windowName: entry.app
                });
            }
        }

        return JSON.stringify(snapshot);
    }

    function reportWindowAdded(id, applicationId) {
        if (!daemonReachable) {
            return;
        }

        callDBus(
            DAEMON_BUS_NAME,
            DAEMON_OBJECT_PATH,
            DAEMON_INTERFACE,
            "WindowAdded",
            id,
            applicationId,
            function (accepted) {
                if (accepted !== true) {
                    emitDebug(id, "Daemon did not acknowledge WindowAdded");
                }
            }
        );
    }

    function reportWindowRemoved(id, applicationId) {
        if (!daemonReachable) {
            return;
        }

        callDBus(
            DAEMON_BUS_NAME,
            DAEMON_OBJECT_PATH,
            DAEMON_INTERFACE,
            "WindowRemoved",
            id,
            applicationId,
            function (accepted) {
                if (accepted !== true) {
                    emitDebug(id, "Daemon did not acknowledge WindowRemoved");
                }
            }
        );
    }

    function removeTracked(id) {
        var entry = windows[id];

        if (!entry || !entry.app) {
            return;
        }

        var previousApp = entry.app;

        entry.app = "";

        reportWindowRemoved(id, previousApp);

        emitDebug(id, "removed " + previousApp);
    }

    function refreshApplicationIdentity(win) {
        var id = windowId(win);

        if (!id || !windows[id]) {
            return;
        }

        var entry = windows[id];
        var currentApp = appId(win);

        if (!currentApp) {
            var diagnostic =
                "desktopFileName is empty; caption=" + caption(win);

            if (entry.lastDiagnostic !== diagnostic) {
                entry.lastDiagnostic = diagnostic;
                emitDebug(id, diagnostic);
            }

            return;
        }

        if (entry.app === currentApp) {
            return;
        }

        // The identity can resolve after windowAdded or change later.
        removeTracked(id);

        entry.app = currentApp;
        entry.lastDiagnostic = "";

        reportWindowAdded(id, currentApp);

        emitDebug(id, "added " + currentApp);
    }

    function registerWindow(win) {
        if (!isCandidateWindow(win)) {
            return;
        }

        var id = windowId(win);

        if (!id) {
            emitDebug("unknown", "Window has no internalId");
            return;
        }

        if (windows[id]) {
            refreshApplicationIdentity(win);
            return;
        }

        windows[id] = {
            app: "",
            lastDiagnostic: ""
        };

        emitDebug(
            id,
            "windowAdded; desktopFileName=[" + appId(win) +
                "]; pid=" + win.pid +
                "; caption=" + caption(win)
        );

        try {
            win.desktopFileNameChanged.connect(function () {
                refreshApplicationIdentity(win);
            });
        } catch (error) {
            emitDebug(
                id,
                "Could not connect desktopFileNameChanged: " + error
            );
        }

        try {
            win.windowClassChanged.connect(function () {
                refreshApplicationIdentity(win);
            });
        } catch (error) {
            emitDebug(
                id,
                "Could not connect windowClassChanged: " + error
            );
        }

        refreshApplicationIdentity(win);
    }

    function unregisterWindow(win) {
        var id = windowId(win);

        if (!id || !windows[id]) {
            return;
        }

        removeTracked(id);

        delete windows[id];
    }

    /*
     * Watchdog
     *
     * QTimer is repeating by default. We implement single-shot behaviour
     * manually by stopping the timer inside its timeout callback.
     *
     * This handles callDBus failures because KWin does not invoke the
     * callback when the D-Bus call itself fails.
     */
    var syncWatchdog = new QTimer();
    syncWatchdog.interval = 2500;

    syncWatchdog.timeout.connect(function () {
        syncWatchdog.stop();

        if (!syncInFlight) {
            return;
        }

        emitDebug(
            "daemon",
            "SyncWindows timed out; allowing another attempt"
        );

        syncInFlight = false;
        activeSyncAttempt = 0;

        if (daemonReachable) {
            daemonReachable = false;
            heartbeatTimer.stop();
            retryTimer.start();
        }
    });

    // Retry the initial D-Bus handshake every second.
    var retryTimer = new QTimer();
    retryTimer.interval = 1000;

    // Reconcile the complete window map every 10 seconds.
    var heartbeatTimer = new QTimer();
    heartbeatTimer.interval = 10000;

    function syncWindowSnapshot(reason) {
        if (syncInFlight) {
            return;
        }

        syncInFlight = true;

        var attemptId = ++syncAttemptSequence;
        activeSyncAttempt = attemptId;

        syncWatchdog.start();

        var payload = buildSnapshot();

        callDBus(
            DAEMON_BUS_NAME,
            DAEMON_OBJECT_PATH,
            DAEMON_INTERFACE,
            "SyncWindows",
            payload,
            function (accepted) {
                // Ignore responses belonging to expired attempts.
                if (activeSyncAttempt !== attemptId) {
                    return;
                }

                syncWatchdog.stop();

                syncInFlight = false;
                activeSyncAttempt = 0;

                if (accepted !== true) {
                    if (daemonReachable) {
                        daemonReachable = false;

                        heartbeatTimer.stop();
                        retryTimer.start();
                    }

                    emitDebug(
                        "daemon",
                        "Snapshot sync was not acknowledged (" + reason + ")"
                    );

                    return;
                }

                if (!daemonReachable) {
                    daemonReachable = true;

                    retryTimer.stop();
                    heartbeatTimer.start();

                    print(
                        PREFIX +
                        "CONNECTED\tperformance-window-map synchronized"
                    );

                    // Re-send the newest map after the first handshake.
                    // Events received while the daemon was unavailable
                    // are included in this snapshot.
                    syncWindowSnapshot("post-connect");
                } else {
                    emitDebug(
                        "daemon",
                        "Window snapshot synchronized (" + reason + ")"
                    );
                }
            }
        );
    }

    retryTimer.timeout.connect(function () {
        syncWindowSnapshot("connect-retry");
    });

    heartbeatTimer.timeout.connect(function () {
        syncWindowSnapshot("daemon-reconciliation");
    });

    /*
     * Subscribe first, then take a one-time snapshot of windows that
     * already exist. All later changes arrive through KWin lifecycle
     * signals.
     */
    workspace.windowAdded.connect(registerWindow);

    workspace.windowRemoved.connect(unregisterWindow);

    var existingWindows = workspace.stackingOrder;

    for (var i = 0; i < existingWindows.length; i++) {
        registerWindow(existingWindows[i]);
    }

    print(PREFIX + "START\tinitial_windows=" + existingWindows.length);

    /*
     * The systemd user service may start after KWin.
     * Retry only the D-Bus handshake.
     */
    retryTimer.start();

    syncWindowSnapshot("startup");

})();