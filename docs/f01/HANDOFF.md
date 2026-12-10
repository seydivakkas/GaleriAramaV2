# F01 — Design System & Navigation
Status: implementation submitted for CI; physical acceptance NOT RUN. F00 main CI https://github.com/seydivakkas/GaleriAramaV2/actions/runs/48327691986 PASS (15 Python + 7 JVM tests); F00 device, V1 baseline, licensing and academic decisions remain open. Owner authorized F01 work without claiming F00 full acceptance.

| Task | Implementation | Evidence required |
|---|---|---|
| F01.01 | GalleryTheme, spacing, typography, shape, icon tokens; system dark theme | UI/contrast review on device |
| F01.02 | NavHost, bottom tabs, settings, real OS app-settings intent | Compose navigation tests + device |
| F01.03 | Typed MediaId/AlbumId, internal routes, save/restore tab state, back stack | JVM ID tests and activity recreation |
| F01.04 | GalleryTopBar, GalleryBottomBar, PhotoTile, SectionHeader, ActionSheet, SelectionBar | Component callback and device review |
| F01.05 | Explicit loading/empty/error/denied/partial/unavailable states, real access snapshot | State tests; real permission device matrix |
| F01.06 | GridCells.Adaptive, lazy grid, scaffold insets, scrollable pages | Physical layout tests; actual grid integration F02 |
| F01.07 | Turkish resources, accessible descriptions and minimum touch sizes | TalkBack, font scale 200%, landscape |
| F01.08 | JVM policy/route/selection tests and instrumentation suite | CI build and JVM results; connected test execution separately |

Production routes are operational; actual photos/albums/search backend are not implemented. No demo media, fake results or fake counts. Details require validated IDs and intentionally show unavailable until F03/F04; no public deep links. Search is an editable local draft only. Reusable tiles/grid/sheet have real inputs/callbacks but are not bound to a media repository until the planned phases. Permission settings button opens Android app details; permission request flow and real MediaStore queries are F02. Theme follows OS; persistent theme selector belongs to F09. Design decision: original muted green/neutral colors, three bottom tabs, settings via top bar. No new models or INTERNET permission.

## Verification
```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest lintDebug testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
```
Record commit, device/OS, APK hash, results and screenshots locally. CI compiles instrumentation but does not execute it unless a device job is explicitly present. Test fixtures are confined to test sources. Device checklist: tabs/back, rotate, kill/relaunch via OS saved state (not force-stop persistence), grant/revoke permission, light/dark, TalkBack, 200% font, narrow/landscape layouts. Do not mark ACCEPTED without evidence.
