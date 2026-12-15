const { withGradleProperties } = require('expo/config-plugins');

/**
 * APK boyutunu küçültür; uygulamanın davranışını değiştirmez.
 *
 * - Yalnızca ARM işlemciler: x86 / x86_64 kitaplıkları yalnızca bilgisayardaki öykünücülerde
 *   (ve neredeyse hiç satılmayan birkaç tablette) işe yarar ama APK'nın yarısını kaplıyordu.
 *   armeabi-v7a, eski / ucuz 32 bit telefonlar için kalır.
 * - Yerel kitaplıklar APK içinde sıkıştırılır: indirilen dosya çok küçülür. Android bunları
 *   kurulumda açar; uygulama aynı biçimde çalışır.
 * - R8: kullanılmayan Java/Kotlin kodu ayıklanır ve küçültülür (şablonda zaten açıktı).
 * - Kullanılmayan kaynaklar (görseller, düzenler, dizgeler) ayıklanır.
 * - Hareketli GIF ve Fresco WebP kod çözücüleri çıkarılır: uygulama yalnızca PNG (uygulama
 *   simgeleri) ve JPEG (kişi fotoğrafları) gösterir. Durağan WebP'yi Android zaten kendisi çözer.
 */
const PROPERTIES = {
  reactNativeArchitectures: 'armeabi-v7a,arm64-v8a',
  'expo.useLegacyPackaging': 'true',
  'android.enableMinifyInReleaseBuilds': 'true',
  'android.enableShrinkResourcesInReleaseBuilds': 'true',
  'expo.gif.enabled': 'false',
  'expo.webp.enabled': 'false',
  'expo.webp.animated': 'false',
};

module.exports = function withKolaySize(config) {
  return withGradleProperties(config, (cfg) => {
    for (const [key, value] of Object.entries(PROPERTIES)) {
      const item = cfg.modResults.find((p) => p.type === 'property' && p.key === key);
      if (item) item.value = value;
      else cfg.modResults.push({ type: 'property', key, value });
    }
    return cfg;
  });
};
