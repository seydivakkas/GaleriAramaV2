# F03 — Media Viewer

F02 main CI passed: https://github.com/seydivakkas/GaleriAramaV2/actions/runs/48559299425 (15 Python + 29 JVM). F00 #4, F01 #5, F02 #7 remain OPEN. This PR implements F03; physical acceptance is separate.

| Task | Implementation | Open evidence |
|---|---|---|
| F03.01 | Content URI viewer, stable ID and chronological pager, back navigation; fresh authorized provider snapshot | Real mixed-media swipe and restore |
| F03.02 | Coil orientation-aware decode, FIT/EXACT 2048px target, no persistent cache; 1–4x pinch/pan/double tap and buttons | EXIF, HEIC, large images, actual gestures and memory |
| F03.03 | Media3 ExoPlayer content URI, explicit play/pause, seek/mute, one active settled page, release on pause/back/page change, paused restore | Physical video codec/player/lifecycle |
| F03.04 | MediaStore name/date/MIME/size/width/height/duration, unknown values explicit | Device metadata; location NOT implemented (no ACCESS_MEDIA_LOCATION request) |
| F03.05 | Typed future capabilities; unavailable edit/share/favorite/trash controls hidden | F05/F06 integration |
| F03.06 | Revalidate IDs against scope/provider changes, fail closed and back/retry; image/player errors shown | Delete/revoke/corrupt media device scenarios |
| F03.07 | JVM policy/zoom tests; real provider photo test and denied scope test; compiled instrumentation | Physical device execution, rotation/process recreation and memory |

No fake production images or video. No network permission or model dependency. F03 never requests original location metadata; photo location is explicitly unavailable pending a separate privacy decision. Pager loads fresh metadata and displays only settled active media; transitions can briefly be black, reducing active decoders. Zoom resets on page/scope change; current media ID and last video position/mute are saveable, playback resumes paused. Saved state is OS-driven, not durable after force stop. Decode target is not a guarantee against every malformed file/codec OOM. Video uses native surface; actual lifecycle behavior requires device verification. Existing F02 full scan/provider pagination limits remain.

Run `./gradlew assembleDebug assembleDebugAndroidTest lintDebug testDebugUnitTest` and `./gradlew connectedDebugAndroidTest`. CI compiles instrumentation but does not execute it without a device. Test-owned image is deleted in finally; no production writes. On device verify actual photos/videos, gestures, seek, mute, back, rotation, revoked access, deleted media, codec failures, memory, and release of player/decoder. Record exact commit, APK SHA-256, anonymized device/API and test report. Do not close physical acceptance without owner evidence.
