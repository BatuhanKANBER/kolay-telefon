import { requireNativeModule } from 'expo';

/** Bir uygulama / geri yükleme işleminin sonucu. */
export type Report = {
  /** "Ayar adı: neden" biçiminde, başarısız olan işlemler. */
  failures: string[];
  /** Basit ana ekran az önce etkinleştirildi; varsayılan yapılması istenmeli. */
  homeEnabled: boolean;
  /** Basit ana ekran kapatıldı; önceki ana ekranın paket adı (boş olabilir). */
  restoredHome: string | null;
};

export type Status = {
  active: boolean;
  /** Seçili ayarlardan biri "Sistem ayarlarını değiştirme" izni istiyor mu? */
  needsWriteSettings: boolean;
  /** Henüz eski haline döndürülemeyen ayarların adları. */
  pendingRestore: string[];
  writeSettings: boolean;
  callPhone: boolean;
  dndAccess: boolean;
  isDefaultHome: boolean;
  defaultHomePackage: string | null;
  /** Hatırlatıcılar için: bildirim izni verildi mi / bildirimler açık mı? */
  notifications: boolean;
  /** Android 14+: kilit ekranında tam ekran alarm penceresi açılabilir mi? */
  fullScreenAlarms: boolean;
  /** Android 12+: alarmlar tam zamanında çalabilir mi? */
  exactAlarms: boolean;
  /** "Üst menüyü kilitle" için erişilebilirlik hizmeti açıldı mı? */
  statusBarLock: boolean;
};

export type PickedContact = { name: string; number: string; photo: string | null };
export type AppEntry = { pkg: string; label: string };
export type Battery = { percent: number; charging: boolean };

type KolaySystemModule = {
  getProfile(): string;
  /** Ana ekranın arka planı hava durumuna göre (ekranın üst rengi); null: seçilen renk. */
  setHomeBackground(color: string | null): void;
  /** Küçük kalıcı önbellek (ör. son hava durumu). */
  getCache(key: string): string | null;
  setCache(key: string, value: string): void;
  updateProfile(json: string): Report;
  activate(): Report;
  deactivate(): Report;
  getStatus(): Status;

  openWriteSettings(): void;
  openDndSettings(): void;
  openHomeSettings(): void;
  requestDefaultHome(): void;
  openSettings(): void;
  openNotificationSettings(): void;
  openFullScreenAlarmSettings(): void;
  openExactAlarmSettings(): void;
  /** Erişilebilirlik ayarları (üst menü kilidi hizmeti). */
  openStatusBarLockSettings(): void;
  /** Uygulama bilgisi sayfası (Android 13+: "Kısıtlanmış ayarlara izin ver"). */
  openAppInfo(): void;
  /** Hatırlatıcıyı hemen çaldırır ("Dene"). */
  testReminder(label: string): void;

  call(number: string): void;
  openTile(tile: string): void;
  openApp(pkg: string): void;
  getBattery(): Battery | null;

  getAppLabel(pkg: string): string | null;
  listApps(): Promise<AppEntry[]>;
  getAppIcon(pkg: string, sizePx: number): Promise<string | null>;
  pickContact(): Promise<PickedContact | null>;
  /** Galeriden fotoğraf seçtirir; uygulamaya kopyalanmış "file://" adresini döndürür. İptalde null. */
  pickPhoto(): Promise<string | null>;
};

export default requireNativeModule<KolaySystemModule>('KolaySystem');
