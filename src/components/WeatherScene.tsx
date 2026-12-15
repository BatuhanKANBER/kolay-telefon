import { requireNativeView } from 'expo';
import { StyleSheet, type ViewProps } from 'react-native';

import type { SceneKind, Sky } from '../weather';

type NativeProps = ViewProps & { kind: SceneKind; heavy: number; isDay: boolean; topInset: number };

/**
 * Ana ekranın arkasındaki hava sahnesi: güneşli havada güneş, gece ay ve yıldızlar, bulutlu havada
 * süzülen bulutlar, yağmurda damlalar, karda kar taneleri, siste kayan sis.
 *
 * Çizimi Android tarafındaki tek bir görünüm yapar (WeatherSceneView.kt): JS'i meşgul etmez, ekran
 * kapalıyken ya da üstte başka bir şey varken durur, "animasyonları kaldır" açıksa kıpırdamaz.
 * Dokunmaları ve ekran okuyucuyu engellemez.
 */
const NativeWeatherScene = requireNativeView<NativeProps>('KolaySystem');

export function WeatherScene({ sky, top }: { sky: Sky; top: number }) {
  return (
    <NativeWeatherScene
      style={StyleSheet.absoluteFill}
      pointerEvents="none"
      importantForAccessibility="no-hide-descendants"
      kind={sky.kind}
      heavy={sky.heavy}
      isDay={sky.isDay}
      topInset={top}
    />
  );
}
