# F03 — Media Viewer

F02 main CI passed: https://github.com/seydivakkas/GaleriAramaV2/actions/runs/48559299425 (15 Python + 29 JVM). F00 #4, F01 #5, F02 #7 remain OPEN. This PR implements F03; physical acceptance is separate.

| Task | Implementation | Open evidence |
|---|---|---|
| F03.01 | Content URI viewer, stable ID and chronological pager, back navigation; fresh authorized provider snapshot | Real mixed-media swipe and restore |
| F03.02 | Coil orientation-aware decode, FIT/EXACT 2048px target, no persistent cache; 1–4x pinch/pan/double tap and buttons | EXIF, HEIC, large images, actual gestures and memory |
| F03.03 | Media3 ExoPlayer content URI, explicit play/pause, seek/mute, one active settled page, release on pause/back/page change, paused restore | Physical video codec/player/lifecycle |
| F03.04 | MediaStore name/date/MIME/size/width/height/duration, unknown values explicit | Device metadata; explicit optional photo metadata location permission, actual GPS tags only |
| F03.05 | Typed future capabilities; unavailable edit/share/favorite/trash controls hidden | F05/F06 integration |
| F03.06 | Revalidate IDs against scope/provider changes, fail closed and back/retry; image/player errors shown | Delete/revoke/corrupt media device scenarios |
| F03.07 | JVM policy/zoom tests; real provider photo test and denied scope test; compiled instrumentation | Physical device execution, rotation/process recreation and memory |

No fake production images or video. No network permission or model dependency. F03 reads location metadata only inside the opened information panel. Photo original metadata on API 29+ requires a separate user-initiated ACCESS_MEDIA_LOCATION request, never live device location; video location uses permitted URI metadata. Coordinates are not persisted, logged or transmitted. Missing/redacted coordinates remain unavailable. Android source: https://developer.android.com/training/data-storage/shared/media. During swipe, bounded 512px previews replace active playback; the settled page owns the full viewer/player. Zoom resets on page/scope change; current media ID and last video position/mute are saveable, playback resumes paused. Saved state is OS-driven, not durable after force stop. Decode target is not a guarantee against every malformed file/codec OOM. Video uses native surface; actual lifecycle behavior requires device verification. Existing F02 full scan/provider pagination limits remain.

Run `./gradlew assembleDebug assembleDebugAndroidTest lintDebug testDebugUnitTest` and `./gradlew connectedDebugAndroidTest`. CI compiles instrumentation but does not execute it without a device. Test-owned image is deleted in finally; no production writes. On device verify actual photos/videos, gestures, seek, mute, back, rotation, revoked access, deleted media, codec failures, memory, and release of player/decoder. Record exact commit, APK SHA-256, anonymized device/API and test report. Do not close physical acceptance without owner evidence.

## CI correction
First commits 475ce1d and 076edd7 failed Kotlin compilation because GalleryApp lacked dp import and PhotoViewer transformable overload required ExperimentalFoundationApi opt-in. Corrective commit fixes both and passes the media-location callback to MediaViewer instead of TextButton. Final CI must be verified on exact head.

CI 9eeed08: Kotlin compile errors resolved; lint failed ProduceStateDoesNotAssignValue in metadata coordinates producer. Replaced it with keyed mutable state and cancellable LaunchedEffect; coordinates are immediately cleared when URI/revision/permission changes. No lint suppression or baseline. Recheck final CI.
