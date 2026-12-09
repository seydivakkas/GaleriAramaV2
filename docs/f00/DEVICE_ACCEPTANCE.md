# F00 physical device acceptance — NOT RUN

Use an authorized Android device with USB debugging, JDK 17, Android SDK 35, and a clean checkout of the exact PR revision. Do not uninstall or clear V1. Keep evidence under ignored evidence/local/. First confirm only the intended device is connected (`adb devices`); use ANDROID_SERIAL if multiple devices.

## Windows commands
```powershell
git rev-parse HEAD
adb devices
.\gradlew.bat assembleDebug assembleDebugAndroidTest lintDebug testDebugUnitTest
Get-FileHash app\build\outputs\apk\debug\app-debug.apk -Algorithm SHA256
adb shell getprop ro.build.version.sdk
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -W -n tr.edu.ktu.galeri.v2/.MainActivity
.\gradlew.bat connectedDebugAndroidTest
```

Stop if a command fails. Record the APK hash, test report, OS/API, model, date and revision. Never include device serial, photo names or personal data in public evidence.

## Manual gates
- [ ] V2 launches and identifies F00 honestly; no fake gallery or AI.
- [ ] V1 remains installed and its data unaffected (if present).
- [ ] Fresh install reports no media access before grants. Inspect Android Settings > Apps > GaleriArama V2 > Permissions. Grant/revoke photos/video where the OS offers controls; return to the app and compare reported grant mode.
- [ ] API 34+ selected-access mode is labeled as limited authorization, not proof of actual file access. If OS Settings does not expose this grant, record BLOCKED; actual request UI and MediaStore scope tests belong to F02.
- [ ] Test relevant API groups 26–32, 33, 34+ (physical device required for actual smoke; supplementary emulator matrix allowed).
- [ ] Turn on airplane mode manually, turn off Wi-Fi if enabled, reopen app; F00 loads and does not claim search. Restore network afterward.
- [ ] Instrumentation report shows real test execution, not only compiled test APK.
- [ ] Review original V1 baseline, publication and model licenses, app ID, and academic scope. Record owner decision.

F00 has no permission-request UI or media browsing yet. A passed build, emulator run or fixture does not replace a physical-device acceptance record.
