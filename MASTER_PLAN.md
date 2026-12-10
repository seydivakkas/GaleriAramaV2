# GaleriAramaV2 — Master Development Plan

Durum: F00–F03 CI PASS; fiziksel kabul #4/#5/#7/#9 açık. F04 geliştirme PR'ı. 12 faz, 98 alt görev.

## Ürün sınırı
Google Fotoğraflar benzeri galeri iş akışları, özgün kimlik ve Türkçe cihaz içi arama. Bulut, hesap, ücretli API, Magic Eraser, yeni yüz tanıma modeli, üretken düzenleme ve video semantik arama kapsam dışı. Video oynatma kapsam içi.

## Fazlar
| Faz | Başlık | Bağımlılık | Görev | Durum |
|---|---|---|---:|---|
| [F00](docs/phases/F00.md) | Baseline & Scope Freeze | Yok | 8 | CI PASS / ACCEPTANCE OPEN |
| [F01](docs/phases/F01.md) | Design System & Navigation | F00 | 8 | CI PASS / ACCEPTANCE OPEN |
| [F02](docs/phases/F02.md) | Gallery Timeline | F01 | 8 | CI PASS / ACCEPTANCE OPEN |
| [F03](docs/phases/F03.md) | Media Viewer | F02 | 7 | CI PASS / ACCEPTANCE OPEN |
| [F04](docs/phases/F04.md) | Collections & Albums | F02 | 7 | IMPLEMENTED / CI PENDING |
| [F05](docs/phases/F05.md) | Media Actions | F03,F04 | 8 | PLANNED |
| [F06](docs/phases/F06.md) | Photo Editor | F03,F05 | 8 | PLANNED |
| [F07](docs/phases/F07.md) | AI Engine Integration | F00,F02,F05,F06 | 10 | PLANNED |
| [F08](docs/phases/F08.md) | Smart Collections | F04,F07 | 8 | PLANNED |
| [F09](docs/phases/F09.md) | Theme & Accessibility | F01,F08 | 8 | PLANNED |
| [F10](docs/phases/F10.md) | Performance & APK Optimization | F07,F08,F09 | 9 | PLANNED |
| [F11](docs/phases/F11.md) | Real Device Acceptance & Release | F00–F10 | 9 | PLANNED |

## Mimari
Kotlin, Compose/Material 3, Navigation, StateFlow/ViewModel, Room, MediaStore, Coil, WorkManager, ONNX Runtime; Media3 video, DataStore tema. Sürümler F00'da doğrulanır. Paketler: ui/designsystem, ui/navigation, ui/gallery, ui/viewer, ui/collections, ui/editor, ui/search, ui/settings; domain, data, media, ml, search, eval, work. UI → ViewModel → use case/repository → MediaStore/Room/ML. UI model oturumu ve dosya silmeyi doğrudan yönetmez. MediaKey=volume+MediaStore id+değişiklik nesli; MediaStore medya gerçeği, Room metadata/indeks, model çıktısı sürümlü türetilmiş veri. İzin sınırı her sorguda korunur.

## PR ve kabul politikası
Her faz ayrı PR; bağımlılık kabulü önce. Bu PR yalnız planlama dokümanı. Durumlar PLANNED, IN_PROGRESS, IMPLEMENTED, VERIFIED, ACCEPTED, BLOCKED. CI ve fiziksel cihaz kabulü ayrı. Merge kullanıcı incelemesine bırakılır.

## Açık kararlar
F00: V1 kaynak commit/baseline, akademik şartname (ML Kit/Y0, B1), model/kod yayın lisansı, Android SDK uyumluluğu, ayrı applicationId. F10 sayısal hedefleri öneridir. Özel V1 kaynak ve modelleri yetkisiz biçimde public depoya aktarılmaz.
