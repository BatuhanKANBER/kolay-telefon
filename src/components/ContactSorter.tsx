import { useRef, useState } from 'react';
import { Animated, Modal, PanResponder, Pressable, ScrollView, StyleSheet, Vibration, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import type { QuickContact } from '../profile';
import { colors } from '../theme';
import { Txt } from './Txt';
import { Button, Hint, Initial } from './ui';

const GAP = 8;
const MIN_CELL = 72;
const MAX_ROW = 88;

/** Diziden bir öğeyi başka bir sıraya taşır. */
function move(items: number[], from: number, to: number) {
  const next = [...items];
  next.splice(to, 0, ...next.splice(from, 1));
  return next;
}

/**
 * Kişileri basılı tutup sürükleyerek sıralama. Kişiler ana ekrandaki dizilişle (liste / ızgara)
 * gösterilir. onSave, kişilerin eski sıra numaralarını yeni sırayla verir.
 */
export function ContactSorter(props: {
  contacts: QuickContact[];
  columns: number;
  onSave: (order: number[]) => void;
  onDismiss: () => void;
}) {
  const insets = useSafeAreaInsets();
  const [order, setOrder] = useState(() => props.contacts.map((_, i) => i));
  const [area, setArea] = useState<{ width: number; height: number } | null>(null);
  const [dragging, setDragging] = useState<number | null>(null);

  return (
    <Modal visible animationType="slide" statusBarTranslucent navigationBarTranslucent onRequestClose={props.onDismiss}>
      <View style={[styles.screen, { paddingTop: insets.top + 12, paddingBottom: insets.bottom + 12 }]}>
        <Txt style={styles.title}>Kişileri sırala</Txt>
        <Hint>Kişiyi basılı tutun, istediğiniz yere sürükleyip bırakın.</Hint>
        <View style={{ flex: 1 }} onLayout={(e) => setArea(e.nativeEvent.layout)}>
          {area ? (
            <ScrollView scrollEnabled={dragging == null}>
              <Board
                contacts={props.contacts}
                columns={props.columns}
                width={area.width}
                height={area.height}
                order={order}
                setOrder={setOrder}
                dragging={dragging}
                setDragging={setDragging}
              />
            </ScrollView>
          ) : null}
        </View>
        <View style={styles.actions}>
          <Button kind="text" title="Vazgeç" onPress={props.onDismiss} />
          <Button title="Kaydet" onPress={() => props.onSave(order)} />
        </View>
      </View>
    </Modal>
  );
}

type BoardProps = {
  contacts: QuickContact[];
  columns: number;
  width: number;
  height: number;
  order: number[];
  setOrder: (order: number[]) => void;
  dragging: number | null;
  setDragging: (id: number | null) => void;
};

function Board(props: BoardProps) {
  const { contacts, columns, width, order, dragging } = props;
  const rows = Math.ceil(contacts.length / columns);
  const cellW = width / columns;
  // Olabildiğince kaydırmadan sığsın; dokunulamayacak kadar da küçülmesin.
  const cellH = Math.min(columns === 1 ? MAX_ROW : cellW, Math.max(MIN_CELL, props.height / rows));
  const slot = (index: number) => ({ x: (index % columns) * cellW, y: Math.floor(index / columns) * cellH });

  const [positions] = useState(() => contacts.map((_, i) => new Animated.ValueXY(slot(i))));
  const settle = (id: number, index: number) =>
    Animated.timing(positions[id], { toValue: slot(index), duration: 160, useNativeDriver: false }).start();

  /** Sürüklenen kişi; origin: tutulduğu andaki yeri, moving: parmak sürüklemeye başladı mı. */
  const drag = useRef<{ id: number; origin: { x: number; y: number }; moving: boolean } | null>(null);

  const reorder = (id: number, to: number) => {
    const from = order.indexOf(id);
    if (to === from || to < 0 || to >= order.length) return;
    const next = move(order, from, to);
    next.forEach((other, index) => {
      if (other !== drag.current?.id && order[index] !== other) settle(other, index);
    });
    props.setOrder(next);
  };

  const begin = (id: number) => {
    drag.current = { id, origin: slot(order.indexOf(id)), moving: false };
    Vibration.vibrate(20);
    props.setDragging(id);
  };

  const onMove = (dx: number, dy: number) => {
    const d = drag.current;
    if (!d) return;
    const x = Math.min(Math.max(d.origin.x + dx, 0), (columns - 1) * cellW);
    const y = Math.min(Math.max(d.origin.y + dy, 0), (rows - 1) * cellH);
    positions[d.id].setValue({ x, y });
    reorder(d.id, Math.min(Math.round(y / cellH) * columns + Math.round(x / cellW), order.length - 1));
  };

  const end = () => {
    const d = drag.current;
    if (!d) return;
    drag.current = null;
    settle(d.id, order.indexOf(d.id));
    props.setDragging(null);
  };

  // PanResponder bir kez kurulur; her çizimdeki güncel işlevlere bu ref üzerinden ulaşır.
  const latest = useRef({ onMove, end });
  latest.current = { onMove, end };
  const [pan] = useState(() =>
    PanResponder.create({
      // Yalnızca basılı tutulduktan sonra; öncesinde liste normal kaydırılır.
      onMoveShouldSetPanResponderCapture: () => drag.current != null,
      onPanResponderGrant: () => {
        if (drag.current) drag.current.moving = true;
      },
      onPanResponderMove: (_, g) => latest.current.onMove(g.dx, g.dy),
      onPanResponderRelease: () => latest.current.end(),
      onPanResponderTerminate: () => latest.current.end(),
      onPanResponderTerminationRequest: () => false,
    }),
  );

  return (
    <View style={{ height: rows * cellH }} {...pan.panHandlers}>
      {contacts.map((c, id) => {
        const index = order.indexOf(id);
        const held = dragging === id;
        return (
          <Animated.View
            key={id}
            style={[
              styles.cell,
              { width: cellW, height: cellH, transform: positions[id].getTranslateTransform() },
              held && styles.cellHeld,
            ]}
          >
            <Pressable
              delayLongPress={200}
              onLongPress={() => begin(id)}
              // Sürüklemeden bırakıldıysa (sürükleme başladıysa bırakmayı PanResponder yönetir).
              onPressOut={() => {
                if (!drag.current?.moving) end();
              }}
              style={[styles.card, columns === 1 ? styles.cardRow : styles.cardTile, held && styles.cardHeld]}
              accessibilityLabel={`${index + 1}. sırada ${c.name}`}
              accessibilityActions={[
                { name: 'earlier', label: 'Öne al' },
                { name: 'later', label: 'Arkaya al' },
              ]}
              onAccessibilityAction={(e) => {
                const to = index + (e.nativeEvent.actionName === 'earlier' ? -1 : 1);
                if (to < 0 || to >= order.length) return;
                settle(id, to);
                reorder(id, to);
              }}
            >
              <Initial name={c.name} photo={c.photo} size={columns === 1 ? 48 : Math.max(32, Math.min(cellW, cellH) * 0.5)} />
              <Txt numberOfLines={1} style={[styles.name, columns === 1 ? { flex: 1 } : styles.nameTile]}>
                {c.name}
              </Txt>
            </Pressable>
          </Animated.View>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background, paddingHorizontal: 16, gap: 12 },
  title: { fontSize: 24, fontWeight: 'bold', color: colors.text },
  actions: { flexDirection: 'row', justifyContent: 'flex-end', gap: 8 },
  cell: { position: 'absolute', left: 0, top: 0, padding: GAP / 2 },
  cellHeld: { zIndex: 1, elevation: 8 },
  card: { flex: 1, borderRadius: 16, backgroundColor: colors.card, alignItems: 'center', borderWidth: 2, borderColor: 'transparent' },
  cardRow: { flexDirection: 'row', gap: 12, paddingHorizontal: 12 },
  cardTile: { justifyContent: 'center', gap: 4, padding: 4 },
  cardHeld: { borderColor: colors.primary, backgroundColor: colors.primaryContainer },
  name: { fontSize: 18, fontWeight: '600', color: colors.text },
  nameTile: { fontSize: 14, textAlign: 'center' },
});
