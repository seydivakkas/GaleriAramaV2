# F00 CI evidence

Initial run: https://github.com/seydivakkas/GaleriAramaV2/actions/runs/48325204769 (commit d6279a8aa9b69b5d5ad095f086ecd16991706584).
- Official wrapper SHA-256 check: PASS.
- Python baseline validator: 6 tests PASS (0.011 s reported); unfilled template rejected as expected.
- SDK setup: FAIL, sdkmanager command not found (127).
- Android build, lint, Kotlin/JUnit, APK verification: SKIPPED, not passed.
- Corrective commit adds Android command-line-tools setup action before sdkmanager. Check subsequent CI runs for actual result. Physical device acceptance and real V1 baseline remain BLOCKED.
