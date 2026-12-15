import { useEffect } from 'react';
import { AppState } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';

import { HomeScreen } from './screens/HomeScreen';
import { refresh } from './store';

/** Telefonun ana ekranı (SimpleHomeActivity, "KolayHome" bileşeni). */
export default function HomeRoot() {
  useEffect(() => {
    // Not: Ana ekranda geri tuşunu SimpleHomeActivity yutar. Burada JS'te yutulmamalı: ayarlar
    // ekranı da aynı JS ortamını paylaştığından orada da geri tuşu çalışmaz hale gelirdi.
    // Ayarlar başka ekranda değiştiyse ana ekrana dönünce güncel olsun.
    const app = AppState.addEventListener('change', (s) => {
      if (s === 'active') refresh();
    });
    return () => app.remove();
  }, []);

  return (
    <SafeAreaProvider>
      {/* Durum çubuğu simgelerinin rengini (zemine göre açık/koyu) SimpleHomeActivity belirler.
          Burada <StatusBar> kullanılmamalı: JS ortamı ortak olduğundan ayarlar ekranına da uygulanır. */}
      <HomeScreen />
    </SafeAreaProvider>
  );
}
