# Kolay Telefon

Android telefonları yaşlı kullanıcılar için sadeleştiren uygulama.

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

## "Eski haline dönme" nasıl çalışıyor?

`system/ActivationManager.kt`

1. Bir ayar telefona **ilk kez** uygulanmadan önce telefondaki mevcut değer okunur ve diske
   senkron olarak yazılır (anlık görüntü / *snapshot*).
2. Anlık görüntü yalnızca yoksa alınır. Uygulama çökse, telefon yeniden başlasa ya da
   AKTİFLEŞTİR'e iki kez basılsa bile gerçek orijinal değer kaybolmaz.
3. Kolay mod açıkken bir ayar değiştirilirse anında uygulanır; bir ayar kapatılırsa yalnızca
   o ayar eski haline döner.
4. KAPAT'a basınca bütün anlık görüntüler geri yazılır ve silinir. Geri yazılamayan bir ayar
   olursa (ör. izin geri alınmışsa) kaydı silinmez, ekranda **Tekrar dene** kartı çıkar.
5. Basit ana ekran, manifestte **kapalı** duran bir HOME aktivitesidir. Kolay mod açılınca
   etkinleştirilir; kapanınca devre dışı bırakılır ve sistem önceki ana ekrana döner. Önceki
   ana ekran üçüncü parti bir uygulamaysa ve sistem ona dönmezse kullanıcıdan seçmesi istenir.

Her ayar `system/Features.kt` içinde `capture / apply / restore` üçlüsüyle tanımlı. Yeni bir
ayar eklemek için bir `Feature` yazıp `Features.all` listesine eklemek yeterli.

## Proje yapısı

```
app/src/main/java/com/kolaytelefon/
├── data/        Profile (seçilen ayarlar, JSON) + ProfileRepository (SharedPreferences)
├── system/      Features (ayarlar), ActivationManager (aç/kapat + snapshot),
│                HomeHelper (ana ekran), Actions (arama, uygulama açma)
└── ui/
    ├── settings/  Bakım verenin kullandığı ayarlar ekranı
    ├── home/      Basit ana ekran (HOME) + önizleme
    ├── common/    Ortak bileşenler (uygulama simgesi, diyaloglar)
    └── theme/
```

Kotlin + Jetpack Compose (Material 3), minSdk 26 (Android 8.0), targetSdk 36.

## Derleme

Android Studio ile klasörü açın ya da:

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Test sırasında izinleri adb ile hızlıca vermek için:

```bash
adb shell appops set com.kolaytelefon WRITE_SETTINGS allow
adb shell pm grant com.kolaytelefon android.permission.CALL_PHONE
```

## Bilinen sınırlar (Android'in izin vermedikleri)

Normal bir uygulama şunları **değiştiremez**: ekran boyutu (DPI), koyu tema, yüksek kontrastlı
metin, renk düzeltme, kilit ekranı türü. Bunlar için ya kullanıcı Ayarlar'dan elle yapmalı ya da
uygulamaya adb ile `WRITE_SECURE_SETTINGS` verilmeli / uygulama "cihaz sahibi" (device owner)
olarak kurulmalı. Bunlar ileride isteğe bağlı "gelişmiş mod" olarak eklenebilir.

**Önemli:** Uygulama silinmeden önce Kolay mod kapatılmalı. Android, silinen uygulamaya son
bir işlem yapma şansı vermez; kapatılmazsa değiştirilen ayarlar telefonda öyle kalır.
