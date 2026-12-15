#!/usr/bin/env python3
"""
Uygulamanın kullandığı Material Icons simgelerinden küçük bir yazı tipi üretir.

Tam MaterialIcons.ttf ~2.200 simge içerir (~350 KB); uygulama bunların birkaç düzinesini kullanır.
Bu betik src/ altındaki dizgelerden simge adlarını toplar, yalnızca onları içeren
assets/fonts/KolayIcons.ttf dosyasını ve src/components/iconGlyphs.json eşlemesini yazar.

Yeni bir simge eklediğinizde `npm run typecheck` "IconName" hatası verir: bu betiği çalıştırın.

    python3 scripts/subset-icons.py      # gerekirse: pip install fonttools
"""
import json
import pathlib
import re
import sys

from fontTools import subset

ROOT = pathlib.Path(__file__).resolve().parent.parent
VENDOR = ROOT / 'node_modules/@expo/vector-icons/build/vendor/react-native-vector-icons'
FULL_FONT = VENDOR / 'Fonts/MaterialIcons.ttf'
FULL_MAP = VENDOR / 'glyphmaps/MaterialIcons.json'
OUT_FONT = ROOT / 'assets/fonts/KolayIcons.ttf'
OUT_MAP = ROOT / 'src/components/iconGlyphs.json'


def main() -> None:
    glyphs = json.loads(FULL_MAP.read_text())

    # Simge adları kodda hep dizge olarak geçer (IconName türü bunu zorunlu kılar). Fazladan
    # yakalanan, simge adına benzeyen dizgeler yalnızca birkaç bayt ekler; zararı yoktur.
    words = set()
    for path in (ROOT / 'src').rglob('*.ts*'):
        words |= set(re.findall(r"""['"]([a-z0-9-]+)['"]""", path.read_text(encoding='utf-8')))
    names = sorted(n for n in words if n in glyphs)
    if not names:
        sys.exit('Hiç simge adı bulunamadı.')

    used = {n: glyphs[n] for n in names}
    OUT_MAP.write_text(json.dumps(used, indent=2) + '\n')

    OUT_FONT.parent.mkdir(parents=True, exist_ok=True)
    subset.main([
        str(FULL_FONT),
        '--unicodes=' + ','.join(f'U+{cp:04X}' for cp in sorted(set(used.values()))),
        f'--output-file={OUT_FONT}',
    ])

    print(f'{len(names)} simge: {FULL_FONT.stat().st_size // 1024} KB -> {OUT_FONT.stat().st_size // 1024} KB')


if __name__ == '__main__':
    main()
