# F00.01–F00.08 handoff
Status: IMPLEMENTED IN PART / ACCEPTANCE BLOCKED. No V1 code or weights copied.
| Task | Delivered | Open evidence |
|---|---|---|
| F00.01 | Publication boundary and license inventory plan | Owner permission, per-model license evidence, private V1 commit recorded locally |
| F00.02 | Android project, official wrapper, pinned SDK/toolchain | CI build/APK verified on a7a119b; physical device launch pending |
| F00.03 | Separate applicationId and no V1 data transfer | Installed side-by-side confirmation, owner approval |
| F00.04 | Manifest, media permission policy and real status screen | Android permission/revocation device matrix; actual browsing F02 |
| F00.05 | Research method scope decision record | Teacher/owner approval of Y0/ML Kit and B1 |
| F00.06 | Evidence template, validator and test fixtures | Actual V1 benchmark and raw artifacts |
| F00.07 | CI and build/APK checksum commands | CI verified on a7a119b; subsequent revision and actual device evidence pending |
| F00.08 | ADRs, risk log, version and this handoff | Owner review |

Windows (JDK 17, Android SDK 35, Python 3.10+):
```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest lintDebug testDebugUnitTest
python -m unittest discover -s tools -p "test_*.py" -v
Get-FileHash app\build\outputs\apk\debug\app-debug.apk -Algorithm SHA256
.\gradlew.bat connectedDebugAndroidTest
```
Run connected tests on authorized physical Android device. Open the app in airplane mode. Actual acceptance requires recorded device, OS, commit, commands, results and APK hash. No evidence means NOT RUN. The UI only reports permission grants; it does not yet browse media or ask for permission.
