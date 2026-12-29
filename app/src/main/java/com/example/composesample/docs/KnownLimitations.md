# Known Limitations / Deferrals

A human-readable collection of **intentional deferrals, version constraints, and items planned for splitting** that were previously scattered across code TODO comments and the work memory. Each item also records "why it was not fixed right now."

---

## Deferred version upgrades

### DI-01 — Koin upgrade (done, 2026-09-15)
- Koin 3.2.2 → 4.2.2. Both concerns recorded here were real but smaller than feared: ① the `owner` parameter became `viewModelStoreOwner` — on `koinViewModel`, not `getViewModel` (7 call sites, a rename), plus `org.koin.androidx.compose.get` → `org.koin.compose.koinInject` (1) and the deprecated `org.koin.androidx.viewmodel.dsl.viewModel` import → `org.koin.core.module.dsl.viewModel` (1); ② `koin-androidx-compose` no longer brings `navigation-compose`, so it is now declared directly at the version it used to resolve to (2.4.2) — moving it forward is a separate decision.
- Koin 4.2.2 also lifts the `androidx.lifecycle` stack to 2.10.0, which the catalog now declares (appcompat 1.7.1, which it also requires, was already declared after Coil 3.5.0).
- Later raised by DEP-CURRENCY-02, so the versions above are history: appcompat 1.8.0 (`6f476c2e`, 2026-09-22), the lifecycle stack 2.11.0 (`d1404947`) and navigation-compose 2.10.2 (`52aa2b32`, both 2026-09-29).

### Kotlin 2.5.0 — done (deferred 2026-12-03, upgraded 2026-12-11, DEP-CURRENCY-42)
- Kotlin 2.5.0 (released 2026-12-02) first broke two compiler plugins of this build:
  - The HotSwan compiler plugin 2.1.0 (and 2.3.0, tried locally without committing) calls `IrPluginContext.getMessageCollector()`, which 2.5.0 removed, so `:coordinator:compileDebugKotlin` failed with `NoSuchMethodError`. Resolved by HotSwan 2.4.1 (2026-12-10, DEP-CURRENCY-49).
  - The Koin Compiler Plugin 1.2.3 and 1.2.4, whose verified Kotlin list ended at 2.4.20, fell back to the 2.4.20 adapter and reported `KOIN-D002 Missing definition: com.example.core.navigation.Navigation` three times in `ViewModelModule.kt` for a definition that another module provides, so `:app:compileReleaseKotlin` failed too. Resolved by 1.3.0-Beta1 (next item).
- Upgraded on 2026-12-11 (approved by the user) together with the Koin Compiler Plugin 1.3.0-Beta1. Checked before committing: resolution changes only Kotlin's own coordinates (stdlib, compiler and build tools, the compose / serialization / parcelize / power-assert plugins and runtimes, kotlin-test) and the Koin plugin coordinate; KSP output byte-identical; the same 4,123 app release classes (one synthetic lambda class renamed, from the now lazily initialised `ComposableSingletons`) with identical total `Composer` call counts; the HotSwan summary line unchanged (7,993 / 15,332 methods); the same Koin diagnostics as 1.2.4 for six mutations.
- New warnings on 2.5.0, cleaned up in the same commit: the unused-return-value checker, now on by default, flagged 31 intentional discards (26 in app, 2 unit tests, 3 instrumented tests — `runCatching { … }` around cleanup calls, calls made only to see whether they throw), now written `val _ = …` (bytecode unchanged); and only the debug compile (the one HotSwan instruments) warned that `tailrec` found no tail calls in `findActivity` and its copy in `OrbitLoaderCards` — `findActivity` is now a loop and `OrbitLoaderCards` uses it.
- The companion blocks example (#126) keeps its own module (ARCH-06): 2.5.0 accepts the blocks-only `-Xcompanion-blocks`, whose output is not pre-release (metadata `xi` 48), but companion **extensions** still need the combined flag, which still marks every class pre-release (`xi` 50). A consumer compiled without a flag now gets both the pre-release error and "the feature 'companion blocks' is experimental", so even block-only code would need `-Xcompanion-blocks` on app.

### Koin Compiler Plugin 1.3.0-Beta1 — a pre-release on purpose (2026-12-11, DEP-CURRENCY-42)
- **Current**: `io.insert-koin.compiler.plugin` 1.3.0-Beta1 (released 2026-12-08), the first release whose verified Kotlin list includes 2.5.0 (2.3.20 · 2.4.0 · 2.4.10 · 2.4.20 · 2.4.21 · 2.5.0, with a new `Kotlin250Adapter`). The Koin runtime stays on 4.2.2.
- **Why a Beta**: no stable release supports Kotlin 2.5 yet, and the user chose it over keeping Kotlin on 2.4.21. The plugin only runs at compile time.
- **Unchanged caveat**: a module list chosen at runtime still turns off D001 / D002 for the whole compilation unit without a word in a default build (`KOIN-W003` only with `userLogs = true`), as on 1.2.4 — see `DIRules.md`. The new `KOIN-S002` (`create()` without a function reference) does not apply: this app does not call `create()`.
- **Next**: move to 1.3.0 once it is released; the currency scan should report the stable release.

### androidx.web 1.0.0-alpha01 — kept below alpha02 on purpose (2026-12-10, #170)
- **Current**: `androidx.web:web:1.0.0-alpha01` for the WebContent example (dependency approved by the user on 2026-12-10). `app/lint.xml` ignores `GradleDependency` for `androidx.web` only.
- **Why not alpha02 (2026-12-02)**: WebContent is implemented by the device's WebView APK, and `WebFeature.isFeatureSupported` checks the feature names the WebView advertises. alpha02 asks for `WEB_CONTENT_V2` / `WEB_SURFACE_V2` (release note: "require newer WebView version with bug fixes"), while the stable WebView 158.0.8127.92 lists only `WEB_CONTENT` / `WEB_SURFACE` (read from the APK's bytecode). On the test phone and the API 36 emulator alpha02 would therefore report "unsupported" and the example could not run. `web-compose` (`WebSurface`) exists only from alpha02, so the example attaches `WebContentView` through `AndroidView`.
- **Revisit**: when a stable WebView advertises the V2 names; then move to the newest alpha (and consider `WebSurface`).
- **Measured limit**: a session detached while hidden keeps the last activity it was attached to until the next `attach()` or `close()` (2 activities alive after GC across `recreate()`, with or without `detach()`).

### Material3 1.6.0-alpha03 / Compose 1.14.0-alpha03 (2026-12-24, #200 → DEP-CURRENCY-61)
- **Current**: `material3` and `material3-window-size-class` 1.6.0-alpha03 (alpha02 approved by the user on 2026-12-24 "if there is no problem" for #200, alpha03 approved the same day with "개선 리스트 전체 적용"), which lifts Compose animation / foundation / runtime / ui to 1.14.0-alpha03 app-wide while the BOM stays 2026.12.00, and needs compileSdk 37.2 (`compileSdkMinor = 2`, same aar-metadata for alpha02 and alpha03). Used for the ButtonGroup menu-state `Saver` and the fixed-width overflow crash fix (#200). Besides the Compose family the only resolved change from alpha02 is `androidx.savedstate` 1.6.0-alpha07 → 1.6.0-rc01.
- **Why alpha03 took a second step**: Compose 1.14.0-alpha03 removes the Foundation Style API (`styleable`, `Style`, the predefined properties; deprecated since 1.14.0-alpha01 in favour of `styleResolver`) and `LookaheadAnimationVisualDebugging` (now `LocalLookaheadAnimationVisualDebugConfig provides LookaheadAnimationVisualDebugConfig(…)`). `FoundationStyleApiExampleUI` was rewritten on `stylePropertyOf` + `rememberStyleResolver` / `Modifier.styleResolver` (the state blocks now follow the layer rule — card 3 shows where that differs from the old declaration order), and `SharedElementDebugToolingExampleUI` moved to the CompositionLocal; the overlay / multiple-match / unmatched colours are fixed internal values there, so its colour presets now change `activeElementColor` only.
- **Deprecations from alpha02, all migrated (DEPRECATION-114-01)**: the 26 Foundation Style API warnings went away with the rewrite above; the value-based `TextField` / `OutlinedTextField` calls (29 in 18 files) moved to the `TextFieldState` overloads and `derivedMediaQuery` (MediaQuery card 4) to `computedMediaQuery`. Two screens keep their `String` holders on purpose: the SideEffect example (its subject is how a `String` is remembered) wraps the state overload in a value-controlled helper, and the example list search box mirrors its `TextFieldState` into the ViewModel's `StateFlow` with `snapshotFlow`.
- **Revisit**: the next 1.6.0 alpha / beta, or the stable 1.6.0 / Compose 1.14.0 BOM when it ships.

### runtime-tracing — debug builds only, startup initializer removed (2026-12-10, #190)
- **Current**: `androidx.compose.runtime:runtime-tracing` (BOM 1.13.1, resolved to 1.14.0-alpha02 since #200 and 1.14.0-alpha03 since DEP-CURRENCY-61 — same manifest and class names, so the initializer removal below still applies) is a `debugImplementation` (dependency approved by the user on 2026-12-10). Its `RecompositionTracingReceiver` is exported without a permission, so any app on the device could switch recomposition tracing on; release builds do not contain it, and the recomposition-cause card in the Perfetto example says so instead of running.
- **Startup initializer removed (debug manifest)**: `ComposeTracingInitializer.dependencies()` pulls in `ConnectedProfilerTracingInitializer` by `Class.forName`, which brings back the empty trace file per process start that #124 removed (3 launches -> 3 files; with the removal -> 0). The card runs the same initializer through `AppInitializer` when the user prepares it, or when the card opens with tracing already switched on. **Trade-off**: the documented adb-only flow (`START_RECOMPOSE_TRACING`) records nothing in this app until the card has been opened in that process.
- **Measured limit**: in debug, a state write made from a function HotSwan interprets has no app frame in the recorded stack (83 frames, 17 of them interpreter frames); the card's excluded writer shows `file:line`. Reading cost with both switches on is tens of times higher (2.86-4.46 ms vs 0.03-0.10 ms for 51 reads), so turn both off before measuring performance.

### biometric 1.4.0 (upgraded 2026-09-29 to alpha07, 2026-11-06 to beta01, 2026-11-23 to rc01, 2026-12-03 to the stable 1.4.0)
- **Current**: `androidx.biometric:biometric(-compose):1.4.0`, stable since 2026-12-02 and byte-identical to rc01 (classes, the rest of the AAR, and the POM apart from the version; DEP-CURRENCY-43). Before it the line had no stable release with Compose support; rc01 fixed a finished or disposed `rememberAuthenticationLauncher` re-subscribing on `ON_START` and the R8 stripping of API < 28 `FingerprintManager` callbacks under compileSdk 37 - this app's release build does not minify)
- **Limits**: below Android 16 QPR2 only the first of several fallbacks is shown; the rest are dropped silently. The test device has no enrolled fingerprint; the `CustomFallbackSelected` path was exercised on a Pixel 4 API 30 emulator with an enrolled fingerprint (2026-11-06), not on hardware. The API 28-and-below fingerprint dialog (rewritten in beta01) could not be run locally.

### Compose runtime 1.12.x — `SnapshotStateSet` loses elements when parcelled (fixed in 1.13.0-alpha03)
- **Current**: Compose runtime 1.12.1 (BOM 2026.09.00). Its Android `SnapshotStateSet.writeToParcel` writes the size and then only the first element (`if` where 1.13.0-alpha03 has `while`), so `rememberSaveable { mutableStateSetOf() }` - which `canBeSaved` accepts because the set is `Parcelable` - breaks once the set holds two or more elements and the Bundle is really parcelled (restoring after process death). Measured in the Remember Patterns example (#123): release restored `[빨강, null]` and logged "consumed X bytes, but Y expected" for the entries after it; debug threw `BadParcelableException` and showed an empty screen.
- **Workaround in use**: the example stores the set with `rememberSerializable(serializer = SnapshotStateSetSerializer(...))`; no other screen saves a `SnapshotStateSet`.
- **Revisit**: when the BOM moves to a stable Compose 1.13.
- **Resolved upstream (2026-11-20)**: the BOM moved to 2026.11.01 (Compose 1.13.0, DEP-CURRENCY-35; 2026.12.00 / Compose 1.13.1 since 2026-12-03, whose runtime classes are byte-identical to 1.13.0); the 1.13 `SnapshotStateSet.android.kt` writes every element (`while`). The example keeps `rememberSerializable` (correct on any version) and its warning text now describes the bug as a 1.12.x issue.

### ffmpeg commented out
- **Current**: the encoding/decoding example under `system/media/ffmpeg` is fully commented out
- **Why**: version-compatibility issues with the ffmpeg-kit library. Non-working code is kept as comments rather than deleted (project policy: keep version-incompatible examples as comments instead of removing them).

---

## Lint status (audited 2026-09-16, current baseline 2026-11-13)

The 2026-09-16 audit ran `./gradlew :app:lintDebug` for the first time: **183 issues, 26 of them errors**. After the pass
below it is **151 issues, 0 errors**. Since 2026-09-22 `:app:lintDebug` is part of the build gate (0 errors required):
the `lint-vital` check inside `assembleRelease` only looks at fatal issues, and an Error-level finding
(`StateFlowValueCalledInComposition`) had passed it into a commit. The current baseline is at the end of this section.

Since 2026-12-04 `:app:lintRelease` is part of the gate as well. `lintDebug` analyses the debug variant, whose merged minSdk is 26
(HotSwan runtime), so a call that needs API 25 or 26 is invisible to it: a file-level `android.graphics.Color.pack(int)` (API 26)
in the Embedded Photo Picker cards had been in the tree since #154 and would have failed class initialisation on API 24/25
release builds (AUDIT-01). The first `lintRelease` run reported 3 `NewApi` errors (that call, plus a helper in the
RuntimeColorFilter cards that called the API 26 `WindowCapture` object without the annotation its API 36 callers carry);
both are fixed and the release report is now 0 errors. Its warnings are a subset of the debug list (13 `ObsoleteSdkInt`
instead of 23, since release really is minSdk 24). On 2026-12-07 both counts dropped by 5 (debug 18, release 8) when the
five `SDK_INT >= N` blocks around the removed Quick Settings refresh buttons went away (AUDIT-08).
HotSwan's "SKIPPED" notices for app stood at 115 after the 2026-12-07 audit work (113 + `readResultOrNull` + `PassingIntentDataActivity.onCreate`) and 119 on 2026-12-10; HotSwan 2.4.1 no longer prints them (its summary line is the baseline now — ComposeHotReloadGuide).

**Fixed (behaviour or correctness):**

| Issue | Where | Why it mattered |
|-------|-------|-----------------|
| `MissingPermission` | `ScreenshotDetectionExampleUI` | `DETECT_SCREEN_CAPTURE` was missing from the manifest, so `registerScreenCaptureCallback` would throw `SecurityException` on API 34+ |
| `UnspecifiedRegisterReceiverFlag` | `IpcExportedComponentExampleUI` | the pre-API-33 branch registered a receiver with no export flag; replaced with `ContextCompat.registerReceiver(..., RECEIVER_NOT_EXPORTED)` |
| `UnusedContentLambdaTargetStateParameter` | `BottomNavigationActivity` | `AnimatedContent` read the outer state instead of the lambda's `targetState`, so both sides of the crossfade drew the same text |
| `UnusedMaterial3ScaffoldPaddingParameter` | `MainActivity` | the Scaffold's `contentPadding` was dropped; now applied, with `contentWindowInsets = WindowInsets(0)` since the parent already consumed the insets |
| `NewApi` / `InlinedApi` (9) | insets example | `@RequiresApi(Q)` on the `DisplayCutout` helpers; API 28 constants read only inside the version guard |
| `NewApi` (2) | `StrictModeExampleUI` | the API 28 calls were gated by a Boolean flag lint cannot follow; call sites now carry the version check |
| `MissingTranslation` (4) | `values-en/strings.xml` | the four Glance widget descriptions existed only in Korean |

**Suppressed with a stated reason (intentional, each at its call site):**

| Issue | Count | Reason |
|-------|-------|--------|
| `MissingPermission` | 4 sites | location/notification examples check the permission at runtime and return early; lint cannot follow the flow |
| `MissingPermission` | 2 sites | `BiometricAuthExampleUI` card 7 (#203) builds the more-options body and the logo without `SET_BIOMETRIC_DIALOG_ADVANCED` on purpose: the permission is signature|privileged, and the `SecurityException` that `launch()` throws without it is what the card measures (caught by `launchGuarded`) |
| `RestrictedApi` | 3 sites | `PictureInPictureParamsCompat.toPictureInPictureParams()` is `@RestrictTo`, and demonstrating that conversion is the point of the example |
| `ViewModelConstructorInComposable` | 2 sites | `PreviewExampleUI` demonstrates preview-only ViewModel construction |
| `DisallowLookaheadAnimationVisualDebug` | 1 site | see the section below — the debug tool is the subject of that screen |

**Remaining 151 warnings after the 2026-09-16 audit (kept as the audit record):**

| Category | Count | Verdict |
|----------|-------|---------|
| `ObsoleteSdkInt` | 23 | **Do not "fix"** — lint analyses the debug variant, whose minSdk the HotSwan runtime raises to 26; release is still 24 and needs those guards (ComposeHotReloadGuide) |
| `GradleDependency` / `NewerVersionAvailable` / `AndroidGradlePluginVersion` | 32 | Deferred — dependency currency needs approval (AGP 9.4.0, compose-bom 2026.09.00, lifecycle 2.11.0, coil 3.6.2, mockk 1.14.11, …) |
| `UnusedResources` | 17 | Open 🟢 — dead colours/drawables/strings, safe to delete in a dedicated pass |
| `Recycle` | 2 | False positive — both call sites already use `?.use { }` |
| `UseKtx`, `UnusedAttribute`, `MonochromeLauncherIcon`, `IconLocation`, `RedundantLabel`, `ConstantLocale`, `SimpleDateFormat`, others | ~77 | Open 🟢 — cosmetic, no behavioural impact |

> **Update 2026-09-29:** the "Deferred — dependency currency" row was cleared by DEP-CURRENCY-02 (AGP 9.4.1 · compose-bom 2026.09.00 · lifecycle 2.11.0 · core 1.19.1 · navigation-compose 2.10.2 · OkHttp 5.5.0 · Ktor 3.6.0 · Coil 3.6.3 · tracing 2.0.3 · okhttp-eventsource 5.0.0 · biometric alpha07). Baseline then: **0 errors / 33 warnings**.
> The two "Open 🟢" rows were cleared the next day by RES-UNUSED-01 (`365002dc`, 17 unused resources) and LINT-COSMETIC-01
> (`89f30399`, 80 cosmetic issues), and LINT-AUTOBOXING-01 (`a990a367`) followed on 2026-09-18.

**Current baseline (2026-12-23, after DEP-CURRENCY-58 · 59 — same as 2026-12-11): 0 errors / 21 warnings + 1 hint (release: 9 warnings + 1 hint).** Version notices come from lint's network lookups, so
they appear and disappear without code changes; compare the issue list, not only the count.

| Issue | Count | Verdict |
|-------|-------|---------|
| `ObsoleteSdkInt` | 20 | **Do not "fix"** — same reason as above (debug minSdk 26 from HotSwan, release minSdk 24); release reports 8 |
| `NewerVersionAvailable` | 0 | The HotSwan compiler notice (2.2.0 → 2.3.0 → 2.4.1) went away with DEP-CURRENCY-49 on 2026-12-10 and the 2.4.2 one with DEP-CURRENCY-59 on 2026-12-23, and the three Coil 3.7.0 notices with DEP-CURRENCY-50 the same day. kotlinx-serialization 1.13.0 (2 notices, DEP-CURRENCY-27) and `AndroidGradlePluginVersion` for Gradle 9.9.1 (1 notice, DEP-CURRENCY-28) went away on 2026-11-18. The four Kotlin 2.5.0 plugin notices (2026-12-03) went away with the upgrade on 2026-12-11 (DEP-CURRENCY-42 — the `app/lint.xml` ignore was removed); molecule 2.3.0 went away with DEP-CURRENCY-44; `AndroidGradlePluginVersion` for Gradle 9.9.4 (1 notice, release lint only, seen in the #199 gate on 2026-12-14) went away with DEP-CURRENCY-53 the same day |
| `GradleDependency` | 0 | The core-ktx 1.20.0 notice went away with DEP-CURRENCY-58 on 2026-12-23. biometric / biometric-compose 1.4.0-rc01 (2 notices) went away with DEP-CURRENCY-31 on 2026-11-23, and `AndroidGradlePluginVersion` for AGP 9.5.2 (2 notices, seen in the 2026-11-23 gate) with DEP-CURRENCY-36. The A2UI (4) and Embedded Photo Picker (3) notices of 2026-12-03 went away the same day with DEP-CURRENCY-45 · 46. The compose-bom / material / material3 notices (4) went away with DEP-CURRENCY-35 (BOM 2026.11.01, compileSdk 37.1); lifecycle 2.11.1 (4) and navigation3 1.2.2 (2) appeared on 2026-11-20 and went away the same day (DEP-CURRENCY-32 · 33) |
| `OldTargetApi` | 1 | targetSdk 35 is the value `CLAUDE.md` fixes for this project |
| `ReportShortcutUsage` (hint) | 1 | The shortcut example adds dynamic shortcuts but does not report their use; ranking hints are not part of that example |

The last stray warnings — four `DefaultLocale` number formats (display only) and one `EmptySuperCall` — were fixed on
2026-11-13 (LINT-DEFAULTLOCALE-01 · LINT-EMPTYSUPER-01).

## Intentional lint suppressions

### LINT-LOOKAHEAD-DEBUG-01 — `DisallowLookaheadAnimationVisualDebug` (2026-09-16)

`lintVitalRelease` treats `LookaheadAnimationVisualDebugging` as a fatal error ("debugging tools … not intended for use
in release builds"), which made `assembleRelease` fail with three errors in
`SharedElementDebugToolingExampleUI`. That screen exists to demonstrate the tool itself, so the calls cannot be removed;
the check is suppressed on that one composable with a comment stating why. Found by the 2026-09-16 pre-work run —
`assembleDebug` never surfaced it because lint-vital only runs on release.
Since Compose 1.14.0-alpha03 (DEP-CURRENCY-61) the tool is `LocalLookaheadAnimationVisualDebugConfig provides …`, and the
same issue id now reports that provider (animation 1.14.0-alpha03 `lint.jar`: "LocalLookaheadAnimationVisualDebugConfig is
disallowed in production code"), so the suppression stays on the rewritten composable.

### LINT-KOTLIN25-NOTICE-01 — `NewerVersionAvailable` for Kotlin 2.5.0 only (2026-12-03, removed 2026-12-11)

`app/lint.xml` ignored the four "newer version … than 2.4.21 is available: 2.5.0" notices for the Kotlin Gradle plugins
while the upgrade was deferred. The entry was removed with the upgrade to Kotlin 2.5.0 (DEP-CURRENCY-42).

## Open bugs

None.

## Fixed bugs (kept for reference)

### RELEASE-API34-CAST-01 — Screenshot Detection crashed on close in release builds below API 34 (found 2026-11-06, fixed 2026-11-12)

- Symptom: closing `ScreenshotDetectionExampleUI` throws `NoClassDefFoundError: Failed resolution of: Landroid/app/Activity$ScreenCaptureCallback;`
  (Pixel 4 API 30 emulator, release signed with the debug key; AGP 9.4.1 and 9.5.1 alike). Debug builds do not crash.
- Cause: `ModernCallbackSection` keeps `var callback by remember { mutableStateOf<Activity.ScreenCaptureCallback?>(null) }`, and its
  `onDispose` reads `callback` before checking `supported`. The delegated getter (`ModernCallbackSection$lambda$6` in the dex) ends with
  `check-cast Landroid/app/Activity$ScreenCaptureCallback;`, which ART cannot resolve below API 34 even for a null value.
  In debug the HotSwan interpreter runs that lambda, so the class is never resolved — debug-only render audits could not see it.
- Fix: the state is now `mutableStateOf<Any?>`, and the cast to `Activity.ScreenCaptureCallback` happens only inside the
  `@RequiresApi(UPSIDE_DOWN_CAKE)` unregister helper. Verified on the Pixel 4 API 30 emulator with release builds (debug-key signed):
  the build before the fix still crashed on close, the fixed build did not. A scan of every generic type argument in the sources
  against `api-versions.xml` (platform classes newer than the release minSdk 24) found no other place; the ProfilingManager
  example (#172) follows the same rule from the start (API 35 types stay inside a `@RequiresApi(35)` object).

### MESH-API34-UAF-01 — Mesh Gradient killed RenderThread on Android 14 while animating under a ripple (found and worked around 2026-12-14, #199)

- Symptom: on the Galaxy A72 (SM-A725F, Android 14 / API 34, debug build), tapping the already-selected 3×3 chip of the
  animation card every 0.25 s while the mesh animates kills the process: `SIGSEGV` (null pointer, fault addr 0x0) on
  `RenderThread` at `libhwui.so Mesh::updateSkMesh(GrDirectContext*) const+244`, called from
  `SkiaDisplayList::prepareListAndChildren` ← `RenderNode::prepareTreeImpl` ← `CanvasContext::prepareAndDraw` ←
  `RenderThread::frameCallback`. Three runs out of three died after 53.0 s, 35.5 s and 57.9 s. The same taps with the animation
  stopped (120.6 s), the animation alone (121.5 s), scrolling alone (94.1 s) and switching grid sizes every 2 s (91.7 s) did not
  crash. The release build before the fix survived 180.7 s of the same taps: same code path, not reproduced under that load.
  There is no Java exception, so nothing in the app can catch it.
- Cause: a use-after-free in Android 14's hwui. A recorded `DrawMesh` keeps a `const Mesh&` and `SkiaDisplayList::mMeshes`
  keeps raw pointers, so a display list does not keep its meshes alive. The native mesh is freed by `NativeAllocationRegistry`
  once the Java `android.graphics.Mesh` has been collected. Compose 1.13.1's `MeshGradientRendererV34Impl` (unchanged in 1.14.0-alpha02 and alpha03) creates one `Mesh`
  per patch and replaces the whole array whenever the subdivision count, size or patch count changes (5–11 times per second
  for the animated 3×3 grid), dropping the old meshes. If a GC frees them before the next sync, a RenderThread-only frame
  (`CanvasContext::prepareAndDraw` runs with `TreeInfo::MODE_RT_ONLY`; RenderThread animations such as the platform
  `RippleDrawable` behind Compose's ripple drive it) prepares the previous display list again and reads the freed mesh.
  Disassembly of the device's `libhwui.so` shows the faulting load: `mBuilder` (offset 0x60) is null. Android 15 records a
  `Mesh::Snapshot` that shares its buffers through `shared_ptr`, so it is not affected. API 33 and below are not affected either,
  because Compose does not use `Mesh` there (`drawVertices`).
- Fix (workaround in the example): on API 34 only, the screen painters go through `rememberScreenMeshPainter`
  (`MeshGradientApi34Guard.kt`). Two `MeshGradientPainter`s built from the same block are drawn alternately on hardware
  canvases, so a painter only drops meshes that the display list of the previous frame no longer holds. Software-canvas draws
  always use the first painter and do not advance the alternation (card 2 draws the same painter on screen and into a bitmap in
  one frame). A painter that leaves composition is kept for two `Choreographer` frames. Verified on the same device: the fixed
  debug build survived 180.4 s and 180.3 s of the same taps and 121.2 s of grid switching, and the fixed release build 180.3 s.
  Cost: two painters (two shader compilations, about 1.3 ms each on this device), twice the vertex and mesh memory, and both
  painters rebuilding their meshes when the subdivision count changes (release 3×3 frame 317–371 µs → 378–473 µs, still
  57–60 frames per second).
  Compose 1.14.0-alpha02 and alpha03 leave `MeshGradientRendererV34Impl` unchanged, so the workaround is still needed there.
- Sibling check: the Canvas.drawMesh ribbon example (#179) drops a drawn `Mesh` only when trap 4 rebuilds it, when "되돌리기"
  recreates the ribbon, or when the size changes - one mesh per tap instead of a mesh per patch several times a second. On the
  same device (debug), 196 rebuild taps every 0.25 s plus 9 resets in 180.5 s did not crash, so its code is unchanged; its guide
  section says how to keep a replaced mesh alive on Android 14.

## Planned for splitting (separate PR)

### ARCH-02 — Split core-dependencies per module
- **Current**: `config.gradle`/`core-dependencies.gradle` are applied commonly. domain was split out by ARCH-04, but `core`/`coordinator` still apply them commonly.
- **Why**: minimizing per-module dependencies is desirable but has a wide impact, so it is deferred to a separate PR.

### UTIL-01 — ExampleRouter split (done) / ConstValue split (decided: won't-do)
- **ExampleRouter — Done** (commit da927855): the 146-branch `when` monolith was extracted into a registry map (`exampleUiRegistry` in `ExampleUiRegistry.kt`). `ExampleRouter.kt` shrank from 974 to ~106 lines and now only handles move-type dispatch + a registry lookup. Adding an example is now a one-line map entry. Behavior is fully preserved (SDK gating for SSE/ReverseLazyColumn, the back-callback param for SafFile (named `onBackButtonClick` at the time; unified to `onBackEvent` by CONV-09 on 2026-09-04), the Dummy fallback; key set verified 146 = 146).
- **ConstValue — decided: won't-do (no longer a pending task)**: `ConstValue.kt` (150+ constants) stays a single file. Splitting it would break **355 `ConstValue.Xxx` qualified references across 15 files plus ~140 member imports** for a purely cosmetic gain (file length). A Kotlin `object` cannot span multiple files, so any split forces top-level constants and mass reference churn. Benefit < risk → kept as-is permanently; a centralized constants file is the accepted project pattern. This is a closed decision, not deferred work — no need to re-evaluate in future scans.
- Related: the `[UTIL-01 — 결정 완료]` note in `ConstValue.kt` (the prior `TODO` marker was removed since this is no longer pending work).

---

## Naming / convention conflict (awaiting user decision)

### CONV-05 — Room Entity naming (`UserData`)
- **Current**: `data.db.UserData` is a Room `@Entity`.
- **Conflict**: the common Android convention is `*Entity`/`*DTO`, but the file-naming-convention table in `CLAUDE.md` lists `UserData.kt` as the canonical Data-class example, conflicting with the project convention. Not changed automatically; the decision is deferred.

---

## Data models parsed by Gson

### `PostData` is parsed directly (DOC-DATARULES-GSON-01, 2026-10-12)
- **Current**: `domain/model/PostData(userId: Int, id: Int, title: String, body: String)` is the type Retrofit's `GsonConverterFactory` (and the Ktor call in the same API example) parses into. No parameter has a default, so there is no no-argument constructor and Gson creates it without one.
- **Risk**: a missing `title`/`body` key would leave `null` in a non-null `String`, and the NPE would appear only where the text is first used. jsonplaceholder's fixed schema always sends all four keys, so nothing shows today.
- **Rule for new code**: nullable response model + mapper, as in `DataRules.md` / `CLAUDE.md`. `PostData` is left as is because it is also the domain model shared by the existing examples; changing it means adding a response model and a mapper in the data layer.

---

## Material 2 remnants (M3 migration complete — intentional remnants only)

### M3-BULK — migration complete, 4 intentional remnants kept
- **Current**: the bulk migrations (1st/2nd/3rd passes) are **complete**. Only **4 files** intentionally remain on Material2, kept for side-by-side comparison with their M3 replacements (**do not re-migrate**):
  - `ui/layout/bottomsheet/BottomSheetExampleUI.kt`
  - `ui/layout/bottomsheet/BottomSheetContent.kt`
  - `ui/layout/bottomsheet/ModalBottomSheetExampleUI.kt`
  - `interaction/swipe/SwipeToDismissExampleUI.kt`
- **History**: the 3rd pass (completed 2026-06-12) migrated the remaining files per domain — `Drawer` (→`ModalNavigationDrawer`), `TopAppBar`, `Scaffold`, `Snackbar`, `BottomNavigation` (→`NavigationBar`), `ScrollableTabRow`, `PullToRefreshBox`, etc. The common header `MainUIComponent.kt` was migrated earlier by M3-05.
- **Scan note**: `grep "import androidx.compose.material."` still matches ~100 files, but those are `material.icons` / `material.ripple` usages — legitimate even in M3 projects — **not** Material2 components. Only the 4 files above import actual M2 components.
- **Intentional remnants**: see "Intentionally Kept Exceptions" in [`ARCHITECTURE.md`](../../../../../../../../ARCHITECTURE.md).

---

## Documentation

### Documentation language — standardized to English (decided)
- **Decision**: all md documents — including the module READMEs (`data/.../DataREADME.md`, `domain/.../DomainREADME.md`) and the rule documents under `docs/` — are written in **English**. (The 2026.06 work first translated the `docs/` rules to Korean, then standardized everything to English by user decision.)
- **Note**: this is a documentation-language choice and does not change the code-comment rule. Code comments are still written in **Korean** (see "Coding Rules" in `CLAUDE.md`), and commit messages are still written in **Korean**.
- **Minor**: `DataREADME.md` does not yet reflect the ARCH-03 `UserCacheRepository` abstraction layer.

---

> This list is updated as progress is made. When an item is resolved, remove its section or mark it "done".
