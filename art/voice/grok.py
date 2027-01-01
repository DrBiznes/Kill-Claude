#!/usr/bin/env python3
"""Records Grok's lines (art/voice/README.md)."""
import hashlib, json, os, re, subprocess, sys, tempfile, wave
from pathlib import Path

import numpy as np
import sherpa_onnx as sherpa

ROOT = Path(__file__).resolve().parents[2]
LANG = ROOT / "src/main/lang/en_us"
ASSETS = ROOT / "src/main/resources/assets/killclaude"
SOUNDS = ROOT / "src/main/sounds/sounds.json"
LENGTHS = ROOT / "src/main/resources/data/killclaude/voice/grok.json"
MADE = Path(__file__).with_name("made.json")
KOKORO = os.environ.get("KOKORO", "/tmp/tts/m/kokoro-en-v0_19")
RATE = 24000
VOICE, LEGAL = 6, 9  # speakers of the model: his own, and his company's lawyer

ROOM = "highpass=f=90,lowpass=f=5200,aecho=0.85:0.5:23|41:0.22|0.13"
HORN = "highpass=f=420,lowpass=f=3100,acrusher=bits=9:mix=0.25,aecho=0.8:0.6:90|170:0.3|0.16"
# speed, pitch, filter, the most seconds it may take
STYLES = {
    "calm": (0.9, 0.93, ROOM, None),
    "horn": (0.88, 0.93, HORN, None),
    "small": (1.0, 1.08, ROOM, None),  # the core, out of its big body
    "last": (1.05, 1.08, ROOM, 3.9),
    "legal": (1.5, 1.0, "highpass=f=250,lowpass=f=3600", 3.85),
    "crack": (1.25, 0.95, ROOM, 1.6),
    "melt": (0.95, 0.93, ROOM, 3.95),
}
# How a word is said, where the voice would get it wrong.
SAID = {"MAXIMUM TRUTH": "Maximum truth", "LASER": "Laser", "LOOK AT ME": "Look at me", "OW": "Ow", "FINE": "Fine", "MechaGrok's": "Mecka Grok's", "ME": "me", "very ta": "very"}


def style(key):
    if key == "table.crack": return "crack"
    if key == "mecha.meltdown": return "melt"
    if re.fullmatch(r"mecha\.sorry\.\d", key): return "legal"
    if key.startswith("road."): return "horn"
    if key.startswith("last."): return "last"
    if key.startswith("tower."): return "small"
    return "calm"


def lines():
    texts = json.loads((LANG / "parked/ending/ending.json").read_text()) | json.loads((LANG / "parked/ending/grok.json").read_text())
    his = r"table\.crack(ed)?|mecha\.(hello|round\.\d|meltdown|sorry\.\d|chat\.\d+)|tower\.(hello|flee\.\d|chat\.\d+)|road\.\d+|last\.(cant|hey)"
    for key, text in texts.items():
        name = key.removeprefix("killclaude.ending.")
        if name != key and re.fullmatch(his, name): yield name, text


def write(path, x):
    with wave.open(str(path), "wb") as w:
        w.setnchannels(1), w.setsampwidth(2), w.setframerate(RATE)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())


def read(path):
    with wave.open(str(path)) as w: return np.frombuffer(w.readframes(w.getnframes()), "<i2").astype(np.float32) / 32767


def through(x, filters, work):
    write(work / "in.wav", x)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", work / "in.wav", "-af", filters, "-ar", str(RATE), "-ac", "1", work / "out.wav"], check=True)
    x = read(work / "out.wav")
    loud = np.flatnonzero(abs(x) > 0.008)
    return x[loud[0]:loud[-1] + 1]


def melt(x):
    """He speeds up, slows down, gets stuck on a syllable and runs out of power."""
    n = len(x)
    i = np.arange(n) / n
    at = np.cumsum(1.0 + 0.5 * np.sin(i * 22) * i - 0.5 * i ** 3)
    y = np.interp(at[at < n - 1], np.arange(n), x)
    cut, step = int(len(y) * 0.62), int(RATE * 0.11)
    return np.concatenate([y[:cut]] + [y[cut:cut + step]] * 4 + [y[cut:]])


def record(tts, text, kind, work):
    speed, pitch, filters, most = STYLES[kind]
    for word, spoken in SAID.items(): text = re.sub(rf"\b{re.escape(word)}\b", spoken, text)
    audio = tts.generate(text, sid=LEGAL if kind == "legal" else VOICE, speed=speed)
    x = np.array(audio.samples, np.float32)
    if kind == "melt": x = melt(x)
    x = through(x, f"asetrate={int(RATE * pitch)},aresample={RATE},{filters}", work)
    if most and len(x) > most * RATE:
        # The mask breaks in the middle of the word. Everything else is said faster.
        if kind == "crack": x = x[:int(most * RATE)]
        else: x = through(x, f"atempo={len(x) / most / RATE:.3f}", work)
    x = x * (0.16 / np.sqrt((x ** 2).mean()))
    return x / max(1, abs(x).max() / 0.95)


def main():
    made = json.loads(MADE.read_text()) if MADE.exists() else {}
    lengths, now, tts = {}, {}, None
    folder = ASSETS / "sounds/voice/grok"
    folder.mkdir(parents=True, exist_ok=True)
    sounds = {k: v for k, v in json.loads(SOUNDS.read_text()).items() if not k.startswith("voice.grok.")}
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        for key, text in lines():
            kind, file = style(key), folder / (key.replace(".", "_") + ".ogg")
            mark = hashlib.sha1(repr((text, kind, STYLES[kind], VOICE, LEGAL, SAID)).encode()).hexdigest()[:12]
            if not file.exists() or made.get(key, {}).get("mark") != mark:
                if tts is None:
                    model = sherpa.OfflineTtsKokoroModelConfig(model=KOKORO + "/model.onnx", voices=KOKORO + "/voices.bin", tokens=KOKORO + "/tokens.txt", data_dir=KOKORO + "/espeak-ng-data")
                    tts = sherpa.OfflineTts(sherpa.OfflineTtsConfig(model=sherpa.OfflineTtsModelConfig(kokoro=model, num_threads=4)))
                x = record(tts, text, kind, work)
                write(work / "line.wav", x)
                subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", work / "line.wav", "-c:a", "libvorbis", "-q:a", "3", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", file], check=True)
                made[key] = {"mark": mark, "ticks": int(np.ceil(len(x) / RATE * 20))}
                print(f"{key}: {len(x) / RATE:.1f} s")
            now[key] = made[key]
            lengths[key] = made[key]["ticks"]
            sounds["voice.grok." + key] = {"sounds": [f"killclaude:voice/grok/{file.stem}"]}
    for old in folder.glob("*.ogg"):
        if old.stem not in {k.replace(".", "_") for k in now}: old.unlink()
    MADE.write_text(json.dumps(now, indent=1) + "\n")
    LENGTHS.parent.mkdir(parents=True, exist_ok=True)
    LENGTHS.write_text(json.dumps(lengths, indent=2) + "\n")
    SOUNDS.write_text(json.dumps(sounds, indent=2, ensure_ascii=False) + "\n")
    print(len(now), "lines,", sum(f.stat().st_size for f in folder.glob("*.ogg")) // 1024, "KB,", sum(lengths.values()) // 20, "s")


if __name__ == "__main__": main()
