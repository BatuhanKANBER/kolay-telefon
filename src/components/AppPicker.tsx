import { useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, FlatList, Modal, Pressable, StyleSheet, TextInput, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import KolaySystem, { type AppEntry } from '../../modules/kolay-system';
import { colors } from '../theme';
import { AppIcon } from './AppIcon';
import { Txt } from './Txt';
import { Icon } from './ui';

/** Ana ekranda gösterilecek uygulamaları seçmek için tam ekran liste. */
export function AppPicker(props: { selected: string[]; onToggle: (pkg: string) => void; onDismiss: () => void }) {
  const [apps, setApps] = useState<AppEntry[] | null>(null);
  const [query, setQuery] = useState('');

  useEffect(() => {
    KolaySystem.listApps()
      .then((list) => setApps([...list].sort((a, b) => a.label.localeCompare(b.label, 'tr'))))
      .catch(() => setApps([]));
  }, []);

  const filtered = useMemo(() => {
    const q = query.trim().toLocaleLowerCase('tr-TR');
    return !apps || !q ? apps : apps.filter((a) => a.label.toLocaleLowerCase('tr-TR').includes(q));
  }, [apps, query]);

  return (
    <Modal visible animationType="slide" statusBarTranslucent navigationBarTranslucent onRequestClose={props.onDismiss}>
      <SafeAreaView style={styles.screen}>
        <View style={styles.header}>
          <Txt style={styles.title}>Uygulama seç</Txt>
          <Pressable onPress={props.onDismiss} style={styles.done} accessibilityRole="button">
            <Txt style={styles.doneText}>Tamam</Txt>
          </Pressable>
        </View>
        <View style={styles.search}>
          <Icon name="search" color={colors.textMuted} />
          <TextInput
            value={query}
            onChangeText={setQuery}
            placeholder="Ara…"
            maxFontSizeMultiplier={1.2}
            style={styles.searchInput}
          />
        </View>
        {filtered === null ? (
          <ActivityIndicator size="large" color={colors.primary} style={{ marginTop: 48 }} />
        ) : (
          <FlatList
            data={filtered}
            keyExtractor={(a) => a.pkg}
            keyboardShouldPersistTaps="handled"
            renderItem={({ item }) => {
              const on = props.selected.includes(item.pkg);
              return (
                <Pressable
                  style={styles.row}
                  onPress={() => props.onToggle(item.pkg)}
                  accessibilityRole="checkbox"
                  accessibilityState={{ checked: on }}
                >
                  <AppIcon pkg={item.pkg} size={40} />
                  <Txt style={styles.label}>{item.label}</Txt>
                  <Icon name={on ? 'check-box' : 'check-box-outline-blank'} size={28} color={on ? colors.primary : colors.textMuted} />
                </Pressable>
              );
            }}
          />
        )}
      </SafeAreaView>
    </Modal>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background, paddingHorizontal: 16 },
  header: { flexDirection: 'row', alignItems: 'center', paddingVertical: 12 },
  title: { flex: 1, fontSize: 22, fontWeight: 'bold', color: colors.text },
  done: { paddingHorizontal: 12, paddingVertical: 8 },
  doneText: { fontSize: 16, color: colors.primary, fontWeight: '600' },
  search: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    borderWidth: 1,
    borderColor: colors.textMuted,
    borderRadius: 6,
    paddingHorizontal: 12,
    marginBottom: 8,
  },
  searchInput: { flex: 1, fontSize: 17, paddingVertical: 12, color: colors.text },
  row: { flexDirection: 'row', alignItems: 'center', gap: 16, paddingVertical: 8 },
  label: { flex: 1, fontSize: 17, color: colors.text },
});
