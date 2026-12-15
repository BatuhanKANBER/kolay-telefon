# 📱 Kolay Telefon

**Android telefonu annenize, babanıza ya da büyükannenize göre tek düğmeyle sadeleştirin.
Tek düğmeyle de eski haline döndürün.**

Büyük yazılar, büyük düğmeler, tek dokunuşla arama ve kocaman bir **ACİL YARDIM** düğmesi.
Telefonun kendi ayarları kaybolmaz: **KAPAT**'a bastığınızda telefon, Kolay Telefon'u
açmadan önceki haline **aynen** döner.

<table>
  <tr>
    <th>Siz ayarlarsınız…</th>
    <th>…onlar bunu görür</th>
    <th>Acil durumda</th>
  </tr>
  <tr>
    <td><img src="docs/images/ayarlar-kapali.png" width="250" alt="Kolay Telefon ayarlar ekranı"></td>
    <td><img src="docs/images/ana-ekran.png" width="250" alt="Sade ana ekran: büyük saat, pil, ACİL YARDIM, kişiler"></td>
    <td><img src="docs/images/acil-yardim.png" width="250" alt="Acil yardım onay penceresi"></td>
  </tr>
</table>

---

## ⬇️ İndir

<table>
  <tr>
    <td width="260" align="center">
      <img src="docs/images/qr-apk.png" width="240" alt="Kolay Telefon APK indirme QR kodu"><br>
      <sub>Telefonun kamerasıyla okutun</sub>
    </td>
    <td>
      <b>1.</b> Kolay Telefon'u kuracağınız telefonun <b>kamerasını</b> açıp soldaki QR koda tutun.<br>
      <b>2.</b> Çıkan bağlantıya dokunun; uygulama dosyası (APK) iner.<br><br>
      QR okutamıyor musunuz? Bağlantıyı telefonda açın:<br>
      👉 <a href="https://expo.dev/artifacts/eas/ES7Xppe_yNan4G40OFacrJO54cS9ob8n4orzTGJISAE.apk"><b>Kolay Telefon APK'sını indir</b></a> (sürüm 0.2.0, ~65 MB)<br>
      <sub>Derleme sayfası: <a href="https://expo.dev/accounts/batuhankanber/projects/kolay-telefon/builds/b95ab45e-699e-4327-ae84-13235e974c9b">expo.dev üzerinde</a></sub>
    </td>
  </tr>
</table>

> [!NOTE]
> - **Android 7.0 ve üzeri** telefonlarda çalışır.
> - İndirme bağlantısı **28 Aralık 2026'ya kadar** geçerlidir. Sonrasında yeni bir derleme
>   gerekir (sayfanın en altındaki **Geliştiriciler için** bölümüne bakın).
> - Uygulama Play Store'da değildir, bu yüzden kurulumda telefon bir kez izin ister. Bu normaldir.

---

## 🔧 Kurulum (yaklaşık 5 dakika)

### 1. Uygulamayı yükleyin

1. İnen **APK** dosyasına dokunun. Bildirimden ya da **Dosyalar → İndirilenler** klasöründen açabilirsiniz.
2. Telefon *"Bu kaynaktan uygulama yüklenmesine izin verilmiyor"* derse **Ayarlar**'a dokunun.
   Ardından **"Bu kaynaktan izin ver"** anahtarını açıp geri dönün.
3. **Yükle**'ye dokunun.
   - Google Play Protect bir uyarı gösterirse **Ayrıntılar → Yine de yükle**'yi seçin.
     Uygulama Play Store'dan gelmediği için bu uyarı çıkar.

### 2. İzinleri verin

Uygulamayı açın. En üstteki **İzinler** kutusunda her satırın yanında **İzin ver** düğmesi vardır.
İzin verilen satırda yeşil ✓ görünür.

| İzin | Neden gerekli? |
|---|---|
| **Sistem ayarlarını değiştirme** | Yazı boyutu, parlaklık, ekran süresi ve döndürme için. Açılan ekranda anahtarı açıp geri dönün. |
| **Doğrudan arama** | Ana ekrandaki kişilere tek dokunuşla arama için. Verilmezse numara tuşlanmış olarak açılır, yeşil tuşa basmak gerekir. |
| **Rahatsız Etmeyin erişimi** *(isteğe bağlı)* | Telefon sessizdeyken de zil sesini açabilmek ve sonra geri alabilmek için. |

### 3. Ayarları seçin

Aşağı kaydırdıkça **Ekran**, **Ses** ve **Basit ana ekran** bölümlerini göreceksiniz.
Her ayarın yanındaki anahtarla o ayarı açıp kapatabilirsiniz.

<table>
  <tr>
    <td><img src="docs/images/ayarlar-ekran.png" width="260" alt="Ekran ayarları: yazı boyutu, parlaklık, ekran kapanma süresi"></td>
    <td><img src="docs/images/ayarlar-ana-ekran.png" width="260" alt="Basit ana ekran ayarları: düğmeler, uygulamalar, hızlı arama kişileri"></td>
  </tr>
  <tr>
    <td align="center"><sub>Yazı boyutu, parlaklık, ekranın ne zaman kararacağı…</sub></td>
    <td align="center"><sub>Ana ekrandaki düğmeler, uygulamalar ve kişiler</sub></td>
  </tr>
</table>

**Basit ana ekran** bölümünde şunları seçersiniz:

- **Düğmeler:** Telefon, Mesajlar, Kamera, Fotoğraflar, Rehber.
- **Uygulamalar:** WhatsApp, YouTube gibi sık kullanılanlar (**Uygulama ekle / çıkar**).
- **Hızlı arama kişileri:** **Rehberden seç** ya da **Elle ekle**.
- **Acil durum kişisi:** ACİL YARDIM düğmesinin arayacağı kişi. Seçilmezse **112** aranır.
- **Ayarlar şifresi** *(önerilir)*: Ayarlar ekranına sizden başkası girmesin diye.

İsterseniz **Ana ekranı önizle** ile sonucu önceden görebilirsiniz.

### 4. AKTİFLEŞTİR'e basın

<table>
  <tr>
    <td><img src="docs/images/varsayilan-ana-ekran.png" width="260" alt="Varsayılan ana ekran seçimi penceresi"></td>
    <td>
      Yeşil <b>AKTİFLEŞTİR</b> düğmesine basın. Seçtiğiniz ayarlar hemen uygulanır.<br><br>
      Telefon <i>"Kolay Telefon varsayılan ana ekran uygulamanız olsun mu?"</i> diye sorar.
      <b>Kolay Telefon</b>'u seçip <b>Varsayılan olarak ayarla</b>'ya dokunun.<br><br>
      <sub>Ekran görüntüsündeki pencere İngilizcedir; sizin telefonunuzda telefonun kendi dilinde çıkar.</sub><br><br>
      Hepsi bu! Artık ana ekran tuşuna basınca sade ana ekran açılır. 🎉
    </td>
  </tr>
</table>

---

## 👵 Telefonu kullanan kişi ne görür?

<table>
  <tr>
    <td><img src="docs/images/ana-ekran.png" width="250" alt="Ana ekranın üstü"></td>
    <td><img src="docs/images/ana-ekran-alt.png" width="250" alt="Ana ekranın altı"></td>
    <td><img src="docs/images/acil-yardim.png" width="250" alt="ACİL YARDIM onayı"></td>
  </tr>
</table>

- **Kocaman saat ve tarih:** Günü ve saati gözlük takmadan görür.
- **Pil durumu:** Telefonun şarja ihtiyacı olup olmadığını gösterir.
- **ACİL YARDIM:** Yanlışlıkla basılmasın diye önce *"Acil yardım aransın mı?"* diye sorar.
  **EVET, ARA** derse acil durum kişisini arar.
- **Kişi kartları:** Ayşe'ye, Mehmet'e tek dokunuşla arama yapar.
- **Büyük renkli düğmeler:** Telefon, Mesajlar, Kamera, Fotoğraflar ve seçtiğiniz uygulamalar.
- **Kaybolmaz:** Geri tuşu ana ekranı kapatmaz. Yanlışlıkla bir yere basmak telefonu karıştırmaz.

---

## ⚙️ Ayarları sonradan değiştirmek

<table>
  <tr>
    <td><img src="docs/images/ayarlar-acik.png" width="260" alt="Kolay mod AÇIK ayarlar ekranı"></td>
    <td>
      Ana ekranın <b>en altındaki</b> küçük <b>"Ayarlar"</b> yazısına <b>1 saniye basılı tutun</b>.
      Kısa dokunmak bir şey yapmaz; böylece yanlışlıkla açılmaz.<br><br>
      Şifre belirlediyseniz önce şifre sorulur.<br><br>
      Kolay mod açıkken yaptığınız her değişiklik <b>anında</b> telefona uygulanır. Bir ayarı
      kapatırsanız yalnızca o ayar eski haline döner.
    </td>
  </tr>
</table>

---

## ↩️ Telefonu eski haline döndürmek

<table>
  <tr>
    <td><img src="docs/images/kapat-onay.png" width="260" alt="Kolay mod kapatılsın mı? onay penceresi"></td>
    <td>
      1. Ayarlar ekranını açın (yukarıdaki gibi <b>"Ayarlar"</b>'a basılı tutun).<br>
      2. <b>KAPAT – Eski ayarlara dön</b>'e basın.<br>
      3. <b>Evet, kapat</b>'a dokunun.<br><br>
      Yazı boyutu, parlaklık, ekran süresi, döndürme, titreşim, ses seviyeleri ve eski ana ekran
      <b>Kolay Telefon'u açmadan önceki</b> haline döner.<br><br>
      Bir ayar geri yüklenemezse ekranda <b>Tekrar dene</b> kartı çıkar; kayıt silinmez.
    </td>
  </tr>
</table>

> [!IMPORTANT]
> **Uygulamayı silmeden önce mutlaka KAPAT'a basın.** Android, silinen uygulamaya son bir iş
> yapma şansı tanımaz. KAPAT'a basılmadan silinirse büyütülen yazı ve diğer ayarlar telefonda öyle kalır.

---

## 📋 Neler ayarlanabilir?

| Ayar | Seçenekler | Ne işe yarar? |
|---|---|---|
| **Yazı boyutu** | Normal %100 · Biraz büyük %115 · Büyük %130 · Çok büyük %150 · Kocaman %180 · En büyük %200 | Telefondaki **tüm** uygulamalarda yazıları büyütür |
| **Ekran parlaklığı** | %10 – %100 | Ekranı sabit parlaklıkta tutar (otomatik parlaklık kapanır) |
| **Ekran kapanma süresi** | 1 · 2 · 5 · 10 · 30 dakika | Okurken ekran hemen kararmasın |
| **Ekranı dik tut** | Açık / kapalı | Telefon yan çevrilince ekran dönmez |
| **Dokunuşta titreşim** | Açık / kapalı | Bir şeye dokunulduğu hissedilir |
| **Zil sesi** | %10 – %100 | Gelen aramalar duyulsun (sessiz / titreşim modu kapanır) |
| **Görüşme sesi** | %10 – %100 | Konuşurken karşı taraf daha yüksek duyulur |
| **Medya sesi** | %10 – %100 | Video, müzik ve sesli mesajlar |
| **Basit ana ekran** | Düğmeler, uygulamalar, kişiler, acil durum kişisi, şifre | Telefonun ana ekranını sade, büyük düğmeli ekranla değiştirir |

---

## ❓ Sık sorulan sorular

<details>
<summary><b>Telefon kapanıp açılırsa ya da uygulama çökerse eski ayarlarım kaybolur mu?</b></summary>

Hayır. Her ayarın eski değeri, ayar değiştirilmeden **önce** telefona kaydedilir. AKTİFLEŞTİR'e
iki kez basılsa bile ilk (gerçek) değer korunur.
</details>

<details>
<summary><b>KAPAT'tan sonra eski ana ekran gelmedi.</b></summary>

Telefonunuzda önceden başka bir ana ekran uygulaması (launcher) kullanılıyorsa Android bunu
kendiliğinden geri getirmeyebilir. Uygulama sizi ana ekran ayarlarına götürür; oradan eski ana
ekranınızı seçin. Android, normal uygulamaların varsayılan ana ekranı kendi başına seçmesine izin vermez.
</details>

<details>
<summary><b>"Doğrudan arama" iznini vermezsem ne olur?</b></summary>

Kişiye dokunulduğunda arama hemen başlamaz; telefon uygulaması numara yazılmış olarak açılır.
Aramak için yeşil tuşa bir kez daha basmak gerekir.
</details>

<details>
<summary><b>Ekran boyutunu, koyu temayı da değiştirebilir mi?</b></summary>

Hayır. Android normal uygulamaların şunları değiştirmesine izin vermez: ekran boyutu (DPI),
koyu tema, yüksek kontrastlı metin, renk düzeltme, kilit ekranı türü. Bunları telefonun kendi
**Ayarlar → Erişilebilirlik** menüsünden elle yapabilirsiniz.
</details>

<details>
<summary><b>Yeni telefona geçince ayarlar taşınır mı?</b></summary>

Hayır, bilerek taşınmaz. Kaydedilen "eski ayarlar" yalnızca o telefona aittir. Yeni telefonda
uygulamayı kurup ayarları yeniden seçin.
</details>

<details>
<summary><b>Expo Go ile açabilir miyim?</b></summary>

Hayır. Uygulamada telefon ayarlarını değiştiren kendi yerel (Kotlin) kodumuz var; Expo Go bunu
çalıştıramaz. Yukarıdaki APK'yı kurun.
</details>

---

## 💻 Geliştiriciler için

<details>
<summary><b>Teknolojiler ve klasör yapısı</b></summary>

React Native 0.88 + Expo SDK 58 (TypeScript) ve yerel Expo modülü (Kotlin).

```
index.ts                  İki kök bileşen kaydeder: "main" (ayarlar) ve "KolayHome" (ana ekran)
src/
├── App.tsx               Ayarlar ekranının kökü (MainActivity)
├── HomeRoot.tsx          Basit ana ekranın kökü (SimpleHomeActivity)
├── screens/              SettingsScreen (bakım veren), HomeScreen (yaşlı kullanıcı)
├── components/           Ortak arayüz parçaları, diyaloglar, uygulama seçici
├── store.ts              Profil + durum; iki ekran aynı JS ortamını paylaşır
└── profile.ts            Profil tipi (Kotlin'deki Profile ile aynı alanlar)
modules/kolay-system/     Yerel Expo modülü (Kotlin): JS'in yapamadığı her şey
└── android/src/main/java/com/kolaytelefon/system/
    ├── KolaySystemModule.kt   JS köprüsü
    ├── Features.kt            Her sistem ayarı: capture / apply / restore
    ├── ActivationManager.kt   Aç/kapat + "anlık görüntü" (snapshot)
    ├── SimpleHomeActivity.kt  HOME aktivitesi (arayüzü RN'deki "KolayHome")
    ├── HomeHelper.kt, Actions.kt, Profile.kt
docs/images/              README ekran görüntüleri ve indirme QR kodu
```

Ayarların uygulanması ve geri yüklenmesi tamamen Kotlin tarafında yapılır; JS yalnızca arayüzü
çizer. Böylece uygulama çökse bile eski ayarlar kaybolmaz.

`android/` klasörü `npx expo prebuild` ile **üretilir** (git'e girmez). Yerel kod ve manifest
girdileri (izinler, HOME aktivitesi) `modules/kolay-system/android` içindedir.
</details>

<details>
<summary><b>"Eski haline dönme" nasıl çalışıyor?</b></summary>

1. Bir ayar telefona **ilk kez** uygulanmadan önce telefondaki mevcut değer okunur ve diske
   senkron olarak yazılır (anlık görüntü).
2. Anlık görüntü yalnızca yoksa alınır. Uygulama çökse, telefon yeniden başlasa ya da
   AKTİFLEŞTİR'e iki kez basılsa bile gerçek orijinal değer kaybolmaz.
3. Kolay mod açıkken bir ayar değiştirilirse anında uygulanır; bir ayar kapatılırsa yalnızca
   o ayar eski haline döner.
4. KAPAT'a basınca bütün anlık görüntüler geri yazılır ve silinir. Geri yazılamayan bir ayar
   olursa kaydı silinmez, ekranda **Tekrar dene** kartı çıkar.
5. Basit ana ekran, manifestte **kapalı** duran bir HOME aktivitesidir. Kolay mod açılınca
   etkinleştirilir; kapanınca devre dışı bırakılır. Sistem önceki ana ekrana dönmezse uygulama
   kullanıcıyı ana ekran ayarlarına yönlendirir.
6. Anlık görüntüler bulut yedeğine ve telefon değiştirirken yapılan aktarıma dahil edilmez
   (`allowBackup: false` + `kolay_data_extraction_rules.xml`). Aksi halde yeni telefonda KAPAT,
   eski telefonun değerlerini yazardı.
</details>

<details>
<summary><b>Geliştirme ortamında çalıştırma</b></summary>

> Expo Go ile çalışmaz: bir kez "development build" kurulur, sonrası Expo Go gibi QR kodla çalışır.

```bash
npm install

# Bağlı telefona / emülatöre geliştirme sürümünü derleyip kurar ve Metro'yu başlatır
npx expo run:android

# Sonraki seferlerde: sunucuyu başlat, telefondaki uygulamadan QR kodu okut
npx expo start --dev-client

npx tsc --noEmit   # tip kontrolü
```
</details>

<details>
<summary><b>Yeni APK derlemek ve QR kodu güncellemek (EAS)</b></summary>

Proje Expo'da **@batuhankanber/kolay-telefon** olarak kayıtlı (`app.json` → `owner`,
`extra.eas.projectId`). `preview` profili doğrudan kurulabilir bir **APK** üretir.

```bash
npx eas-cli@latest login          # batuhankanber hesabıyla
npx eas-cli@latest build -p android --profile preview
```

Derleme bitince çıktıdaki **APK bağlantısını** (`https://expo.dev/artifacts/eas/....apk`)
README'deki bağlantıyla değiştirin ve QR kodu yeniden üretin:

```bash
npx -y qrcode@1.5.4 -t png -w 480 -m 2 -o docs/images/qr-apk.png "<YENİ APK BAĞLANTISI>" < /dev/null
```

Notlar:

- Ücretsiz planda derleme dosyaları **14 gün** saklanır; bağlantının süresi dolunca yeniden derleyin.
- Uygulama sürümü `app.json`'daki `version` / `android.versionCode` alanlarından gelir
  (`appVersionSource: local`). Yeni sürüm yayınlarken `versionCode`'u artırın.
- EAS, APK'yı kendi sakladığı anahtarla imzalar. Yerelde derlenen bir APK'dan EAS APK'sına
  (ya da tersine) geçerken imzalar farklı olduğu için önce **KAPAT**'a basıp eski uygulamayı silin.
</details>

<details>
<summary><b>Bilgisayarda APK derlemek (EAS olmadan)</b></summary>

```bash
npx expo prebuild --platform android
cd android && ./gradlew assembleRelease
# → android/app/build/outputs/apk/release/app-release.apk
```

Yerel release derlemesi geliştirme anahtarıyla imzalanır; kişisel kullanım için yeterlidir.
APK tüm işlemci türlerini içerdiği için ~65 MB'tır; yalnızca güncel telefonlar için
`./gradlew assembleRelease -PreactNativeArchitectures=arm64-v8a` ile küçültülebilir.
</details>

İlk sürüm (saf Kotlin / Jetpack Compose) git geçmişinde: `ce41b89`.
