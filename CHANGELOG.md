# Changelog

## [7.3.0](https://github.com/Sketchware-Pro/Sketchware-Pro/compare/v7.2.1...v7.3.0) (2027-01-02)


### 🧩 Features

* **libs:** add Maven cache manager and resolution warnings dialog ([393b075](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/393b0759c25983a3e8ff8bbfe7a4845340152ac1))
* **main:** add application name sort option ([4bb3868](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/4bb3868925c6971470f26b09f0d170d9458c8541))


### 🛠️ Fixes

* **AppSettings:** remove divider from last item ([dfd0b22](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/dfd0b2256546cabdff2d4d2359b2b4febc530721))
* **deps:** replace Cosmic-Ide DependencyResolver with android-dependency-resolver ([6b35818](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/6b3581863f894f2576db70502882def6d0a11ca3)), closes [#2248](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2248)
* **libs:** clarify invalid packaging message for BOM/POM artifacts ([0112017](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/01120175ecb5acd53b5173d7ca577e8ac4c65d44))
* **libs:** exclude stale local_libs JARs from D8 classpath during dexing ([b95cba5](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/b95cba5fa330d1f1c30a57d30b2c877a3c24689a))
* **managers:** actually delete files in Java Manager ([cbeca88](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/cbeca88cd4ff0a5ea4bcce551c4ac81b81784134))

## [7.2.1](https://github.com/Sketchware-Pro/Sketchware-Pro/compare/v7.2.0...v7.2.1) (2026-12-31)


### 🛠️ Fixes

* **build:** disable R8 minification for release builds ([c8a3539](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/c8a35396e21708b3ddf26af4bb39d66c0eb47ba3))

## [7.2.0](https://github.com/Sketchware-Pro/Sketchware-Pro/compare/v7.1.0...v7.2.0) (2026-12-31)


### 🧩 Features

* **i18n:** complete Persian and Turkish localization ([c53c07f](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/c53c07f3d4204fc2c471f2146572458cde4fd7e2))


### 🛠️ Fixes

* **build-settings:** default dexer to D8 and remove obsolete Dx option ([b1a3964](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/b1a39647afa8385be7295ce664653a1bf4571d34))
* **r8:** keep DependencyResolver models for Jackson XML deserialization ([27c3dd0](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/27c3dd0a58ec4cbc28b5d48bf3cde96ccaa1c2ca))
* **r8:** keep kotlin, kotlinc, and IntelliJ PSI classes for embedded Kotlin compiler ([7612400](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/7612400f830341affc54c243f4d4ec7030edee2d))
* **xml:** emit resource color attributes even when raw color is default ([b0da30a](https://github.com/Sketchware-Pro/Sketchware-Pro/commit/b0da30aa317d34ff1eeea52e2b9d9e5c169fd0de))

## v7.1.0 — Release Notes

### 🚀 Highlights

- **Code Shrinking & R8 Full Mode** — Unified, expressive Code Shrinking settings with safe Full Mode library picker, expandable keep rules, and automatic ProGuard mapping packaging for AAB crash deobfuscation.
- **Wireless Debugging & Logcat** — Deploy and test apps directly on wireless test devices with built-in Logcat support.
- **In-App Language Picker & New Translations** — Switch app languages in settings, with new **Persian (fa)**, **Pashto (ps)**, and **Turkish (tr)** translations.
- **Storage Usage Screen** — Monitor storage, clean app caches, and configure automatic cleanup after builds.
- **`res/font` Support & Modern File Picker** — Browse/import `res/font` resources directly from Font Manager and view properties, plus a redesigned IDE file picker with customizable settings.
- **Background Builds & Editor Upgrades** — Floating progress window for background builds, 6 new TextMate themes for Kotlin/XML, and **Kotlin Compiler v2.3.21**.

---

### 🧩 Features

- **Code Shrinking & Build:**
  - Unified Code Shrinking settings screen with Full Mode library picker, expandable shrink rules, and safe keep-rule defaults.
  - Apply shrinking switches to both build engines and propagate shrinking config to exported Gradle projects.
  - Package ProGuard mapping metadata into AAB builds for crash deobfuscation.
  - Upgrade Kotlin Compiler to **v2.3.21**.
  - Add floating progress window for background builds ([#1972](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/1972)).
  - Add **Open App** action for non-root installations ([#2078](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2078)).
- **UI & Navigation:**
  - Expressive bottom navigation bar, project count indicator on main screen, and project pinning.
  - Redesigned **ProjectOptionsBottomSheet** showing project name, project ID, and reordered actions.
  - New **Storage Usage** screen with cache cleanup and configurable auto-delete.
  - Replaced IDE file picker with settings options; added compact manager FABs and folder import.
  - UI polish for Compile Log, Color Picker, library dialogs, and improved used custom blocks picker.
  - Add search and sort for the Event list and sort enabled local libraries first.
  - Add **SwAssist** link in the drawer menu.
- **Editor & Layout:**
  - Add ability to move views up and down within the view hierarchy ([#1989](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/1989)).
  - Add `android:visibility` attribute support in the layout editor ([#2008](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2008)).
  - Add 6 more TextMate themes for Kotlin and XML.
  - Replace forced edge-to-edge with the `applyEdgeToEdgeInsets` logic block.
  - Add **YouTube** autoplay block and video ID normalization ([#2084](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2084)).
  - Add `WaveSideBar` support in ViewPane and default MapView listener initialization.
  - Add dynamic placeholders for class name, context, custom components, and events; include custom `String` variables in variable menus.
  - Add multi-select menu for Android permissions and custom attribute shortcuts/suggestions.
  - Auto-inject `INTERNET` permission for networked views.
  - Keyboard-aware layout adjustment in the Add Event screen.
- **Resources & Localization:**
  - Add `res/font` bottom tabs to Font Manager and font properties ([#2107](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2107)).
  - Add per-image renaming and common-name option when picking multiple images in `AddResourceActivity`.
  - Save custom colors to file storage with migration support.
  - Add in-app language picker with **Persian (fa)**, **Pashto (ps)**, and **Turkish (tr)** translations, and externalize hardcoded UI strings.
- **Debugging & Libraries:**
  - Add wireless test-device deployment and Logcat viewer.
  - Enhanced library downloader with detailed progress tracking and improved UX.

---

### 🛠️ Fixes

- **Build, Compiler & Export:**
  - Replace legacy DexMerger with D8 multidex merging and remove legacy `dalvik-dx` references.
  - Fix R8/AAB export issues (Guava resolution, protobuf keep rules, XML/parser keep rules, and `r8.json` emitted only for AAB builds) ([#2195](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2195), [#2202](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2202), [#2223](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2223)).
  - Fix Kotlin classpath handling on `K2JVMCompilerArguments` ([#2204](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2204)).
  - Fix exported Gradle projects (configured `minSdkVersion`, `packaging` DSL, API 37 toolchain, local AAR packaging, Firebase BOM, exclusion switches, and duplicate style merging).
  - Generate Play-compliant RSA-2048 (`SHA256withRSA`) upload keys ([#2035](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2035)) and force `Locale.US` across keystore, zip signer, and wireless debug cert generation ([#2215](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2215)).
  - Fix `ApkSigner` error reset and alias password handling ([#2165](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2165)).
  - Fix StringFog compatibility, `StringFogIgnore` target, and `RandomKeyGenerator` duplicate headers.
  - Pass project `minSdk` to D8 during local library dexing and guard empty `ProjectSettings` ([#2112](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2112)).
  - Fix `aapt2` exclusions, stale dex cleanup, and thread-pool R8 execution.
  - Abort dependency resolution cleanly on download/validation/dexing failures and deduplicate artifacts and Maven repositories ([#2055](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2055), [#2205](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2205)).
- **Code Generation & Manifest:**
  - Fix edge-to-edge/window insets handling for cutouts, app bar, drawer, bottom nav, and IME on SDK 35+.
  - Fix lifecycle codegen collisions across multiple map and ad views.
  - Fix ViewBinding generation for included layouts, FABs, custom views, drawers, and Map/Video/Web views (disabled by default for new projects).
  - Fix `INTERNET` permission injection for drawer layouts and FCM, wildcard activity attributes, and `exported` flags.
  - Fix `BlockReturnAnalyzer`, `InjectAttributeHandler` spacing, `layout_alignRight`, color alpha preservation, and XML string quote handling ([#2165](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2165), [#2166](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2166)).
  - Enforce standard TLS certificate and hostname validation in `RequestNetworkController`.
- **Editor, Views & Logic:**
  - Keep code completion popup above the keyboard in `SrcCodeEditor` and ensure soft keyboard opens for Find & Replace ([#2064](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2064)).
  - Prevent crashes/NPEs and `IndexOutOfBoundsException` across ViewPane, ScrollViews, `ItemLinearLayout`, `ViewPropertyItems`, `LogicEditorActivity`, and component bottom sheets.
  - Isolate drawer and renamed view events, preserve undo history, and fix `initializeLogic` ([#2120](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2120)).
  - Fix TextMate theme order/recoloring and avoid regex backtracking/empty symbol spans in code editor ([#2218](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2218)).
  - Fix slider tick snapping, dynamic placeholder preview, `textSize` preview, `CircleImageView` rendering, and `BottomSheetDialogFragment` naming ([#1637](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/1637)).
  - Fix Java/Kotlin Manager file rename, package preservation, and service manifest sync ([#2208](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2208)).
  - Fix custom block picker scrolling/UX, block deletion indices, and `BlocksManager` drag/move guards ([#2210](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2210)).
  - Fix event manager cache refresh, `EventAdapter` crashes, and `%` format crashes in custom events.
- **Resources, Fonts, SVG & Media:**
  - Convert imported SVGs to VectorDrawable XML with preview support, named colors, RGBA-to-ARGB conversion, stroke/fill preservation, and decimal dp parsing ([#2169](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2169)).
  - Fix `res/font` import validation, error reporting, preview fallback, `fontFamily` attribute deduplication, and font name validator ANR ([#2107](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2107)).
  - Fix icon cropping, missing icon restoration, Glide cache invalidation, rotation/flip cache keys, and sound player cleanup/error handling.
  - Fix resource editor filtering/index sync for Colors, Styles, Arrays, and Strings, and prevent night colors from overwriting `values/colors.xml`.
  - Fix widget JSON persistence off the UI thread with safe deletion/reindexing ([#2168](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2168)).
  - Atomically save migrated custom colors using `AtomicFile`.
  - Prevent duplicate final names during collection import and show file icons for non-vector drawable XML.
- **Stability, Performance & Backup:**
  - Move heavy work (block collections, bitmap decoding, icon export, asset/java/native imports, resource imports, project saves, project icons, syntax highlighting, and backup inspection) off the UI thread to prevent ANRs ([#2082](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2082)).
  - Prevent activity, view, and fragment binding leaks across background tasks and `onDestroyView`.
  - Harden backup/restore I/O, preserve local libraries, handle missing file sizes, and sort project IDs numerically ([#2036](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2036)).
  - Guard storage cache sweeps against running builds, protect `aapt2`, and keep newer files.
  - Fix `LoadingDialog` startup null context ([#1975](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/1975)), `versionCode` validation (1–2,100,000,000, [#2079](https://github.com/Sketchware-Pro/Sketchware-Pro/issues/2079)), and duplicate project list animations.
- **UI & Polish:**
  - Fix bottom tab switching, design drawer insets, status bar preview icons, top app bar flattening, button styling, library status badge truncation, text cutoff on small screens, and keyboard re-appearing after dialog close.
  - Fix file picker close icon tinting, settings nested screen/reset guards, and default background building to off.

---

### ⚡ Performance Improvements

- Precompute block importability off the main thread in the block picker dialog.
- Improve view recycling and parent checks in property views.

---

**Full Changelog**: https://github.com/Sketchware-Pro/Sketchware-Pro/compare/0162502ec9b64732389d3a26fd4630ab46e70dc2...v7.1.0
