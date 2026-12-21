# EduCore Ultra — Android Eğitim, Öğrenci ve Okul Yönetim Sistemi

EduCore Ultra, özgün marka kimliği ve modern Jetpack Compose arayüzüyle **Yönetici (`SUPER_ADMIN`)**, **Öğretmen**, **Öğrenci** ve **Veli** rollerini tek çatı altında birleştiren, rol tabanlı güvenlik kurallarına ve çevrimdışı önbelleğe sahip bir Android uygulamasıdır.

> **Önemli Marka Notu:** EduCore Ultra bağımsız bir okul yönetim platformudur; Türkiye Cumhuriyeti Millî Eğitim Bakanlığı’nın resmî e-Okul uygulaması değildir.

---

## 1. Mimari ve Teknoloji Yığını

- **Dil & Arayüz:** Kotlin, Jetpack Compose, Material Design 3, yerel paketli **Plus Jakarta Sans** & **Inter** yazı tipleri
- **Mimari:** MVVM + Repository katmanı (`StateFlow` + `collectAsStateWithLifecycle`)
- **Bulut Veritabanı:** Firebase Cloud Firestore (adlandırılmış veritabanı kimliği `R.string.firestore_database_id` üzerinden)
- **Kimlik Doğrulama:** Firebase Authentication — **Google ile Giriş (Jetpack Credential Manager)**
- **Çevrimdışı Önbellek:** Room (`cached_grades`, `cached_attendance`, `cached_timetable`, `cached_announcements`) + canlı ağ izleme (`NetworkMonitor`)
- **Kullanıcı Tercihleri:** DataStore Preferences (Açık/Koyu/Sistem teması, bildirim tercihi, beni hatırla)
- **Belge Dışa Aktarma:** Sıfır geniş depolama izinli `PdfDocument` + CSV üretimi ve `FileProvider` paylaşımı
- **Sunucu Tarafı:** Firebase Cloud Functions (`functions/src/index.ts`) — `SUPER_ADMIN` Custom Claims, güvenli rol güncelleme, veli-öğrenci bağlantısı ve FCM bildirim tetikleyicisi

---

## 2. Proje Yapılandırması ve Firebase Bilgileri

- **Android `applicationId`:** `com.aistudio.educoreultra.kvnxrm`
- **Firebase Proje ID:** `gen-lang-client-0991705233`
- **Firestore Veritabanı ID:** `ai-studio-android-educoreu-3763dbd8-7da5-41f0-9046-4603199d934c`
- **Yapılandırma Dosyaları:** `app/google-services.json`, `app/src/main/res/values/firebase_applet_config.xml`, `firebase.json`, `firestore.rules`, `firestore.indexes.json`, `firebase-blueprint.json`

### Otomatik Kurulum Kapsamı & Manuel Adımlar

AI Studio ortamında **Cloud Firestore** ve **Google ile Giriş** otomatik olarak kurulmuştur. Aşağıdaki ek sunucu özelliklerinin kaynak kodları projede hazır olup canlı Firebase projesinde etkinleştirilmeleri için manuel dağıtım gerekir:

1. **E-posta / Şifre ve E-posta Doğrulama (isteğe bağlı üretim ayarı):**
   - Firebase Console → Authentication → Sign-in method bölümünden *Email/Password* sağlayıcısını etkinleştirebilir ve şifre sıfırlama e-posta şablonlarını Türkçe olarak özelleştirebilirsiniz.
2. **Firebase Cloud Functions Dağıtımı:**
   ```bash
   cd functions
   npm install
   npm run build
   firebase deploy --only functions
   ```
3. **Firebase Cloud Messaging (FCM):**
   - Firebase Console → Cloud Messaging üzerinden sunucu anahtarlarını etkinleştirin; `functions/src/index.ts` içindeki `sendPushOnNotificationCreate` fonksiyonu `/notifications/{id}` oluşturulduğunda otomatik bildirim gönderir.

---

## 3. Özel Yönetici Hesabı (`seçim698` / `SUPER_ADMIN`) İlk Kurulum Rehberi

Güvenlik gereği kaynak koda **hiçbir varsayılan yönetici şifresi yazılmamıştır**. Ayrıca kayıt ekranında `seçim698` kullanıcı adını yazmak tek başına yönetici yetkisi **vermez**.

Yönetici yetkilendirmesi iki katmanlı olarak korunur:
1. **Firestore Security Rules (`firestore.rules`):** Yalnızca `/admins/{uid}` belgesine sahip UID veya `email_verified == true` olan `secim698@gmail.com` hesabı `isAdmin()` kontrolünden geçer.
2. **Sunucu Tarafı Custom Claims (`functions/src/index.ts`):** `bootstrapSuperAdmin` fonksiyonu, `SUPER_ADMIN_UID` ortam değişkeniyle eşleşen UID'ye `SUPER_ADMIN` Custom Claim ve `/admins/{uid}` belgesini güvenli biçimde atar.

İlk kurulum adımları:
1. `secim698@gmail.com` Google hesabınızla uygulamaya giriş yapın.
2. Doğrulanmış oturumunuz otomatik olarak `SUPER_ADMIN` olarak tanınır ve **Profil Tamamlama** ekranı `secim698` kullanıcı adıyla açılır.
3. Üretim ortamında ek olarak Cloud Functions ortamına `SUPER_ADMIN_UID=<kullanıcı_uid>` ekleyip `bootstrapSuperAdmin` fonksiyonunu bir kez çağırın.
4. Veritabanı ilk açılışta **tamamen boştur**. Dilerseniz **Genel Bakış** veya **Ayarlar** sekmesindeki **“Örnek Okul Verisi Yükle”** butonuyla örnek Türkçe okul verilerini tek tıkla yükleyebilirsiniz.

---

## 4. Testleri Çalıştırma

### Firestore Güvenlik Kuralları Testleri (`firestore.test.js`)
Node.js ve Firebase CLI kurulu yerel ortamınızda:
```bash
firebase emulators:start --only firestore --project demo-no-project
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

### Birim ve Robolectric Testleri
```bash
./gradlew :app:testDebugUnitTest
```

---

## 5. APK Oluşturma ve İmzalama

### Debug APK
```bash
./gradlew :app:assembleDebug
```
Çıktı konumu: `app/build/outputs/apk/debug/app-debug.apk`

### İmzalanmış Release APK (Kendi Keystore Dosyanızla)
Keystore şifrelerinizi **asla** kaynak koda yazmayın; ortam değişkeni olarak verin:
```bash
export KEYSTORE_PATH=/guvenli/yol/upload-keystore.jks
export STORE_PASSWORD=***
export KEY_PASSWORD=***
./gradlew :app:assembleRelease
```
Çıktı konumu: `app/build/outputs/apk/release/app-release.apk`
