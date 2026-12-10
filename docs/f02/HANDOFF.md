# F02 — Gallery Timeline
Status: implementation submitted; CI and physical acceptance separately tracked. F01 main CI passed: https://github.com/seydivakkas/GaleriAramaV2/actions/runs/48554653176 (15 Python + 16 JVM). F00 #4 and F01 #5 remain open. No private V1 code or models copied.

| Task | Implementation | Open verification |
|---|---|---|
| F02.01 | Read-only MediaStore image/video cursor per volume; ID, content URI, MIME, name, date, size, duration, bucket | Real device/provider variants |
| F02.02 | Actual RequestMultiplePermissions launcher, API 26/33/34 policy, resume/pause revision, no stale rows/selection | API-specific physical matrix |
| F02.03 | ContentObserver on collections; conflated latest refresh, cancel obsolete scan, hide stale rows | Add/delete/edit/volume change on device |
| F02.04 | DATE_TAKEN millis, DATE_ADDED seconds fallback, unknown date, Turkish day/month labels, stable order | Time zone/real metadata |
| F02.05 | Coil 3 content URI thumbnails and video decoder; lazy grid and progressive 120-row window | Real decode, scrolling and performance |
| F02.06 | Responsive density, month jump, rememberLazyGridState | rotation/process recreation/large font |
| F02.07 | Long press selection, click toggles, back/clear, clear on refresh/revocation | physical gestures |
| F02.08 | JVM regression tests including 10k metadata rows; device MediaStore insert/read/delete fixture | CI + connected test execution |

Metadata is scanned in one read-only pass per accessible collection; UI rows and image decoding are lazy and progressively displayed. Observer changes invalidate and rescan metadata (not a database delta sync). No fake production media or results. Test fixtures are confined to test sources; instrumentation creates/deletes its own image on API 29+. No writes in production, no Internet permission, no filesystem path requests. Thumbnail memory/disk caches disabled to avoid permission leakage; scope-aware optimization deferred to F10. F03 media detail route still explicitly unavailable; F05 actions, F04 albums, F07 AI not implemented.

## Verification
Windows: `gradlew.bat assembleDebug assembleDebugAndroidTest lintDebug testDebugUnitTest`; `gradlew.bat connectedDebugAndroidTest`.
Device: grant/deny/reselect photo/video permissions on API 26–32, 33, 34+; revoke and return, ensure previous tiles and selections vanish. Verify actual mixed photo/video content, deleted and corrupt items, empty album, date fallback, time-zone changes, month jump, scroll restoration, density, rotation and selection. Check 10k *real* items for latency, memory and jank (JVM 10k metadata fixture does not prove performance). Test multi-volume storage if available. Record revision, device API, APK SHA-256 and actual test report; keep personal media and IDs local.
