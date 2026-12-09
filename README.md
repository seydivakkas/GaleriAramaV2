# GaleriAramaV2
Çevrimdışı Türkçe akıllı fotoğraf galerisi. Kotlin ve Jetpack Compose ile bağımsız Android uygulaması.

## Durum
F00 foundation PR: Android proje iskeleti, gerçek medya izin durumunu gösteren ekran, doğrulama araçları. Galeri, arama motoru ve düzenleme henüz uygulanmadı. Gerçek V1 baseline, CI sonuçları ve fiziksel cihaz kabulü ayrı kanıt gerektirir.

## Başlatma (JDK 17 + Android SDK 35)
Windows: `gradlew.bat assembleDebug lintDebug testDebugUnitTest`.
Linux/macOS: `./gradlew assembleDebug lintDebug testDebugUnitTest`.
Cihaz bağlıyken `connectedDebugAndroidTest`. Uygulama çalışma zamanında internet izni istemez; ilk derleme bağımlılık indirebilir.
Python 3.10+: `python -m unittest discover -s tools -p "test_*.py" -v`.

## Plan
[Master plan](MASTER_PLAN.md) · [F00 handoff](docs/f00/HANDOFF.md) · [Baseline protocol](docs/f00/BASELINE.md) · [Decisions](docs/f00/DECISIONS.md).
V1 private kaynak ve modelleri public depoya aktarılmadı. Lisans ve yayın kapsamı onayı zorunlu.
