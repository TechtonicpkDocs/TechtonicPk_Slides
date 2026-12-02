# SlideTwin — Native (Kotlin)

100% native Kotlin rebuild of SlideTwin, the slides app by TECHTONICPK.
Replaces the single-file HTML v1.4 (`slidetwin-v1.4.html`, 69,150 B,
md5 `bd4877aa872d627168fc77567eb3f9bc`). Same features, same scope —
nothing new added, nothing from v1.4 skipped.

GitHub repo: **TechtonicPk_Slides** (TechtonicpkDocs/TechtonicPk_Slides,
branch `main`, initial commit `790e16e4` — verified 2 Dec 2026 08:03).
**Note: the repo is PUBLIC, not Private as suggested — flag to the user.**
Package: `pk.techtonic.slidetwin`
First native version: **1.0.0** (versionCode 1). Builds only via
GitHub Actions — never on a local VM.

## What is in Phase 1 (this tree)

**Project skeleton**
- Gradle 8.7 wrapper (official jar), AGP 8.5.2, Kotlin 1.9.24
- minSdk 24 (Android 7.0), targetSdk 34, ViewBinding + BuildConfig
- CI workflow `.github/workflows/build-debug.yml` (JDK 17, debug APK artifact)
- Jameel Noori Nastaleeq bundled as an APK asset
  (`app/src/main/assets/fonts/JameelNooriNastaleeq.ttf`)

**Data model** (`model/`)
- `Deck` / `Slide` — the exact v1.4 fields: title, body, layout,
  photo (file path), photo offset/scale, font scale, align, swap side
- `Layout` — all 17 v1.4 layout values (+ split as an automatic mode,
  exactly as in the HTML: split is not a selectable value)
- `SlideTheme` — all 8 v1.4 themes with their exact colours
- `DeckStore` — JSON autosave to internal storage (no cloud, no account)

**Editor** (`ui/MainActivity`)
- Slide stage (16:9), thumbnails, prev/next + counter
- Add / duplicate / delete / move slide
- 4 basic layouts working: title, bullets, text, split (photo)
- Inline editing via title/body fields (tap-to-edit on the slide itself
  comes with the Phase 2 inline-edit pass)
- Font size A+ / A- (70–150%), align (right / centre / left)
- All 8 themes, slide language Urdu (RTL) / English (LTR),
  app UI language Urdu / English
- Photo: pick from gallery (downscaled to max 900 px, as in v1.4),
  remove, swap sides; drag/zoom in Phase 2
- Sample decks: Suthra Punjab (Urdu + English, verified facts only)
- Auto-fit: long text shrinks to fit the slide (floor 0.55, as in v1.4)
- SlideTwin brand + footer (TECHTONICPK, deck title, page N / M)
  on every slide

## What is NOT in Phase 1 (later phases)

- Phase 2: remaining 14 layouts, template library (10 seed decks +
  custom deck/slide templates), present mode, photo drag/zoom
  (+/-, slider 50–250%, reset), print/PDF, WhatsApp share,
  tap-to-edit directly on the slide
- Phase 3: full regression against the v1.4 HTML checklist,
  final delivery (protected APK)

## Build

Push to `main` — GitHub Actions builds the debug APK and uploads it
as artifact `slidetwin-v1.0.0-debug`. Never build on the VM
(VM Gradle cannot download through the egress proxy; CI is the
only build proof).

## First push (Termux, by the user — never pushed by the assistant)

The repo already exists and is NOT empty (initial commit `790e16e4`
already contains a README.md) — **the first push MUST pull first**.
This full README replaces GitHub's initial one in that push.

```bash
git clone https://github.com/TechtonicpkDocs/TechtonicPk_Slides.git
cd TechtonicPk_Slides
unzip -d . /storage/emulated/0/Download/slidetwin-native-phase1.zip
git add -A
git commit -m "SlideTwin native v1.0.0 — Phase 1: skeleton, model, themes, editor"
git pull --no-rebase
git push
```

Or, from an existing clone: `git pull --no-rebase` first, then copy
the tree over, `git add -A`, commit, push.

## Notes

- No network permission, no account, no analytics. The deck lives
  only on the phone (internal storage).
- Photos are stored as files in internal storage, not base64 in JSON
  (the native equivalent of the HTML data-URL photo field).
- Urdu text uses Jameel Noori Nastaleeq; English text uses the
  system font (the HTML applied Nastaleeq to everything because
  it is a web font stack — native uses each language's own font).
