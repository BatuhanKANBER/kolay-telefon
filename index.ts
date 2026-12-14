import { registerRootComponent } from 'expo';
import { AppRegistry } from 'react-native';

import App from './src/App';
import HomeRoot from './src/HomeRoot';

// Ayarlar ekranı: MainActivity ("main").
registerRootComponent(App);

// Basit ana ekran: SimpleHomeActivity (modules/kolay-system) bu adı açar.
AppRegistry.registerComponent('KolayHome', () => HomeRoot);
