import { useSyncExternalStore } from 'react';

import KolaySystem, { type Report, type Status } from '../modules/kolay-system';
import { parseProfile, type Profile } from './profile';

/**
 * Uygulama durumu: profil + Kolay mod / izin durumu.
 *
 * Ayarlar ekranı ve basit ana ekran aynı JS çalışma ortamını paylaşır; biri profili
 * değiştirince diğeri de hemen güncellenir. Asıl kayıt Kotlin tarafındadır (SharedPreferences).
 */
type State = { profile: Profile; status: Status };

let state: State = read();
const listeners = new Set<() => void>();

function read(): State {
  return { profile: parseProfile(KolaySystem.getProfile()), status: KolaySystem.getStatus() };
}

function emit() {
  listeners.forEach((l) => l());
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useKolay(): State {
  return useSyncExternalStore(subscribe, () => state);
}

/** Sistemden tekrar oku (ör. izin ekranından dönünce). */
export function refresh() {
  state = read();
  emit();
}

/** Profili değiştir. Kolay mod açıksa değişiklik telefona anında uygulanır. */
export function updateProfile(transform: (p: Profile) => Profile): Report {
  const next = transform(state.profile);
  const report = KolaySystem.updateProfile(JSON.stringify(next));
  state = { profile: next, status: KolaySystem.getStatus() };
  emit();
  return report;
}

export function activate(): Report {
  const report = KolaySystem.activate();
  refresh();
  return report;
}

export function deactivate(): Report {
  const report = KolaySystem.deactivate();
  refresh();
  return report;
}
