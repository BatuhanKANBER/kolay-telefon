import createIconSet from '@expo/vector-icons/createIconSet';
import type { ReactNode } from 'react';
import { Image, Pressable, StyleSheet, Switch, View, type StyleProp, type ViewStyle } from 'react-native';

import { isDarkColor } from '../profile';
import { colors } from '../theme';
import glyphs from './iconGlyphs.json';
import { Txt } from './Txt';

/**
 * Material Icons, yalnızca uygulamanın kullandığı simgelerle (scripts/subset-icons.py üretir).
 * Listede olmayan bir ad tür hatası verir: betiği yeniden çalıştırın.
 */
const MaterialIcons = createIconSet(glyphs, 'kolay-icons', require('../../assets/fonts/KolayIcons.ttf'));

export type IconName = keyof typeof glyphs;

export function Icon({ name, size = 24, color = colors.primary }: { name: IconName; size?: number; color?: string }) {
  return <MaterialIcons name={name} size={size} color={color} />;
}

export function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <View style={styles.card}>
      <Txt style={styles.sectionTitle}>{title}</Txt>
      {children}
    </View>
  );
}

export function Divider() {
  return <View style={styles.divider} />;
}

/** Başlık + açıklama + anahtar. Açıkken altındaki ayrıntılar görünür. */
export function ToggleRow(props: {
  icon: IconName;
  title: string;
  subtitle: string;
  value: boolean;
  onChange: (v: boolean) => void;
  children?: ReactNode;
}) {
  return (
    <View>
      <Pressable
        style={styles.row}
        onPress={() => props.onChange(!props.value)}
        accessibilityRole="switch"
        accessibilityState={{ checked: props.value }}
      >
        <Icon name={props.icon} size={28} />
        <View style={styles.rowText}>
          <Txt style={styles.rowTitle}>{props.title}</Txt>
          <Txt style={styles.rowSubtitle}>{props.subtitle}</Txt>
        </View>
        <Switch
          value={props.value}
          onValueChange={props.onChange}
          trackColor={{ true: colors.primary, false: '#79747E' }}
          thumbColor={colors.white}
        />
      </Pressable>
      {props.value && props.children ? <View style={styles.details}>{props.children}</View> : null}
    </View>
  );
}

export function Chips<T>(props: {
  options: { value: T; label: string }[];
  selected: (value: T) => boolean;
  onSelect: (value: T) => void;
}) {
  return (
    <View style={styles.wrap}>
      {props.options.map((o) => {
        const on = props.selected(o.value);
        return (
          <Pressable
            key={o.label}
            onPress={() => props.onSelect(o.value)}
            style={[styles.chip, on && styles.chipOn]}
            accessibilityRole="button"
            accessibilityState={{ selected: on }}
          >
            {on ? <Icon name="check" size={18} color={colors.text} /> : null}
            <Txt style={styles.chipText}>{o.label}</Txt>
          </Pressable>
        );
      })}
    </View>
  );
}

/** Renk seçici: yuvarlak renk örnekleri, altında adı. */
export function ColorSwatches(props: {
  options: { value: string; label: string }[];
  selected: string;
  onSelect: (value: string) => void;
}) {
  return (
    <View style={styles.wrap}>
      {props.options.map((o) => {
        const on = o.value.toUpperCase() === props.selected.toUpperCase();
        return (
          <Pressable
            key={o.value}
            onPress={() => props.onSelect(o.value)}
            style={styles.swatchItem}
            accessibilityRole="button"
            accessibilityLabel={o.label}
            accessibilityState={{ selected: on }}
          >
            <View style={[styles.swatch, { backgroundColor: o.value }, on && styles.swatchOn]}>
              {on ? <Icon name="check" size={24} color={isDarkColor(o.value) ? colors.white : colors.text} /> : null}
            </View>
            <Txt style={styles.swatchLabel}>{o.label}</Txt>
          </Pressable>
        );
      })}
    </View>
  );
}

/** %10 adımlı yüzde seçici (kaydırıcı yerine; dokunması daha kolay). */
export function PercentStepper({ value, onChange, min = 10 }: { value: number; onChange: (v: number) => void; min?: number }) {
  const set = (v: number) => onChange(Math.max(min, Math.min(100, v)));
  return (
    <View style={styles.stepper}>
      <Pressable style={styles.stepBtn} onPress={() => set(value - 10)} disabled={value <= min} accessibilityLabel="Azalt">
        <Icon name="remove" size={28} color={value <= min ? colors.border : colors.primary} />
      </Pressable>
      <View style={styles.stepBar}>
        <View style={[styles.stepFill, { width: `${value}%` }]} />
        <Txt style={styles.stepText}>%{value}</Txt>
      </View>
      <Pressable style={styles.stepBtn} onPress={() => set(value + 10)} disabled={value >= 100} accessibilityLabel="Artır">
        <Icon name="add" size={28} color={value >= 100 ? colors.border : colors.primary} />
      </Pressable>
    </View>
  );
}

type ButtonKind = 'primary' | 'green' | 'outline' | 'tonal' | 'text';

export function Button(props: {
  title: string;
  onPress: () => void;
  kind?: ButtonKind;
  icon?: IconName;
  large?: boolean;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
}) {
  const kind = props.kind ?? 'primary';
  const fg = kind === 'primary' || kind === 'green' ? colors.white : colors.primary;
  return (
    <Pressable
      onPress={props.onPress}
      disabled={props.disabled}
      accessibilityRole="button"
      style={({ pressed }) => [
        styles.button,
        props.large && styles.buttonLarge,
        buttonKinds[kind],
        (pressed || props.disabled) && { opacity: props.disabled ? 0.4 : 0.8 },
        props.style,
      ]}
    >
      {props.icon ? <Icon name={props.icon} size={props.large ? 26 : 18} color={fg} /> : null}
      <Txt style={[styles.buttonText, props.large && styles.buttonTextLarge, { color: fg }]}>{props.title}</Txt>
    </Pressable>
  );
}

export function SubTitle({ children }: { children: string }) {
  return <Txt style={styles.subTitle}>{children}</Txt>;
}

export function Hint({ children }: { children: string }) {
  return <Txt style={styles.hint}>{children}</Txt>;
}

/** Kişi simgesi: fotoğrafı varsa fotoğraf, yoksa adının baş harfi. */
export function Initial({
  name,
  photo,
  color = colors.primary,
  size = 36,
}: {
  name: string;
  photo?: string | null;
  color?: string;
  size?: number;
}) {
  if (photo) {
    return <Image source={{ uri: photo }} style={{ width: size, height: size, borderRadius: size / 2 }} />;
  }
  return (
    <View style={[styles.initial, { width: size, height: size, borderRadius: size / 2, backgroundColor: color }]}>
      <Txt style={{ color: colors.white, fontWeight: 'bold', fontSize: size * 0.45 }}>{initialOf(name)}</Txt>
    </View>
  );
}

export function initialOf(name: string) {
  const c = name.trim().charAt(0);
  return c ? c.toLocaleUpperCase('tr-TR') : '?';
}

export function Wrap({ children }: { children: ReactNode }) {
  return <View style={styles.wrap}>{children}</View>;
}

const buttonKinds: Record<ButtonKind, ViewStyle> = {
  primary: { backgroundColor: colors.primary },
  green: { backgroundColor: colors.green },
  outline: { borderWidth: 1, borderColor: colors.border, backgroundColor: 'transparent' },
  tonal: { backgroundColor: colors.primaryContainer },
  text: { backgroundColor: 'transparent' },
};

const styles = StyleSheet.create({
  card: { backgroundColor: colors.card, borderRadius: 16, paddingHorizontal: 16, paddingVertical: 12 },
  sectionTitle: { fontSize: 22, fontWeight: 'bold', color: colors.text, marginBottom: 4 },
  divider: { height: StyleSheet.hairlineWidth, backgroundColor: colors.border, marginVertical: 4 },
  row: { flexDirection: 'row', alignItems: 'center', paddingVertical: 12, gap: 16 },
  rowText: { flex: 1 },
  rowTitle: { fontSize: 17, color: colors.text, fontWeight: '500' },
  rowSubtitle: { fontSize: 14, color: colors.textMuted, marginTop: 2 },
  details: { paddingLeft: 44, paddingBottom: 12, gap: 8 },
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  chip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 4,
    borderWidth: 1,
    borderColor: colors.border,
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 8,
  },
  swatchItem: { alignItems: 'center', width: 64, gap: 4 },
  swatch: {
    width: 44,
    height: 44,
    borderRadius: 22,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: 'center',
    justifyContent: 'center',
  },
  swatchOn: { borderWidth: 3, borderColor: colors.primary },
  swatchLabel: { fontSize: 13, color: colors.text, textAlign: 'center' },
  chipOn: { backgroundColor: colors.greenContainer, borderColor: colors.greenContainer },
  chipText: { fontSize: 15, color: colors.text },
  stepper: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  stepBtn: {
    width: 48,
    height: 48,
    borderRadius: 24,
    borderWidth: 1,
    borderColor: colors.border,
    alignItems: 'center',
    justifyContent: 'center',
  },
  stepBar: {
    flex: 1,
    height: 40,
    borderRadius: 20,
    backgroundColor: colors.white,
    overflow: 'hidden',
    justifyContent: 'center',
    alignItems: 'center',
  },
  stepFill: { position: 'absolute', left: 0, top: 0, bottom: 0, backgroundColor: colors.primaryContainer },
  stepText: { fontSize: 17, fontWeight: 'bold', color: colors.text },
  button: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    borderRadius: 24,
    paddingHorizontal: 18,
    minHeight: 44,
    alignSelf: 'flex-start',
  },
  buttonLarge: { minHeight: 64, borderRadius: 32, alignSelf: 'stretch' },
  buttonText: { fontSize: 15, fontWeight: '600' },
  buttonTextLarge: { fontSize: 20, fontWeight: 'bold' },
  subTitle: { fontSize: 15, fontWeight: '600', color: colors.primary, marginTop: 8 },
  hint: { fontSize: 14, color: colors.textMuted },
  initial: { alignItems: 'center', justifyContent: 'center' },
});
