# Grok's voice

`grok.py` records every line he says, from the texts in `src/main/lang/en_us/parked/ending/` (`ending.json` and `grok.json`), and writes the sounds, their names in
`src/main/sounds/sounds.json` and how long each one takes (`data/killclaude/voice/grok.json`). Run it again after changing a text: `python3 art/voice/grok.py`. Only lines whose text or style changed are made again.

- **Needs** `pip install "sherpa-onnx<2" numpy`, `ffmpeg`, and the model Kokoro (Apache 2.0) from sherpa-onnx's releases (`tts-models/kokoro-en-v0_19.tar.bz2`), unpacked at `KOKORO`. No account, no key, nothing leaves the machine.
- **The voice** is slow, calm and polite, like an old ship computer. The style of one, not a copy of any actor. It is a mix of settings at the top of the script, so another one is a few lines away.
