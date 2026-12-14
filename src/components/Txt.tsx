import { createContext, useContext } from 'react';
import { Text, type TextProps } from 'react-native';

/**
 * Telefonun yazı boyutu çok büyütüldüğünde (ör. %200) kendi ekranlarımızın taşmaması için
 * uygulama içindeki büyütmeyi sınırlar. Diğer uygulamalar etkilenmez.
 */
export const MaxFontScale = createContext(1.2);

export function Txt(props: TextProps) {
  const max = useContext(MaxFontScale);
  return <Text maxFontSizeMultiplier={max} {...props} />;
}
