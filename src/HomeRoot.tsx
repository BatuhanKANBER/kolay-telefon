import { StatusBar } from 'expo-status-bar';
import { useEffect } from 'react';
import { AppState, BackHandler } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';

import { HomeScreen } from './screens/HomeScreen';
import { refresh } from './store';

/** Telefonun ana ekranı (SimpleHomeActivity, "KolayHome" bileşeni). */
export default function HomeRoot() {
  useEffect(() => {
    // Ana ekrandayken geri tuşu hiçbir şey yapmaz.
    const back = BackHandler.addEventListener('hardwareBackPress', () => true);
    // Ayarlar başka ekranda değiştiyse ana ekrana dönünce güncel olsun.
    const app = AppState.addEventListener('change', (s) => {
      if (s === 'active') refresh();
    });
    return () => {
      back.remove();
      app.remove();
    };
  }, []);

  return (
    <SafeAreaProvider>
      <StatusBar style="dark" />
      <HomeScreen />
    </SafeAreaProvider>
  );
}
