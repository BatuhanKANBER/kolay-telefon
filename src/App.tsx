import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';

import { AlertHost } from './components/Dialogs';
import { MaxFontScale } from './components/Txt';
import { SettingsScreen } from './screens/SettingsScreen';

/** Uygulama simgesiyle açılan ekran (MainActivity): bakım verenin ayarlar ekranı. */
export default function App() {
  return (
    <SafeAreaProvider>
      <MaxFontScale.Provider value={1.2}>
        <StatusBar style="dark" />
        <SettingsScreen />
        <AlertHost />
      </MaxFontScale.Provider>
    </SafeAreaProvider>
  );
}
