const { AndroidConfig, withAndroidManifest } = require('expo/config-plugins');

/**
 * Kolay mod telefonun yazı boyutunu (fontScale) değiştirir. MainActivity bu değişikliği kendisi
 * karşılamazsa Android onu yok edip yeniden oluşturur: ayarlar ekranı bir süre (yavaş telefonlarda
 * uzun süre) beyaz kalır ve kaydırma konumu kaybolur. Değişikliği yerinde karşılamasını sağlar;
 * React Native yeni yazı boyutunu kendisi uygular.
 */
module.exports = function withKolayConfigChanges(config) {
  return withAndroidManifest(config, (cfg) => {
    const activity = AndroidConfig.Manifest.getMainActivityOrThrow(cfg.modResults);
    const changes = (activity.$['android:configChanges'] ?? '').split('|').filter(Boolean);
    if (!changes.includes('fontScale')) changes.push('fontScale');
    activity.$['android:configChanges'] = changes.join('|');
    return cfg;
  });
};
