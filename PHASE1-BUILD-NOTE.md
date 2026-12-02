# SlideTwin Native — Phase 1 Build Note

Date: 2 Dec 2026. Scope: v1.4 HTML exactly (`slidetwin-v1.4.html`,
69,150 B, md5 `bd4877aa872d627168fc77567eb3f9bc`). Phase 1 = project
skeleton + core data model + 8 themes + main editor with the 4 basic
layouts. Version 1.0.0 / versionCode 1. Package `pk.techtonic.slidetwin`.

## Repo facts (verified by the parent agent, 2 Dec 2026 08:03)

- GitHub repo: **TechtonicpkDocs/TechtonicPk_Slides** — already created
  by the user, branch `main`, initial commit `790e16e4`.
- Description already set:
  "SlideTwin by TECHTONICPK — professional presentation slides app
  for Android. Create, edit and present Urdu & English slides offline:
  8 themes, 18 layouts, 10 ready templates. Laptop-standard slides
  from your mobile."
- A README.md already exists in the initial commit — the full README
  in this tree replaces it in the first source push.
- **Repo is PUBLIC (private: false), not Private as suggested —
  flag to the user.**
- **First Termux push must pull first (repo not empty)** — see
  README.md "First push" for the exact commands.

## Files in this tree

```
TechtonicPk_Slides/
  README.md
  .gitignore
  build.gradle                (AGP 8.5.2, Kotlin 1.9.24)
  settings.gradle             (rootProject.name "SlideTwin")
  gradle.properties           (heap 2048/1536 MB)
  gradlew / gradlew.bat
  gradle/wrapper/gradle-wrapper.jar + gradle-wrapper.properties (Gradle 8.7)
  .github/workflows/build-debug.yml
  app/build.gradle            (namespace pk.techtonic.slidetwin,
                               compileSdk 34, minSdk 24, targetSdk 34,
                               versionCode 1, versionName "1.0.0",
                               viewBinding + buildConfig)
  app/proguard-rules.pro
  app/src/main/AndroidManifest.xml
  app/src/main/assets/fonts/JameelNooriNastaleeq.ttf
  app/src/main/java/pk/techtonic/slidetwin/
    model/Models.kt           (Deck/Slide/Layout/Theme enums, JSON)
    model/Themes.kt           (8 themes, exact HTML hex colours)
    data/SampleDecks.kt       (Suthra Punjab ur + en, exact HTML text)
    data/DeckStore.kt         (JSON deck.json + photo files)
    ui/SlideRenderer.kt       (slide render + auto-fit overflow check)
    ui/ThumbsAdapter.kt       (horizontal thumbnails)
    ui/MainActivity.kt        (editor)
  app/src/main/res/
    values/strings.xml        (English, 1:1 with values-ur)
    values-ur/strings.xml     (Urdu, 1:1 with values)
    values/colors.xml
    values/themes.xml         (Theme.SlideTwin, Material3 Light, NoActionBar)
    layout/activity_main.xml
    layout/item_thumb.xml
    drawable/card_bg.xml, input_bg.xml, input_translucent.xml,
      ic_launcher_foreground.xml, ic_launcher_background.xml
    mipmap-anydpi-v26/ic_launcher.xml, ic_launcher_round.xml
  PHASE1-BUILD-NOTE.md        (this file)
```

## What works in Phase 1

- Editor: 16:9 stage, thumbnails (real slide renders), prev/next +
  counter, add / duplicate / delete (with confirm) / move slide.
- Layouts: title, bullets, text, split (photo) — the 4 basic ones.
  The other 13 layout values exist in the model and render as a
  generic title + paragraph until Phase 2 (data preserved).
- Text: title/body fields update the stage live; font A± (70–150%);
  align right / centre / left; per-slide font scale stored.
- Themes: all 8, with the exact v1.4 hex colours.
- Languages: slide Urdu (RTL) / English (LTR); UI Urdu / English
  (recreate on change, saved in SharedPreferences).
- Photo: pick from gallery (downscaled to max 900 px, JPEG q80),
  remove, swap sides; stored as files under `filesDir/photos/`.
- Sample decks: Suthra Punjab Urdu + English, exact v1.4 text
  (verified facts only).
- Autosave: JSON `deck.json` in internal storage, 400 ms debounce,
  plus save on pause. Brand + footer (TECHTONICPK, deck title,
  page N / M) on every slide. Auto-fit: shrink 0.05 per pass to a
  0.55 floor, max 12 passes — as in v1.4.

## Deliberate Phase 1 adaptations (v1.4 HTML → native)

1. Photos stored as files, not base64 in JSON (native equivalent of
   the HTML data-URL photo field; JSON stays small).
2. English slide text uses the system font; Urdu uses Jameel Noori
   Nastaleeq. The HTML applied Nastaleeq to everything because it
   is a web font stack.
3. UI chrome (buttons, chips, labels) uses the system font;
   Nastaleeq is applied only to slide text and the title/body
   fields (when the UI language is Urdu).
4. Tap-to-edit directly on the slide is Phase 2 — Phase 1 edits via
   the title/body fields below the stage (same data, same result).
5. The editor theme is Material3 Light (no dark-mode variant yet) —
   the HTML has no dark mode either.
6. No network permission, no account, no analytics. The deck lives
   only on the phone.

## Known limits (Phase 1)

- The 0.55 auto-fit floor still caps very long content (same as
  v1.3/v1.4 HTML); very long text degrades gracefully.
- Photo drag/zoom does NOT yet apply (Phase 2) — the stored
  imgX/imgY/imgScale fields are written and read, but the editor
  has no gesture yet; the renderer already applies the stored
  transform.
- Present mode, print/PDF, WhatsApp share, template library and
  the remaining 14 layouts are Phase 2.
- No local build was run (VM Gradle is broken — wrapper cannot
  download through the egress proxy). CI is the only build proof.

## Pre-push check (2 Dec 2026)

Run before the first push; results recorded in the parent report:
- PEM blocks: none in the tree.
- Secrets / API keys / passwords / tokens: none.
- Unescaped apostrophes in res values: none (both locales).
- Missing @string references: none — every R.string.* in Kotlin
  and every @string/* in layouts resolves in both locales.
- XML well-formedness: all res XML files parse.
- Kotlin brace balance: balanced in all 7 .kt files.
- Font asset: JameelNooriNastaleeq.ttf, 10,784,980 B,
  md5 4b37da11a19bd60a9432a7603aada419 (matches the source file).
- gradle-wrapper.jar present (43,453 B), CI workflow copied from
  the working Mobile Shop Pro workflow (+ chmod +x gradlew step).

## Next steps (Phase 2, on the user's word after Phase 1 lands)

1. Push this tree (Termux, pull first — see README.md).
2. CI green → debug APK → install + phone check of the 4 layouts.
3. Phase 2: remaining 14 layouts, template library (10 seed decks +
   custom deck/slide templates), present mode, photo drag/zoom
   (+/-, slider 50–250%, reset), print/PDF, WhatsApp share,
   tap-to-edit directly on the slide.
4. Phase 3: full regression against the v1.4 HTML checklist,
   final delivery (protected APK).
