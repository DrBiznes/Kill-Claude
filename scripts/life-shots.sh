#!/usr/bin/env bash
# Pictures of what the pets do at the ranch, on a machine with no display (docs/dev/PLAYGROUND.md, "life").
#   scripts/life-shots.sh seesaw,ball [ticks]     each of these for so long (200), one sheet of pictures each
# Writes run/life/<idea>.jpg. Needs Pillow for the sheets; the single pictures are in run/screenshots.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p run/life run/screenshots
rm -f run/screenshots/kc_selftest_*.png
KC_SCREEN="${KC_SCREEN:-960x540}" KC_LIFE="$1" KC_LIFE_TICKS="${2:-200}" KC_SELFTEST_ONLY=life KC_PLAYGROUND_SELFTEST=1 scripts/cloud-client.sh > run/life/log.txt 2>&1 || true
grep -E "\[selftest\]|\[ranch\]|error:|ERROR.*killclaude" run/life/log.txt | cut -d']' -f4- | cut -c1-400 || true
python3 - <<'P'
import glob, re
from PIL import Image
log = open('run/life/log.txt', errors='replace').read()
begins = dict(re.findall(r'PASS begins: (\S+) \(after picture (\d+)\)', log))
for idea, end in re.findall(r'\[selftest\] (\S+) until picture (\d+)', log):
    if idea not in begins: continue
    files = [f'run/screenshots/kc_selftest_{i:03d}.png' for i in range(int(begins[idea]) + 1, int(end))]
    files = [f for f in files if glob.glob(f)]
    step = max(1, len(files) / 12)
    files = [files[int(i * step)] for i in range(min(12, len(files)))]
    if not files: continue
    sheet = Image.new('RGB', (3 * 640, (len(files) + 2) // 3 * 360))
    for i, f in enumerate(files): sheet.paste(Image.open(f).convert('RGB').resize((640, 360)), (i % 3 * 640, i // 3 * 360))
    sheet.save(f'run/life/{idea}.jpg', quality=88)
    print(f'run/life/{idea}.jpg')
P
