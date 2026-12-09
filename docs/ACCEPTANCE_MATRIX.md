# Acceptance matrix

All gates NOT RUN. Each requires commit SHA, date, device/OS, command, evidence path, result and blocker.

| Gate | Evidence | Status |
|---|---|---|
| F00 | Boş uygulama derlenip açılır; gerçek baseline CSV ve model sürümleri kayıtlı. Kaynak/cihaz yoksa baseline BLOCKED. | NOT RUN |
| F01 | Gerçek rotalar, geri tuşu ve durum restorasyonu; uygulanmayan özellik çalışıyor görünmez. | NOT RUN |
| F02 | Gerçek cihaz medyası, doğru gruplama, izin iptalinde eski öğeler kaybolur. | NOT RUN |
| F03 | Gerçek görüntü ve videolar açılır; zoom/seek çalışır, player kaynakları bırakılır. | NOT RUN |
| F04 | Albüm ve üyelik kalıcı; albüm silme orijinal medyayı değiştirmez. | NOT RUN |
| F05 | Ret halinde veri değişmez; onaylı işlemler galeri ve aramada tutarlı. | NOT RUN |
| F06 | Preview ve kayıt uyumlu; kaynak SHA-256 aynı; yeni kopya galeride. | NOT RUN |
| F07 | Gerçek ONNX ile uçak modu araması, arama sırasında görüntü analiz sayacı 0; gerçek CSV kıyası. Model/V1 yoksa BLOCKED. | NOT RUN |
| F08 | Koleksiyonlar gerçek veriden türetilir; benzerlik hiçbir otomatik silme tetiklemez. | NOT RUN |
| F09 | Tema yeniden başlatmada korunur, 200% yazıda kritik aksiyonlar erişilebilir. | NOT RUN |
| F10 | Ham fiziksel cihaz ölçümleri var; hedef kaçarsa optimize et veya açık riskle kullanıcı kararı al. | NOT RUN |
| F11 | Tüm zorunlu kapılar PASS, gerçek APK hash ve rapor var. Cihaz kanıtı yoksa release BLOCKED. | NOT RUN |

## Commands once project exists
- `./gradlew assembleDebug lintDebug testDebugUnitTest`
- `./gradlew connectedDebugAndroidTest`
- Release build and APK/model SHA-256, physical device logs and benchmark CSV.

Do not publish personal media or identifying metadata; redact logs.
