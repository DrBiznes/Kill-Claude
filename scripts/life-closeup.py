# life-closeup.py <repository> <idea> <out.jpg> [first last]: twelve pictures of the last life-shots.sh run, each cut to its middle. From one share of the run (0) to another (1).
import sys, re, os
from PIL import Image
root, idea, out = sys.argv[1], sys.argv[2], sys.argv[3]
lo, hi = (float(sys.argv[4]), float(sys.argv[5])) if len(sys.argv) > 5 else (0, 1)
log = open(root + '/run/life/log.txt', errors='replace').read()
a = int(re.search(r'PASS begins: %s \(after picture (\d+)\)' % idea, log).group(1)) + 1
b = int(re.search(r'%s until picture (\d+)' % idea, log).group(1))
files = [f for f in (f'{root}/run/screenshots/kc_selftest_{i:03d}.png' for i in range(a, b)) if os.path.exists(f)]
files = files[int(len(files) * lo):int(len(files) * hi)]
step = max(1, len(files) / 12)
sheet = Image.new('RGB', (3 * 640, 4 * 360))
for i in range(min(12, len(files))):
    im = Image.open(files[int(i * step)]).convert('RGB')
    w, h = im.size
    sheet.paste(im.crop((w // 5, h // 5, w - w // 5, h - h // 8)).resize((640, 360)), (i % 3 * 640, i // 3 * 360))
sheet.save(out, quality=90)
print(len(files))
