import { useEffect, useState } from 'react';
import { Image, PixelRatio, View } from 'react-native';

import KolaySystem from '../../modules/kolay-system';

const cache = new Map<string, Promise<string | null>>();

function loadIcon(pkg: string, px: number) {
  const key = `${pkg}@${px}`;
  let p = cache.get(key);
  if (!p) {
    p = KolaySystem.getAppIcon(pkg, px).catch(() => null);
    cache.set(key, p);
  }
  return p;
}

/** Bir uygulamanın simgesi; arka planda yüklenir ve önbelleğe alınır. */
export function AppIcon({ pkg, size }: { pkg: string; size: number }) {
  const px = PixelRatio.getPixelSizeForLayoutSize(size);
  const [uri, setUri] = useState<string | null>(null);

  useEffect(() => {
    let alive = true;
    loadIcon(pkg, px).then((u) => alive && setUri(u));
    return () => {
      alive = false;
    };
  }, [pkg, px]);

  if (!uri) return <View style={{ width: size, height: size }} />;
  return <Image source={{ uri }} style={{ width: size, height: size }} />;
}
