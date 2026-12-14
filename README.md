# Kolay Telefon

Android telefonları yaşlı kullanıcılar için sadeleştiren uygulama (React Native + Expo).

Bir yakını (bakım veren) uygulamayı açar, ayarları seçer ve **AKTİFLEŞTİR**'e basar.
Telefon hemen sadeleşir. **KAPAT**'a basınca telefon, Kolay mod açılmadan önceki
haline **aynen** döner.

## Neler yapılabiliyor?

| Ayar | Ne yapar | Gereken izin |
|---|---|---|
| Yazı boyutu | Tüm uygulamalarda yazıyı %100–%200 arası büyütür | Sistem ayarlarını değiştirme |
| Ekran parlaklığı | Sabit parlaklık (otomatik parlaklık kapanır) | Sistem ayarlarını değiştirme |
| Ekran kapanma süresi | 1–30 dk | Sistem ayarlarını değiştirme |
| Ekranı dik tut | Otomatik döndürmeyi kapatır | Sistem ayarlarını değiştirme |
| Dokunuşta titreşim | Dokunma titreşimini açar | Sistem ayarlarını değiştirme |
| Zil / görüşme / medya sesi | Ses seviyeleri; zil için sessiz modu kapatır | — (sessiz modda isteğe bağlı "Rahatsız Etmeyin erişimi") |
| Basit ana ekran | Büyük saat, pil, ACİL YARDIM, hızlı arama kişileri, büyük uygulama düğmeleri | Doğrudan arama (isteğe bağlı) |

Basit ana ekranda:
- **ACİL YARDIM**: Onay sorar, sonra acil durum kişisini (seçilmediyse 112'yi) arar.
- **Hızlı arama kişileri**: Tek dokunuşla arar (rehberden veya elle eklenir).
- **Düğmeler**: Telefon, Mesajlar, Kamera, Fotoğraflar, Rehber + seçilen uygulamalar (ör. WhatsApp).
- **Ayarlar**: Altta küçük yazı; *basılı tutunca* açılır, istenirse şifre sorar. Geri tuşu ana ekranda bir şey yapmaz.

## Mimari

```
index.ts                  İki kök bileşen kaydeder: "main" (ayarlar) ve "KolayHome" (ana ekran)
src/
├── App.tsx               Ayarlar ekranının kökü (MainActivity)
├── HomeRoot.tsx          Basit ana ekranın kökü (SimpleHomeActivity)
├── screens/              SettingsScreen (bakım veren), HomeScreen (yaşlı kullanıcı)
├── components/           Ortak arayüz parçaları, diyaloglar, uygulama seçici
├── store.ts              Profil + durum; iki ekran aynı JS ortamını paylaşır
└── profile.ts            Profil tipi (Kotlin'deki Profile ile aynı alanlar)
modules/kolay-system/     Yerel Expo modülü (Kotlin) — JS'in yapamadığı her şey
└── android/src/main/java/com/kolaytelefon/system/
    ├── KolaySystemModule.kt   JS köprüsü
    ├── Features.kt            Her sistem ayarı: capture / apply / restore
    ├── ActivationManager.kt   Aç/kapat + "anlık görüntü" (snapshot)
    ├── SimpleHomeActivity.kt  HOME aktivitesi (arayüzü RN'deki "KolayHome")
    ├── HomeHelper.kt, Actions.kt, Profile.kt
```

Ayarların uygulanması ve geri yüklenmesi tamamen Kotlin tarafında yapılır; JS yalnızca arayüzü
çizer. Böylece uygulama çökse bile eski ayarlar kaybolmaz.

`android/` klasörü `npx expo prebuild` ile **üretilir** (git'e girmez). Yerel kod ve manifest
girdileri (izinler, HOME aktivitesi) `modules/kolay-system/android` içindedir.

## "Eski haline dönme" nasıl çalışıyor?

1. Bir ayar telefona **ilk kez** uygulanmadan önce telefondaki mevcut değer okunur ve diske
   senkron olarak yazılır (anlık görüntü).
2. Anlık görüntü yalnızca yoksa alınır. Uygulama çökse, telefon yeniden başlasa ya da
   AKTİFLEŞTİR'e iki kez basılsa bile gerçek orijinal değer kaybolmaz.
3. Kolay mod açıkken bir ayar değiştirilirse anında uygulanır; bir ayar kapatılırsa yalnızca
   o ayar eski haline döner.
4. KAPAT'a basınca bütün anlık görüntüler geri yazılır ve silinir. Geri yazılamayan bir ayar
   olursa kaydı silinmez, ekranda **Tekrar dene** kartı çıkar.
5. Basit ana ekran, manifestte **kapalı** duran bir HOME aktivitesidir. Kolay mod açılınca
   etkinleştirilir; kapanınca devre dışı bırakılır. Sistem önceki ana ekrana dönmezse
   (ör. önceden üçüncü parti bir launcher kullanılıyordu) uygulama kullanıcıyı ana ekran
   ayarlarına yönlendirir — Android, normal uygulamaların varsayılan ana ekranı seçmesine izin vermez.
6. Anlık görüntüler yalnızca o telefona aittir: bulut yedeğine ve telefon değiştirirken yapılan
   aktarıma dahil edilmez (`allowBackup: false` + `kolay_data_extraction_rules.xml`). Aksi halde
   yeni telefonda KAPAT, eski telefonun değerlerini yazardı.

## Geliştirme

> **Expo Go ile çalışmaz.** Uygulamada kendi yerel (Kotlin) modülümüz var; Expo Go yalnızca kendi
> içindeki modülleri çalıştırır. Bunun yerine bir kez "development build" kurulur, sonrası Expo Go
> gibi QR kodla çalışır.

```bash
npm install

# Bağlı telefona / emülatöre geliştirme sürümünü derleyip kurar ve Metro'yu başlatır
npx expo run:android

# Sonraki seferlerde: sunucuyu başlat, telefondaki uygulamadan QR kodu okut
npx expo start --dev-client

npx tsc --noEmit   # tip kontrolü
```

## Telefona kurulabilir APK

**Bilgisayarda (bağımsız APK, Metro gerekmez):**

```bash
npx expo prebuild --platform android
cd android && ./gradlew assembleRelease
# → android/app/build/outputs/apk/release/app-release.apk
```

Bu APK'yı WhatsApp / Drive ile telefona gönderip açarak kurabilirsiniz.

**EAS ile bulutta (indirme linki + QR kod):**

```bash
npx eas-cli@latest login
npx eas-cli@latest build -p android --profile preview
```

Derleme bitince verilen linki ya da QR kodu telefonda açıp APK'yı kurabilirsiniz.

Yerel release derlemesi şimdilik geliştirme anahtarıyla imzalanır; kişisel kullanım için yeterli.
APK tüm işlemci türlerini içerdiği için ~65 MB'tır; yalnızca güncel telefonlar için
`./gradlew assembleRelease -PreactNativeArchitectures=arm64-v8a` ile küçültülebilir.
Play Store için EAS'in imzalama (credentials) özelliği kullanılmalı.

## Bilinen sınırlar (Android'in izin vermedikleri)

Normal bir uygulama şunları **değiştiremez**: ekran boyutu (DPI), koyu tema, yüksek kontrastlı
metin, renk düzeltme, kilit ekranı türü ve varsayılan ana ekran uygulaması.

**Önemli:** Uygulama silinmeden önce Kolay mod kapatılmalı. Android, silinen uygulamaya son
bir işlem yapma şansı vermez; kapatılmazsa değiştirilen ayarlar telefonda öyle kalır.

İlk sürüm (saf Kotlin / Jetpack Compose) git geçmişinde: `ce41b89`.
