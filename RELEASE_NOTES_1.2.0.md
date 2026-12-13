# Studios v1.2.0

## What's New
- **Authentic Open-Source Auvalys Poster Maker** (ported verbatim from [zouvaa040/Auvalys](https://github.com/zouvaa040/Auvalys)):
  - Full `PosterActivity` editor with Photo & Video backgrounds, MODNet AI person cutout (`modnet.aumn`), RealESRGAN super-resolution (`realesr.aumn`) powered by full ONNX Runtime `1.31.1`, 3D glass song cards, custom stickers & text, color grading/effects, motion preview, MP4 video export (Media3 Transformer), and quick share sheet.
- **Authentic Open-Source Auvalys Chords System** (ported verbatim from [zouvaa040/Auvalys](https://github.com/zouvaa040/Auvalys)):
  - Full `com.auvalys.engine.chord` DSP & `ChordAnalyzer` + `ChordRecognizer` + `BeatTracker` + `EasyChords` + `GuitarShapes` + pure-Java Opus decoder (`Concentus 1.0.2`).
  - Quick-look + full-track chord analysis from local files and Studios' `AudioCache`, with persistent per-song cache and user chord edits.
  - Full Auvalys **Chord Sheet & Guitar Diagrams** (`ChordControls` + `ChordDiagram`) accessible directly from Mod Studio → Player & Lyrics, with Easy Chords / Key C / Original switcher, Transpose, Capo, and Simplify toggle.
  - Keep your choice of **Top Carousel**, **Over Lyrics**, or **Both**.
- **All v1.1.0 features preserved**: Liquid Glass magnifying navbar (`1.045x` breathing scale + Appearance defaults), background-synced Xiaomi Hyper Island lyrics (including No-Lyrics `4s Title → 3s Artist → Bold ♫`), authentic Mochy-Music Rewrap, year-round Spotify-branded Replay animations, and GitHub Releases 5s Liquid Glass Update Pill.

## Build Info
- Version: `1.2.0` (`versionCode = 120`)
- ABI: `arm64-v8a`
- Alignment: 16KB page-aligned (`zipalign -P 16 4`)
- Signing: APK Signature Scheme v2 + v3 (persistent key, in-place upgrade over `1.1.0`)
