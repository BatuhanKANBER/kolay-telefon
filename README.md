# 📱 Kolay Telefon

**Android telefonu annenize, babanıza ya da büyükannenize göre tek düğmeyle sadeleştirin.
Tek düğmeyle de eski haline döndürün.**

Büyük yazılar, büyük düğmeler, fotoğrafa dokunarak arama, ana ekranda **hava durumu** (isterseniz
havaya göre değişen hareketli bir arka planla), isteğe bağlı kocaman bir **ACİL YARDIM** düğmesi ve
alarm gibi çalan **ilaç hatırlatıcısı**. Telefonun kendi ayarları kaybolmaz: **KAPAT**'a bastığınızda
telefon, Kolay Telefon'u açmadan önceki haline **aynen** döner.

<table>
  <tr>
    <th>Siz ayarlarsınız…</th>
    <th>…onlar bunu görür</th>
    <th>İlaç saati gelince</th>
  </tr>
  <tr>
    <td><img src="docs/images/ayarlar-kapali.png" width="250" alt="Kolay Telefon ayarlar ekranı"></td>
    <td><img src="docs/images/ana-ekran-hava.png" width="250" alt="Sade ana ekran: en üstte hava durumu, güneşli ve bulutlu gökyüzü, büyük saat, ACİL YARDIM, fotoğraflı kişiler"></td>
    <td><img src="docs/images/hatirlatma.png" width="250" alt="Hatırlatma ekranı: saat, Tansiyon ilacı, TAMAM ve 10 DAKİKA SONRA düğmeleri"></td>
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
      👉 <a href="https://expo.dev/artifacts/eas/1jeFaxclxGaKRMF6jc3UrpbjK3d9jWbJ_ygcbsELI-0.apk"><b>Kolay Telefon APK'sını indir</b></a> (sürüm 0.5.0, ~14 MB)<br>
      <sub>Derleme sayfası: <a href="https://expo.dev/accounts/batuhankanber/projects/kolay-telefon/builds/e6d6c855-cd7b-4540-86ad-5e9d6b9a64c2">expo.dev üzerinde</a></sub>
    </td>
  </tr>
</table>

> [!NOTE]
> - **Android 7.0 ve üzeri** telefonlarda çalışır.
> - İndirme bağlantısı **5 Ocak 2027'ye kadar** geçerlidir. Sonrasında yeni bir derleme
>   gerekir (sayfanın en altındaki **Geliştiriciler için** bölümüne bakın).
> - Uygulama Play Store'da değildir, bu yüzden kurulumda telefon bir kez izin ister. Bu normaldir.
> - **Önceki bir sürümden (0.2.0 – 0.4.2) güncelliyorsanız** yeni APK'yı doğrudan kurun; ayarlarınız
>   ve Kolay mod olduğu gibi kalır.

**0.5.0'da yeni:** kişiye dokununca arama tuş takımına uğramadan başlar (izin gerekirse telefon sorar);
rehberde kayıtlı fotoğraflar kendiliğinden gelir; kişiler **Sırala** ile sürüklenerek sıralanır.

**0.4.2'de yeni:** uygulama dosyası ~65 MB'tan ~14 MB'a küçüldü (uygulama aynı biçimde çalışır).
Güneşli ve parçalı bulutlu havada ana ekran artık birbirinden farklı görünür.

**0.4.0'da yeni:** ana ekranda hava durumu, isteğe bağlı havaya göre hareketli arka plan (güneş,
bulut, yağmur damlası, kar tanesi, ay ve yıldızlar) ve kişi düğmesinde *isim / fotoğraf / ikisi birden*
seçeneği (tüm kişilere ya da kişi başına).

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
| **Rehber fotoğrafları** (isteğe bağlı) | Hızlı arama kişilerinin rehberde kayıtlı fotoğrafını kendiliğinden kullanmak için. |
| **Rahatsız Etmeyin erişimi** *(isteğe bağlı)* | Telefon sessizdeyken de zil sesini açabilmek ve sonra geri alabilmek için. |
| **Bildirimler** *(hatırlatıcı kullanacaksanız)* | Hatırlatıcının sesli çalabilmesi için. İlk hatırlatıcıyı kaydedince telefon kendisi sorar; **İzin ver**'e dokunun. |

### 3. Ayarları seçin

Aşağı kaydırdıkça **Ekran**, **Ses**, **Hatırlatıcılar** ve **Basit ana ekran** bölümlerini göreceksiniz.
Her ayarın yanındaki anahtarla o ayarı açıp kapatabilirsiniz.

<table>
  <tr>
    <td><img src="docs/images/ayarlar-ekran.png" width="250" alt="Ekran ayarları: yazı boyutu, parlaklık, ekran kapanma süresi"></td>
    <td><img src="docs/images/ayarlar-renk.png" width="250" alt="Basit ana ekran ayarları: 17 arka plan rengi, düğmeler"></td>
    <td><img src="docs/images/ayarlar-kisiler.png" width="250" alt="Hızlı arama kişileri, kişilerin dizilişi ve kişi düğmesinde ne görüneceği"></td>
  </tr>
  <tr>
    <td align="center"><sub>Yazı boyutu, parlaklık, ekranın ne zaman kararacağı…</sub></td>
    <td align="center"><sub>Ana ekranın rengi ve düğmeleri</sub></td>
    <td align="center"><sub>Kişiler, dizilişi ve düğmede ne görüneceği</sub></td>
  </tr>
</table>

**Basit ana ekran** bölümünde şunları seçersiniz:

- **Arka plan rengi:** 17 renk: krem, beyaz, gri, bej, sarı, şeftali, pembe, lila, mavi, turkuaz,
  yeşil ve koyu renkler (lacivert, koyu yeşil, bordo, mor, antrasit, siyah). Koyu renk seçilince
  saat ve yazılar kendiliğinden beyaza döner; her renkte yazılar yüksek kontrastla okunur.
- **Düğmeler:** Telefon, Mesajlar, Kamera, Fotoğraflar, Rehber.
- **Uygulamalar:** WhatsApp, YouTube gibi sık kullanılanlar (**Uygulama ekle / çıkar**).
- **Hızlı arama kişileri:** **Rehberden seç** ya da **Elle ekle**. Kişinin yuvarlak resmine ya da
  yanındaki 📷 düğmesine dokunup galeriden **fotoğraf** ekleyebilirsiniz. Rehber izni verildiyse
  numaranın rehberde kayıtlı fotoğrafı kendiliğinden gelir. Yerlerini değiştirmek için **Sırala**'ya
  dokunun; kişiyi basılı tutup istediğiniz yere sürükleyin.
- **Kişilerin dizilişi:** **Liste** (geniş düğmeler) ya da **Izgara 2'li / 3'lü / 4'lü** (yan yana kareler).
- **Kişi düğmesinde ne görünsün?** **İsim ve fotoğraf**, **Yalnızca isim** ya da **Yalnızca fotoğraf**
  (okuma güçlüğü çekenler için). Seçim tüm kişilere uygulanır; bir kişiyi ayrıca ayarlamak için
  listede kişinin **adına** dokunun. Fotoğrafı olmayan kişinin baş harfi görünür.
- **Hava durumu:** Ana ekranın en üstünde şu anki sıcaklık, gökyüzü, bugünün en düşük / en yüksek
  sıcaklığı ve yağış uyarısı. **Yer seç** ile il, ilçe ya da köy adını yazıp seçin
  (aşağıdaki **Hava durumu** bölümüne bakın).
- **ACİL YARDIM düğmesi** *(isteğe bağlı)*: Açıksa ana ekranın üstünde büyük kırmızı düğme çıkar.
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

## 🌤️ Hava durumu ve hareketli arka plan

<table>
  <tr>
    <td><img src="docs/images/ayarlar-hava.png" width="250" alt="Hava durumu ayarları: yer seçimi, arka plan havaya göre değişsin, görünümleri deneyin"></td>
    <td>
      Ayarlarda <b>Basit ana ekran → Hava durumu</b>'nu açın ve <b>Yer seç</b>'e dokunun. İl, ilçe ya
      da köy adını yazıp listeden seçin. Aynı adlı çok yer varsa ilini de yazın: <i>"Kadıköy İstanbul"</i>.<br><br>
      Ana ekranın en üstünde şu anki <b>sıcaklık</b> ve <b>gökyüzü</b>, bugünün <b>en düşük / en yüksek</b>
      sıcaklığı görünür. Bugün yağış olasılığı %50 ve üstündeyse <b>"Bugün yağış bekleniyor"</b> yazar.<br><br>
      Bilgi yarım saatte bir yenilenir. İnternet yoksa son alınan bilgi gösterilir.
      Konum izni gerekmez; yeri siz seçersiniz.
    </td>
  </tr>
</table>

İsteğe bağlı **Arka plan havaya göre değişsin** açıkken ana ekranın zemini havaya göre değişir ve
hafifçe hareket eder:

<table>
  <tr>
    <td><img src="docs/images/hava-gunesli.png" width="190" alt="Güneşli: mavi gökyüzü ve ışınları dönen güneş"></td>
    <td><img src="docs/images/hava-yagmurlu.png" width="190" alt="Yağmurlu: bulutlar ve düşen yağmur damlaları"></td>
    <td><img src="docs/images/hava-karli.png" width="190" alt="Karlı: düşen kar taneleri"></td>
    <td><img src="docs/images/hava-gece.png" width="190" alt="Gece: lacivert gökyüzü, ay ve yıldızlar"></td>
  </tr>
  <tr>
    <td align="center"><sub>Güneşli: mavi gökyüzü, güneş</sub></td>
    <td align="center"><sub>Yağmurlu: damlalar</sub></td>
    <td align="center"><sub>Karlı: kar taneleri</sub></td>
    <td align="center"><sub>Gece: ay ve yıldızlar</sub></td>
  </tr>
</table>

- Bulutlu havada bulutlar süzülür, siste sis kayar, fırtınada koyu bulutlar ve sağanak görünür
  (göz yormasın diye şimşek çakması yoktur).
- Yazılar her zeminde okunaklı kalır; koyu zeminde saat ve yazılar kendiliğinden beyaza döner.
- **Görünümleri deneyin** düğmeleri her havayı örnek bilgilerle önizler; o havayı beklemeniz gerekmez.
- Hava durumu alınamazsa seçtiğiniz **arka plan rengi** kullanılır.
- Ekran kapalıyken ya da başka bir uygulama açıkken hareket durur, pil harcamaz. Telefonda
  **Erişilebilirlik → Animasyonları kaldır** açıksa resim hareketsiz durur.

---

## 💊 İlaç hatırlatıcısı

<table>
  <tr>
    <td><img src="docs/images/ayarlar-hatirlaticilar.png" width="250" alt="Hatırlatıcılar listesi: 08:00 Şeker ölçümü, 09:00 Tansiyon ilacı, 10:40 İlaç zamanı"></td>
    <td><img src="docs/images/hatirlatici-duzenle.png" width="250" alt="Hatırlatıcı düzenleme: öneriler, saat ve günler"></td>
    <td><img src="docs/images/hatirlatma.png" width="250" alt="Çalan hatırlatma ekranı"></td>
  </tr>
  <tr>
    <td align="center"><sub>Ayarlar → Hatırlatıcılar</sub></td>
    <td align="center"><sub>Ne, saat kaçta, hangi günler</sub></td>
    <td align="center"><sub>Zamanı gelince</sub></td>
  </tr>
</table>

1. Ayarlarda **Hatırlatıcılar** bölümünde **Hatırlatıcı ekle**'ye dokunun.
2. **Ne hatırlatılsın?** Kendiniz yazın ya da önerilerden seçin (*İlaç zamanı, Tansiyon ilacı,
   Şeker ilacı, Şeker ölçümü, Su için*).
3. **Saati** büyük oklarla ayarlayın. **Günleri** seçin: *Her gün* ya da yalnızca istediğiniz günler
   (ör. Pzt, Çar).
4. **Dene**'ye basarak nasıl çalacağını hemen görün, sonra **Kaydet**.

Zamanı gelince:

- **Alarm sesi** çalar ve telefon titrer. Telefon kilitli ve ekranı kapalı olsa bile **ekran yanar**,
  büyük yazıyla saat ve ne hatırlatıldığı görünür.
- **TAMAM** alarmı susturur. **10 DAKİKA SONRA** 10 dakika sonra yeniden çaldırır.
- Kimse dokunmazsa alarm 10 dakika boyunca çalar.
- Alarm, telefonun **alarm ses seviyesini** kullanır. Telefon sessizde ya da titreşimde olsa da çalar.

Her hatırlatıcının yanındaki anahtarla geçici olarak kapatabilir, 🗑 ile silebilirsiniz. Telefon
yeniden başlasa da hatırlatıcılar kendiliğinden yeniden kurulur.

> [!NOTE]
> Hatırlatıcılar yalnızca **Kolay mod açıkken** çalar. **KAPAT**'a basınca hepsi durur ve telefon yine
> tamamen eski haline döner. Hatırlatıcılarınız silinmez; Kolay modu yeniden açınca kaldığı yerden devam eder.
>
> Bir izin eksikse (bildirimler, kilit ekranında tam ekran alarm, tam zamanında çalma) bölümde
> **İzin ver** düğmeli bir uyarı çıkar.

---

## 👵 Telefonu kullanan kişi ne görür?

<table>
  <tr>
    <td><img src="docs/images/ana-ekran.png" width="250" alt="Ana ekranın üstü"></td>
    <td><img src="docs/images/ana-ekran-alt.png" width="250" alt="Ana ekranın altı"></td>
    <td><img src="docs/images/acil-yardim.png" width="250" alt="ACİL YARDIM onayı"></td>
  </tr>
  <tr>
    <td><img src="docs/images/ana-ekran-izgara.png" width="250" alt="Mavi zeminde fotoğraflı 2'li ızgara"></td>
    <td><img src="docs/images/ana-ekran-lacivert.png" width="250" alt="Lacivert zeminde kişi listesi"></td>
    <td><img src="docs/images/hatirlatma.png" width="250" alt="Hatırlatma ekranı"></td>
  </tr>
</table>

- **Kocaman saat ve tarih:** Günü ve saati gözlük takmadan görür.
- **Pil durumu:** Telefonun şarja ihtiyacı olup olmadığını gösterir.
- **ACİL YARDIM:** Yanlışlıkla basılmasın diye önce *"Acil yardım aransın mı?"* diye sorar.
  **EVET, ARA** derse acil durum kişisini arar.
- **Hava durumu:** Bugün hava nasıl, yağmur yağacak mı, ana ekranın en üstünde.
- **Kişi kartları ya da fotoğraflar:** Ayşe'ye, Mehmet'e tek dokunuşla arama yapar. Kişinin
  fotoğrafına ya da adına dokunmak yeter.
- **Sevdiği renk ya da gökyüzü:** Ana ekranın zemini 17 renkten biri olabilir ya da havaya göre değişir.
- **İlaç saati:** Hatırlatıcı çalınca ekranda büyük yazıyla görünür; **TAMAM**'a basmak yeter.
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
| **Hatırlatıcılar** | Ne hatırlatılacağı, saat, günler; aç / kapat | İlaç saati gibi zamanlarda alarm çalar, ekranda büyük yazıyla gösterir |
| **Basit ana ekran** | Düğmeler, uygulamalar, kişiler, acil durum kişisi, şifre | Telefonun ana ekranını sade, büyük düğmeli ekranla değiştirir |
| **Arka plan rengi** | 11 açık, 6 koyu renk | Ana ekranın zemini; koyu renkte yazılar beyaza döner |
| **Hava durumu** | Açık / kapalı, yer (il, ilçe, köy) | Ana ekranın en üstünde sıcaklık, gökyüzü, en düşük / en yüksek ve yağış uyarısı |
| **Arka plan havaya göre değişsin** | Açık / kapalı | Güneş, bulut, yağmur, kar, sis, fırtına ve gece için hareketli zemin |
| **Kişilerin dizilişi** | Liste · Izgara 2'li · 3'lü · 4'lü | Geniş düğmeler ya da yan yana kareler |
| **Kişi düğmesinde ne görünsün?** | İsim ve fotoğraf · Yalnızca isim · Yalnızca fotoğraf | Tüm kişilere ya da kişi başına ayrı ayrı |
| **ACİL YARDIM düğmesi** | Açık / kapalı | Ana ekranın üstündeki büyük kırmızı düğme (önce onay sorar) |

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
<summary><b>Hatırlatıcı çalmadı.</b></summary>

- Kolay mod açık mı? Hatırlatıcılar yalnızca Kolay mod açıkken çalar.
- Hatırlatıcının yanındaki anahtar açık mı, günleri doğru mu?
- Ayarlardaki **Hatırlatıcılar** bölümünde **İzin ver** uyarısı var mı? Varsa dokunup izni verin.
- Telefonun **alarm ses seviyesi** kısık olmasın.
- Bazı telefonlarda (Xiaomi, Huawei, Oppo vb.) "pil tasarrufu" uygulamaları arka planda durdurabilir.
  Telefonun ayarlarından Kolay Telefon için pil kısıtlamasını kaldırın.
</details>

<details>
<summary><b>Hava durumu nereden geliyor? İnternet yokken ne olur?</b></summary>

Bilgi, ücretsiz ve açık bir hava durumu servisinden ([Open-Meteo](https://open-meteo.com)) alınır.
Hesap, anahtar ya da konum izni gerekmez. Servise yalnızca yer ararken yazdığınız ad ve seçtiğiniz
yerin koordinatları gider.
İnternet yokken son alınan bilgi gösterilir (12 saatten eskiyse gösterilmez); 1 saatten eski
bilginin altında *"Son bilgi saat …"* yazar.
</details>

<details>
<summary><b>Hareketli arka plan pili bitirir mi?</b></summary>

Hayır. Resmi telefonun kendisi tek bir yüzeye çizer; ekran kapalıyken ya da başka bir uygulama
açıkken hiç çizilmez. Yavaş hareketler (bulut, güneş, yıldız) saniyede 15, kar 30 kare çizilir;
yalnızca yağmur akıcı görünsün diye her ekran karesinde çizilir. Yine de isterseniz ayarı kapatın:
hava durumu kartı aynen kalır, zemin seçtiğiniz renk olur.
</details>

<details>
<summary><b>"Doğrudan arama" iznini vermezsem ne olur?</b></summary>

Kişiye dokunulduğunda arama hemen başlamaz; telefon uygulaması numara yazılmış olarak açılır.
Aramak için yeşil tuşa bir kez daha basmak gerekir. İzin verilmemişse kişiye dokunulduğunda yeniden
sorulur. 112 gibi acil numaralarda Android, izin olsa da tuş takımını açar.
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
├── components/           Ortak arayüz parçaları, diyaloglar, uygulama seçici, hava durumu yer seçimi
├── weather.ts            Hava durumu (Open-Meteo), önbellek, havaya göre zemin renkleri
├── store.ts              Profil + durum; iki ekran aynı JS ortamını paylaşır
└── profile.ts            Profil tipi (Kotlin'deki Profile ile aynı alanlar)
modules/kolay-system/     Yerel Expo modülü (Kotlin): JS'in yapamadığı her şey
└── android/src/main/java/com/kolaytelefon/system/
    ├── KolaySystemModule.kt   JS köprüsü
    ├── Features.kt            Her sistem ayarı: capture / apply / restore
    ├── ActivationManager.kt   Aç/kapat + "anlık görüntü" (snapshot)
    ├── SimpleHomeActivity.kt  HOME aktivitesi (arayüzü RN'deki "KolayHome")
    ├── Reminders.kt           Hatırlatıcı alarmları (AlarmManager), bildirim ve ses
    ├── ReminderActivity.kt    Çalan hatırlatmanın büyük penceresi (kilit ekranında da açılır)
    ├── ReminderReceiver.kt    Alarm / TAMAM / erteleme; açılışta alarmları yeniden kurma
    ├── ContactPhotos.kt       Kişi fotoğraflarını kırpıp uygulama içine kaydetme
    ├── WeatherSceneView.kt    Ana ekranın hareketli hava sahnesi (tek Canvas görünümü)
    ├── HomeHelper.kt, Actions.kt, Profile.kt
plugins/
├── withKolayConfigChanges.js  MainActivity yazı boyutu değişince yeniden oluşturulmasın (beyaz ekran olmasın)
└── withKolaySize.js           APK boyutu: yalnızca ARM, sıkıştırılmış kitaplıklar, R8 + kaynak ayıklama
scripts/subset-icons.py   Yalnızca kullanılan simgeleri içeren yazı tipi (assets/fonts/KolayIcons.ttf)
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
6. Hatırlatıcılar `AlarmManager.setAlarmClock` ile yalnızca Kolay mod açıkken kurulur; KAPAT
   hepsini iptal eder. Telefon yeniden başlayınca, uygulama güncellenince ya da saat dilimi
   değişince `ReminderBootReceiver` alarmları yeniden kurar.
7. Anlık görüntüler bulut yedeğine ve telefon değiştirirken yapılan aktarıma dahil edilmez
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

Simgeler, Material Icons'tan yalnızca kullanılanları içeren küçük bir yazı tipinden gelir
(`assets/fonts/KolayIcons.ttf`, ~7 KB; tam yazı tipi ~350 KB). Yeni bir simge adı kullanınca
tip kontrolü `IconName` hatası verir; yazı tipini yeniden üretin:

```bash
python3 scripts/subset-icons.py   # gerekirse önce: pip install fonttools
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
APK yalnızca ARM telefonlar (armeabi-v7a, arm64-v8a) içindir; `plugins/withKolaySize.js` x86
kitaplıklarını çıkarır. Intel Mac'teki x86_64 bir öykünücüye kurmak için
`./gradlew assembleRelease -PreactNativeArchitectures=x86_64` ile derleyin.
</details>

İlk sürüm (saf Kotlin / Jetpack Compose) git geçmişinde: `ce41b89`.
