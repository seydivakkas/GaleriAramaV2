# F00 CI evidence

Initial run: https://github.com/seydivakkas/GaleriAramaV2/actions/runs/48325204769 (commit d6279a8aa9b69b5d5ad095f086ecd16991706584).
- Official wrapper SHA-256 check: PASS.
- Python baseline validator: 6 tests PASS (0.011 s reported); unfilled template rejected as expected.
- SDK setup: FAIL, sdkmanager command not found (127).
- Android build, lint, Kotlin/JUnit, APK verification: SKIPPED, not passed.
- Corrective commit adds Android command-line-tools setup action before sdkmanager. Check subsequent CI runs for actual result. Physical device acceptance and real V1 baseline remain BLOCKED.

Second run: https://github.com/seydivakkas/GaleriAramaV2/actions/runs/48325388761 (commit 35f7dd462c5eb0710b73fd41e1fe81ca9090f4ba).
- Wrapper PASS; Python validator 6/6 PASS (0.012s); empty template rejection PASS.
- Android setup action installed command-line tools, then failed on obsolete default package 'tools'; build/lint/JUnit/APK checks skipped.
- Override setup-android packages to platform-tools; sdkmanager then installs API 35 and build-tools. Subsequent CI result remains to be checked.

Third revision a7a119b77fdc7223bd035c75ffd4d1cb8c5333ec: push 48325607414 and PR 48325625360 both SUCCESS. PR job 148379799072: wrapper PASS, 6 Python tests PASS, SDK setup PASS, Gradle BUILD SUCCESSFUL (2m18s), lint and JVM task PASS, signed debug APK package/API/no INTERNET check PASS, artifact 16295837654 uploaded. Instrumentation not executed; APK SHA is in artifact, not inferred from artifact ZIP digest. Subsequent hardening adds strict evidence schema v2 and test report gate; verify new revision separately.
