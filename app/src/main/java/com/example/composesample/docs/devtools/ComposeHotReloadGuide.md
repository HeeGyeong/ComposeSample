# Compose Hot Reload (HotSwan) Guide

> ## Current Status — Enabled on `main` with HotSwan 2.4.3 (re-enabled 2026-09-15 on 2.0.0, patched 2026-09-22, 2.1.0 on 2026-10-01, 2.4.1 on 2026-12-10, 2.4.2 on 2026-12-23, 2.4.3 on 2026-12-28)
>
> **History.** From 2026-06-16 to 2026-09-15 the plugin line in `app/build.gradle` was commented out, because
> hotswan-compiler 1.2.1 broke the Kotlin 2.4.0 compiler:
>
> ```
> java.lang.ClassCastException: IrGenerationExtension$Companion cannot be cast to ProjectExtensionDescriptor
>   at com.skydoves.compose.hotswan.compiler.pre.PreComposePluginRegistrar.registerExtensions
> ```
>
> (an Internal compiler error on `:coordinator:compileDebugKotlin`; commenting out that single line was enough for the
> rest of the project to build on 2.4.0).
>
> **Compatible releases that followed** (JetBrains Marketplace change notes): **1.3.5** targets the Kotlin 2.4.0 compiler
> API and requires Kotlin 2.4.0+, **1.3.7** fixes a launch crash on Kotlin 2.4.0, and **2.0.0** (2026-09-13) replaces the
> runtime with an interpreter engine and lists Kotlin 2.3.x–2.4.x.
>
> **Why 2.0.0 rather than 1.3.7:** the Gradle plugin version must match the IDE plugin version, and the Marketplace installs
> 2.0.0 by default — pinning 1.3.7 would force every developer to side-load an old IDE plugin.
>
> **Verified on this project (Kotlin 2.4.20 / AGP 8.13.2 / Gradle 8.13), 2026-09-15:**
> - `./gradlew assembleDebug` passes with only the catalog version bump and the `app/build.gradle` line uncommented — zero source changes
> - HotSwan tasks exist only in the debug task graph (`transformDebugHotswanClasses`, `extractDebugInterpClasses`,
>   `packageDebugInterpAssets` on both `:app` and `:coordinator`); `./gradlew :app:assembleRelease --dry-run` contains none
> - The debug APK gains `libhotswan_interp.so` (arm64-v8a / armeabi-v7a / x86_64) and about 1,700 `assets/hotswan-v2*` entries
> - Installed on a real device (SM-A725F / API 33), the app launches without a crash and logcat shows
>   `HotSwanV2: v2 server listening on 127.0.0.1:8601`
>
> **2.0.0 → 2.0.2 (2026-09-22).** 2.0.2 fixes "an app could crash at launch on Kotlin 2.4" — a class holding a property
> declared with `by` over a state value failed during the first composition, surfacing elsewhere as a Compose layout
> error. This project is on Kotlin 2.4.20, so the patch applies. 2.0.1 only fixed Compose Desktop (Android unaffected).
> Checks run before committing the bump:
> - Only the debug runtime changed (`interpreter-runtime` / `-core` / `protocol` 2.0.0 → 2.0.2); the release runtime
>   classpath still has no HotSwan reference
> - `SKIPPED` stayed at 40 declarations with an identical list (forced recompile of `:app` and `:coordinator`)
> - Full render audit on a real device, run on both versions: 179 registry screens rendered with identical root sizes
>   (0 exceptions, no 0x0), and the 5 always-animating screens rendered identically under a real clock (see the test
>   guide for why those five need a different harness)
> - The checked-exception wrapping described below is **unchanged in 2.0.2** (re-measured)
>
> No HotSwan IDE plugin was installed on this machine at the time. The Marketplace installs the latest version, so the
> Gradle plugin follows the latest patch to stay matched.
>
> **Not verified:** an actual edit-and-reload round trip from the IDE — that needs the IDE plugin, which a CLI session cannot drive.
>
> **AGP 9.4.1 (2026-09-29) — now inside the official support matrix.** The 2.0.0 release notes list **AGP 9.x** (plus
> IntelliJ IDEA / Android Studio 2025.1+ and device API 28+); until this date the project ran it on AGP 8.13.2. Moving to
> Gradle 9.8.0 / AGP 9.4.1 with built-in Kotlin (compileSdk 37) changed nothing HotSwan-visible:
> - Forced recompile of `:app` and `:coordinator`: **the same 42 `SKIPPED` declarations** before and after (list diffed)
> - All Kotlin classes in the Android modules stay at class-file major 61 with zero `SwitchBootstraps` (see below)
> - On the device the app starts and logs `HotSwanV2: v2 server listening on 127.0.0.1:8601`, then registers 1,842
>   interpreter baseline classes
> - Full render audit: all 187 registry screens render with a non-zero root size
> The debug APK now also carries D8 API stubs for framework classes newer than minSdk (`SYNTHETIC`, `<clinit>` throws
> `NoClassDefFoundError`); they are unrelated to HotSwan and the release APK is unchanged.
>
> **2.4.2 → 2.4.3 (2026-12-28, DEP-CURRENCY-62, approved by the user).** A fix release (2026-12-24). Checks run before
> committing (Kotlin 2.5.0, Pixel 8 API 36 emulator):
> - Resolution changes only the three HotSwan coordinates (`interpreter-runtime` / `-core` / `protocol`) in the debug
>   configurations, and the release APK is byte-identical (1,574 entries, same CRCs and size)
> - **HotSwan's ASM no longer replaces AGP's.** In `buildEnvironment`, 2.4.2 lifted every `org.ow2.asm` module of the build
>   to 9.11.1; on 2.4.3 they resolve to the 9.9 that AGP asks for
> - The summary line is identical: `8390/15860 methods rewritten on 1503 user classes (7470 skipped); 1161/1922 _INTERP
>   siblings emitted`
> - **Local unit tests run without the interpreter.** `packageDebugUnitTestInterpBaseline` no longer runs and
>   `testDebugUnitTest` passes 590 of 590 as before; the slowest interpreted cases got faster (`A2uiDemoScriptTest` 1.32 s →
>   0.08 s, `RibbonPathTest` 0.37 s → 0.02 s). The test classpath still holds the rewritten classes — only the interpreter
>   is gone. `-Photswan.unitTestBaseline=true` brings it back; instrumented tests on a device are still interpreted
> - **The exclusions are still needed.** With every `exclude(...)` commented out, the default run fails 1 of 590 (Power-Assert's
>   `NotImplementedError`, so that one comes from the rewritten body rather than the interpreter) and the run with
>   `-Photswan.unitTestBaseline=true` 9 of 590 — the same kinds as on 2.4.2 (reflection 5, wrapped checked exceptions 3,
>   Power-Assert 1). The debug app on the device still runs interpreted, so the interpreter-only cases still apply there; to
>   reproduce one of them in a JVM test, pass the flag
> - **Service processes no longer start HotSwan.** Opening the multi-process example (`:remote` and `:isolated` services):
>   on 2.4.2 `:remote` started a second reload server (`v2 server listening on 127.0.0.1:8602 (port file written)`, after the
>   main process's 8601) and the app's port file then read 8602, and `:isolated` logged `HOT RELOAD IS OFF … EACCES` among 37
>   HotSwan lines. On 2.4.3 both log once that HotSwan starts only in a process hosting one of the app's Activities, and the
>   port file keeps the main process's 8601. No crash on either version
> - Full render audit before/after: 232/232 screens, identical sizes, no crash
> - Not adopted: `compiledUntilEdited` (new in 2.4.3, off by default — per-frame code stays compiled until it is edited)
>
> No hot reload was performed: no HotSwan IDE plugin is installed in Android Studio on this machine. Install the 2.4.3 one first.
>
> **2.4.1 → 2.4.2 (2026-12-23, DEP-CURRENCY-59, approved by the user).** A fix-only release (2026-12-16). Checks run before
> committing (Kotlin 2.5.0, Pixel 8 API 36 emulator; both sides on core 1.20.0):
> - Resolution changes only the five HotSwan coordinates and the ASM they bring (9.7.1 → 9.11.1) in the debug configurations;
>   release classes differ only by the version text edited for core 1.20.0
> - The summary line is identical: `8149/15513 methods rewritten on 1468 user classes (7364 skipped); 1128/1877 _INTERP
>   siblings emitted`
> - **Baseline classes are now parsed when the app first runs them.** Right after a cold start (three runs each) the allocated
>   Dalvik heap is 5 MB instead of 218 MB and total PSS 221–222 MB instead of 464–489 MB. The log line changed from
>   `registered 3138 interpreter baseline class(es)` to `interpreter baseline: 3138 class(es) …, each registered when the app
>   first runs it`; the server still listens on 127.0.0.1:8601
> - Full render audit before/after: 230/230 screens, identical sizes, no crash
> - **The exclusions are still needed.** With every `exclude(...)` commented out, `testDebugUnitTest` fails 9 of 551 tests, the
>   same kinds as on 2.4.1 (reflection 5, wrapped checked exceptions 3, Power-Assert 1)
> - The notes say `SwitchBootstraps.typeSwitch` is now evaluated. That was not measured here and the bytecode target stays at
>   17 (see "What the interpreter cannot execute" below)
>
> No hot reload was performed: no HotSwan IDE plugin is installed in Android Studio on this machine. Install the matching IDE plugin first.
>
> **2.1.0 → 2.4.1 (2026-12-10, DEP-CURRENCY-49, approved by the user).** The Android-relevant notes since 2.1.0: 2.2.0 stops
> putting HotSwan into release builds and profileable builds (this project only ever applied it to debug, so the release
> classpath was already clean); 2.3.0 is Apache 2.0 with the licence check and all server contact removed; 2.4.0 adds Kotlin
> 2.5.0 support (the HotSwan half of DEP-CURRENCY-42; the Koin half went with its compiler plugin 1.3.0-Beta1 on 2026-12-11) and fixes, among others,
> "functions returning a value class with a private constructor"; 2.4.1 fixes crashes (a `@JvmStatic` function on an object,
> an anonymous object stored in an interface-typed field, crossinline suspend across modules). Checks run before committing
> (Kotlin 2.4.21, Pixel 8 API 36 emulator):
> - Resolution changes only the five HotSwan coordinates in the debug configurations (runtime, runtime-core, protocol, and the
>   two compiler plugins); release compile/runtime are unchanged and still have no HotSwan reference
> - **2.4.1 no longer prints the per-declaration `w: [HotSwan v2] SKIPPED …` lines** (2.1.0 printed 119 for `:app` on the same
>   sources) and writes no report file. Its summary line is the new baseline and matches 2.1.0 except for three fewer
>   interpreter siblings: `7993/15332 methods rewritten on 1445 user classes (7339 skipped); 1108/1851 _INTERP siblings emitted
>   (754 skipped, 329 dropped-empty)` (2.1.0: 1111/1851)
> - The app starts with `HotSwanV2: v2 server listening on 127.0.0.1:8601` and registers 3,104 interpreter baseline classes
>   (2.1.0: 3,723); Dalvik heap right after start 240 MB (2.1.0: 248 MB); the debug variant's merged minSdk is still 26 and
>   `largeHeap` is still set
> - Full render audit on both versions: all 229 registry screens render with a non-zero size and no crash; the sizes are
>   identical except FlexBox (random widths and async images, different on every run)
> - The #190 recomposition-cause card reads the same: a write from an interpreted function has no app frame (17 interpreter
>   frames in an 83-frame stack), the excluded writer shows `bump(RecompositionCauseWriters.kt:20)`
> - **The exclusions are still needed.** With every `exclude(...)` commented out, `testDebugUnitTest` fails 9 of 533 tests,
>   the same kinds as on 2.1.0: caller-sensitive reflection (`IllegalAccessException`, 5), checked exceptions wrapped in
>   `UndeclaredThrowableException` (Koin 2, Ktor origin failover 1) and the Power-Assert intrinsic (1). The exclusions whose
>   evidence is on-device timing or behaviour were not re-measured; the release notes mention none of them
> - The value-class bridge failure below is fixed: a throwaway `internal fun …(): BackNavigationBehavior` now compiles in
>   `:app:compileDebugKotlin`. The example keeps its lookup table
>
> No HotSwan IDE plugin is installed in Android Studio on this machine (2024.2, 2025.2.3, 2025.3.4). Install the matching IDE
> plugin before using hot reload — the IDE and Gradle plugin versions must match.
>
> **Kotlin 2.4.21 → 2.5.0 (2026-12-11, DEP-CURRENCY-42), HotSwan unchanged at 2.4.1.** On 2.5.0 with unchanged sources the summary
> line was identical (7993/15332, 1108/1851 siblings). After the cleanup it reads `7992/15331 methods rewritten on 1445 user
> classes (7339 skipped); 1108/1851 _INTERP siblings emitted (754 skipped, 329 dropped-empty)` — one method fewer because
> `OrbitLoaderCards` dropped its private copy of `findActivity`. Kotlin 2.5.0 warns when a `tailrec` function has no tail
> calls, and only the debug compile — the one HotSwan rewrites — printed it, for `findActivity` and that copy (release still
> compiled both to loops); `findActivity` is now a plain loop. Full render audit before/after on the Pixel 8 API 36 emulator:
> 229/229 screens, identical sizes, no crash. `testDebugUnitTest` still passes 533/533 with the exclusions below.
>
> **2.0.2 → 2.1.0 (2026-10-01).** The 2.1.0 release notes (2026-09-28) are mostly IDE and iOS work; the Android-relevant
> fixes are saves that silently vanished, screens showing "applied" over stale content and state leaking into neighbouring
> composables. No requirement changed. Checks run before committing the bump (SM-A725F / Android 13):
> - Only the debug runtime changed (`interpreter-runtime` / `-core` / `protocol` 2.0.2 → 2.1.0); the release runtime
>   classpath is unchanged and still has no HotSwan reference
> - Forced recompile of `:app` and `:coordinator`: **the same 49 `SKIPPED` declarations** before and after (list diffed)
> - The app starts, logs `HotSwanV2: v2 server listening on 127.0.0.1:8601` and registers 1,936 interpreter baseline classes;
>   the debug variant's merged minSdk is still 26
> - Full render audit: all 191 registry screens render with a non-zero root size, no composition error swallowed, no crash
>   (same result as on 2.0.2 earlier that day)
> - The Power-Assert problem described below is **unchanged in 2.1.0**: with the exclusions removed the example fails with the
>   same `NotImplementedError`, so the two `exclude(...)` lines stay
>
> No HotSwan IDE plugin was installed in Android Studio on this machine at the time (2025.3.4). Install the 2.1.0 IDE plugin
> to match the Gradle plugin before using hot reload.
>
> **AGP 9.5.1 → 9.5.2 (2026-11-23, DEP-CURRENCY-36, patch).** Forced recompile of `:app`: the same 92 `SKIPPED` declarations (list diffed);
> forced rebuild: debug/release dex and KSP output byte-identical, and every APK entry except `app-metadata.properties` has the same CRC.

> **AGP 9.4.1 → 9.5.1 (2026-11-06, DEP-CURRENCY-18).** Still inside the "AGP 9.x" matrix; HotSwan stays on 2.1.0. Checks on a
> Pixel 4 API 30 emulator:
> - Forced recompile of `:app` and `:coordinator`: **the same 86 `SKIPPED` declarations** before and after (list diffed). A normal
>   build may print far fewer (12 in the gate log) because compile tasks restored from the build cache print nothing
> - Kotlin and KSP outputs (7,556 files) are byte-identical; the debug and release APKs list the same dex classes and files
> - D8 9.4.24 → 9.5.29 changes only code generation (register allocation, fewer moves); the debug dex `min-api` stays 26
> - The app logs `HotSwanV2: v2 server listening on 127.0.0.1:8601` and registers 2,954 interpreter baseline classes
> - Full render audit: all 215 registry screens render with a non-zero root size in debug and in release (release run as a
>   temporary `testBuildType "release"` with the debug key; an empty composition reads 0x0 with the same probe). Debug had
>   0 `FATAL EXCEPTION`; release crashed once, when the Screenshot Detection screen was closed on API 30 — a pre-existing
>   release-only bug that AGP 9.4.1 reproduces too (see KnownLimitations / RELEASE-API34-CAST-01). The interpreter runs that
>   lambda in debug, which is why debug-only audits never saw it

## Overview

Compose Hot Reload (HotSwan) is a development tool that, when you save a `.kt` file, applies the changes to a real device/emulator **within 1 second without restarting the app**.

- Navigation stack, scroll position, form input values, and ViewModel data are all preserved
- Constant values (padding, color, string) are applied within ~50ms by skipping compilation (Literal Patching)

## Behavior Pipeline (1.x)

```
1. Detect file change → identify module
2. Incrementally compile only the changed code
3. Extract only changed classes via DEX comparison
4. Swap classes in memory with a native agent
5. Recompose only the affected Compose scopes
```

> **2.0 changed step 4.** Per the 2.0.0 release notes the runtime no longer relies on swapping classes through the Android
> runtime; it runs HotSwan's own interpreter, which is also what lets Composables be added, removed or reordered in place.
> What this shows up as in this project's build: `transformDebugHotswanClasses` strips `*_INTERP` sibling classes and
> substitutes coroutine-impl shims, `packageDebugInterpAssets` packages interpreter baseline classes under
> `assets/hotswan-v2/classes/`, and the native interpreter ships as `libhotswan_interp.so`.

## Supported Scope

| Supported item | Notes |
|----------------|-------|
| Composable function bodies | text, color, layout, logic |
| Non-Composable functions | ViewModel, utilities |
| Adding and rearranging new Composables | |
| XML resource values | |
| data class properties | |
| extension / suspend functions | |

### What 2.0 leaves native (from this project's build log)

When HotSwan 2.0.0 was enabled (2026-09-15), `assembleDebug` printed `w: [HotSwan v2] SKIPPED ...` for **40 declarations —
28 methods and 12 whole classes** — that cannot be copied to the interpreter (the table below is that snapshot; the
current count follows it). They keep working, but edits to them need a full build. These `w:` lines are plugin
diagnostics, **not compiler warnings on the source** (the project's warning scan counts only `w: file://` lines).

| Reason | Count | Skipped unit | Examples in this project |
|--------|-------|--------------|--------------------------|
| `VIEW_RECEIVER_SUBTYPE` | 20 | method | `super.onCreate()` in activities (`MainActivity`, `BlogExampleActivity`, …), Room `*_Impl.createOpenDelegate`/`clearAllTables`, non-public `ViewModel` members |
| `FRAMEWORK_ENTRY_SUBCLASS` | 11 | whole class | `BaseApplication`, `LocationTrackingService`, the five Quick Settings `*TileService`s, the four Glance `*WidgetReceiver`s |
| `GENERIC_DECLARATION` | 8 | method | functions declaring type parameters, e.g. `onEachBatch<T>`, `measureInline<T>` |
| `HELPER_SUPER_CTOR_NEW_ARG` | 1 | whole class | `RubberBandOverscrollEffect` (the custom overscroll example). A field initialiser that constructs an object — here an `Animatable` plus an anonymous `Modifier.Node()` — lands in the same static `hotswanInit` helper as the super-constructor delegation, which the JVM verifier rejects (`Expected value generated with NEW`). Any class whose constructor builds objects into its fields can land here. |

**Count on 2.1.0 (`:app` build on 2026-11-19): 92 lines (119 by 2026-12-10).** Since 2.4.1 these lines are no longer printed —
see "2.1.0 → 2.4.1" in Current Status for the summary line that replaced them. On 2.1.0 the same four reasons had grown with
the examples — `VIEW_RECEIVER_SUBTYPE` 29, `FRAMEWORK_ENTRY_SUBCLASS` 17, `GENERIC_DECLARATION` 14,
`HELPER_SUPER_CTOR_NEW_ARG` 4 — and two reasons are new: `EXCLUDED_BY_CONFIG` 17 and `EXCLUDED_FILE_FACADE` 11. Those 28
lines are not limitations but the classes this project removes from the rewrite on purpose with `exclude(...)` in
`app/build.gradle` (each one explained in the sections below); an excluded file facade prints one line, an excluded class
one line. The count was a baseline, not a target: a new example could add lines, and the pre-work scan compared the `app`
lines before and after each change (on 2.4.1 it compares the summary line instead).

### What the interpreter cannot execute — JDK 21 `typeSwitch` (fixed by pinning jvmTarget to 17)

Unlike the `SKIPPED` list above, this one is silent. Kotlin lowers a type-checking `when` — both
`when (x) { is A -> … }` and the subject-less `when { x is A -> … }` — to a `java.lang.runtime.SwitchBootstraps.typeSwitch`
invokedynamic **when the JVM target is 21**. The 2.0.0 interpreter does not implement that bootstrap method and throws
`InterpreterInternalError: INVOKEDYNAMIC not yet implemented (unknown BSM … typeSwitch)` at runtime.

There is no crash and no build warning: the composition fails, is swallowed as "Error was captured in composition while
live edit was enabled" in logcat, and **the screen renders as a 0x0 semantics tree** — an empty screen.

Measured on 2026-09-16 (SM-A725F / Android 13): 26 of the 1687 instrumented classes carried the bytecode, and the three
screens whose copy sits on a composition path — `PictureInPictureExampleUI`, `ScreenshotDetectionExampleUI`,
`FeatureFlagExampleUI` (all reached through `findActivity()` / status rows) — rendered empty. Screens whose type switch
only runs on interaction (`SealedDomainErrorExampleUI`, `MVIExampleViewModel.onEvent`) rendered normally.

**Fix applied:** `config.gradle` pins the Kotlin/Java bytecode target to 17 (`kotlin { compilerOptions { jvmTarget } }` since AGP 9 built-in Kotlin, formerly `kotlinOptions.jvmTarget = '17'` +
`compileOptions` 17) while keeping the Java 21 toolchain. `SwitchBootstraps` is a JDK 21 API, so targeting 17 stops the
lowering at the source — all 26 classes came back clean and the three screens render again. Raising the target back to 21
reintroduces the problem for every type-checking `when` in the project, so it should wait for interpreter support. HotSwan 2.4.2 lists that
support in its release notes (2026-12-16); before raising the target, re-run the three screens above with it.

### Checked exceptions leaving a plain lambda are wrapped in `UndeclaredThrowableException`

The interpreter runs an ordinary (non-inline, non-suspend) Kotlin lambda as a `java.lang.reflect.Proxy`
(`InterpreterLambda`). `FunctionN.invoke` declares no checked exceptions, so when a **checked** exception escapes the
lambda, `Proxy` wraps it in `java.lang.reflect.UndeclaredThrowableException`. Any caller that catches the checked type
misses it. Debug builds only — the release variant has no HotSwan transform. A JVM unit test is affected too when the
lambda lives in app code: `testDebugUnitTest` runs the debug variant's transformed classes (measured 2026-10-12 with
`OriginFailoverTest`, see below); only lambdas written in the test sources themselves are left alone. Since HotSwan 2.4.3
(2026-12-28) `testDebugUnitTest` runs without the interpreter, so the wrapping reproduces in a JVM test only with
`-Photswan.unitTestBaseline=true` (the debug app on the device still runs interpreted).

Where it bites: `runInterruptible { Thread.sleep(…) }`. When the coroutine is cancelled, the thread is interrupted and
`Thread.sleep` throws `InterruptedException`. `runInterruptible` is supposed to catch that and turn it into a
`CancellationException`, but it receives the wrapper instead. The wrapper then escapes as an ordinary failure, and the
**debug app crashes** when you cancel.

Measured on 2026-09-22 (SM-A725F / Android 13, HotSwan 2.0.0; the plain-lambda row re-measured on 2.0.2 with the same
result). The lambdas lived in app code and were called from an
instrumented test:

| Lambda that throws `IOException` | Caught by `catch (e: IOException)`? |
|---|---|
| plain `val block: () -> Unit = { throw … }; block()` | ❌ `UndeclaredThrowableException` |
| inline (`listOf(1).forEach { throw … }`) | ✅ |
| suspend (`withContext(Dispatchers.IO) { throw … }`) | ✅ |
| suspend (`coroutineScope { throw … }`) | ✅ |
| **suspend function-typed parameter** (`fun run(block: suspend () -> T)`, called as `block()`) | ❌ `UndeclaredThrowableException` (2026-09-23) |

**The dividing line is not plain vs. suspend — it is whether the lambda exists as a value.** The two ✅ suspend rows
above are `withContext`/`coroutineScope` call sites, and both functions are `inline`, so the lambda body is compiled
into the caller and no `Proxy` is involved. A `suspend () -> T` **parameter** is still a function-typed value, so it is
still run as a `Proxy` and still wraps. Measured on 2026-09-23 (SM-A725F / Android 13, HotSwan 2.0.2) while building the
Certificate Pinning example: OkHttp's `SSLPeerUnverifiedException` escaping a `block: () -> StepResult` parameter was
wrapped, and converting the parameter to `suspend () -> StepResult` did **not** help.

So Retrofit/Ktor calls wrapped in `withContext` are fine. The risk is limited to function-typed values that let a
checked exception escape. Two workarounds, both in use here:

- Catch the exception inside the lambda and rethrow it unchecked — `Proxy` passes unchecked exceptions through
  untouched. `StructuredConcurrencyGuardrailExampleUI` does this and rethrows `CancellationException(...).initCause(e)`,
  which is the same translation `runInterruptible` makes.
- Classify by walking the **cause chain** instead of the outermost type, so the wrapper is transparent.
  `AppSecurityViewModel.toLog()` does this; it also survives wrapping introduced by OkHttp interceptors or coroutines,
  which is why it is the better default for network error handling.

### A framework-class callback that writes a composable's `by` local crashes with `NoSuchMethodError`

Inside a composable, an anonymous object that **extends a framework class** — `ContentObserver`, `BroadcastReceiver`,
a `Handler` subclass — and assigns a `var x by remember { mutableStateOf(...) }` local of that composable crashes in
debug **at the moment the system calls it**:
`NoSuchMethodError: No static method access$<function>$lambda$N(MutableState;…)V in class …Kt`. The write goes through a
synthetic accessor on the file facade, and under the dispatch rewrite that accessor is not there when the framework
enters the native method body. Release and a debug build with `-Photswan.dispatchRewriteEnabled=false` are fine.

Found on 2026-10-07 while adding the click-sound section to `HapticFeedbackExampleUI` (#108): a `ContentObserver` for
`Settings.System.SOUND_EFFECTS_ENABLED` crashed the debug app as soon as the setting changed (reproduced twice). A probe
file then separated the cases (SM-A725F / Android 13, HotSwan 2.1.0; each write wrapped in `try/catch` and logged):

| Anonymous object writing a composable's `by` local | Who calls it | Result |
|---|---|---|
| `Runnable`, `ContentObserver`, `BroadcastReceiver`, an app abstract class | app code, directly (`o.onChange(false)`), at once or 2 s later | ✅ |
| `ContentObserver` registered on a real setting | system (setting changed) | ❌ `NoSuchMethodError` |
| `BroadcastReceiver` (own-app broadcast) | system | ❌ `NoSuchMethodError` |
| `Handler` subclass (`handleMessage`) | system (`Looper`) | ❌ `NoSuchMethodError` |
| `Choreographer.FrameCallback` (interface) | system | ✅ |
| `Handler.Callback` (interface) | system | ✅ |

Whether the composable returns a value, is `private`, or uses `DisposableEffect` vs `remember` made no difference; reads
and writes from interface callbacks invoked by libraries (`AuthenticationResultCallback` in the biometric example,
`Player.Listener` in the Media3 example) also work. **The fix used here:** move the observer into a plain state-holder
class whose own `mutableStateOf` property it writes (`ClickSoundEnvironment`), and let the composable only `remember` it
and start/stop it in a `DisposableEffect`. A scan of the project found no other framework-class anonymous object writing
a composable local (the five anonymous objects that touch one all implement interfaces or sit inside code-sample strings).

### Kotlin Power-Assert breaks under the interpreter — two classes are excluded

The Power-Assert compiler plugin (`org.jetbrains.kotlin.plugin.power-assert`, added for `PowerAssertExample`) rewrites
call sites and replaces the intrinsic `PowerAssert.explanation` inside `@PowerAssert` functions. Code that HotSwan runs
in debug does not get those rewrites right. Measured on 2026-10-01 (SM-A725F / Android 13, HotSwan 2.0.2, Kotlin 2.4.20; the
`NotImplementedError` re-measured on 2.1.0 the same day — unchanged):

| Symptom | Where | With the class excluded |
|---|---|---|
| `NotImplementedError: Intrinsic property! Make sure the Power-Assert compiler plugin is applied` | a `@PowerAssert` function body that reads `PowerAssert.explanation` — on the device **and** in JVM unit tests (`debugUnitTest`) | explanation is delivered |
| A side-effecting sub-expression is evaluated **three times** (`powerCheck(counter.incrementAndGet() == 5)` → 3) | a Power-Assert-transformed call site | evaluated once, as in release |

Building with `-Photswan.dispatchRewriteEnabled=false` also gives the correct count, which isolates the cause to the
dispatch rewrite. `app/build.gradle` therefore excludes the two classes involved, by exact class name:

```groovy
hotSwanCompiler {
    exclude("com.example.composesample.presentation.example.component.architecture.development.test.PowerAssertChecksKt")
    exclude("com.example.composesample.presentation.example.component.architecture.development.test.PowerAssertViewModel")
}
```

Edits to those two classes need a full build. Any new `@PowerAssert` function, or a class that calls one, should be
added to the list. The transformed `kotlin.assert` / `kotlin.test` calls in this project's test code produced the
expected diagrams without any exclusion (JVM unit test and on-device instrumented test).

### Pausable composition in lazy prefetch does not pause — one more file is excluded

`LazyListCacheWindowExampleUI` measures whether a heavy LazyColumn item (12 child composables × 1.5 ms of busy work)
that is prefetched while the list is scrolling gets split across frames. Foundation's prefetch pauses only at the
start of a newly inserted restartable composable call, when the time left before the next frame runs out. Measured on
2026-10-02 (SM-A725F / Android 13, HotSwan 2.1.0, Compose 1.12.1), the same 4-second scroll in the real app:

| Build | Items composed by prefetch while scrolling | Split into 2 frames |
|---|---|---|
| debug, HotSwan as configured | 1 (about 50 ms in one chunk) | 0 |
| debug, `-Photswan.dispatchRewriteEnabled=false` | 5 | 2 |
| debug, file excluded (current setup) | 5 | 3 |
| release (debug-key signed) | 8 | 6 |

Even the first prefetched item, which had no learned timing to stop it, ran to completion in one chunk under the
dispatch rewrite, so the pause points were not reached. The file facade is therefore excluded:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.layout.lazycolumn.LazyListCacheWindowExampleUIKt")
```

The rest of that example (cache window sizes, visibility callbacks) gave the same numbers before and after the
exclusion. Note that an instrumented test did not reproduce the split at all, even with the file excluded and frames
advanced one by one at 12 ms intervals: every prefetched item came out in one chunk. The likely reason (not verified)
is that the View does not draw at the real frame rate under the test clock, so the prefetch scheduler sees an idle
frame and grants an unlimited budget. Measure this kind of behaviour in the real app.

### A per-frame drawing loop is 20x slower under the dispatch rewrite — two more classes are excluded

`DisplayRefreshRateExampleUI` measures frame intervals with a `withFrameNanos` loop and redraws a 90-bar interval chart
on every frame. Under HotSwan the chart's draw phase alone took longer than a whole frame, so the thing being measured
(the frame interval) collapsed. Measured on 2026-10-06 (SM-A725F / Android 13, 60 Hz, HotSwan 2.1.0, Compose 1.12.1)
with `dumpsys gfxinfo <pkg> framestats` over 2 seconds:

| Build | Frames in 2 s | Draw phase median | Late frames (> 25 ms) |
|---|---|---|---|
| debug, HotSwan as configured | 44 | 44.5 ms | 43 |
| debug, `-Photswan.dispatchRewriteEnabled=false` | 120 | 2.3 ms | 1 |
| debug, file facade excluded only | 112 | 14.4 ms | 19 |
| debug, file facade + `FramePacingMeter` excluded (current setup) | 120 | 1.8 ms | 1 |
| release (debug-key signed) | 120 | 1.0 ms | 1 (0 after `cmd package compile -m speed`) |

Excluding the file facade was not enough: the measuring class that the frame loop and the chart call on every frame
(`record()` once, `recentAt()` 90 times) is a separate class, so it is excluded by its own name:

```groovy
exclude("com.example.composesample.presentation.example.component.system.platform.display.DisplayRefreshRateExampleUIKt")
exclude("com.example.composesample.presentation.example.component.system.platform.display.FramePacingMeter")
```

The FrameMetrics card added to the same screen later (#134) follows the same rule: its per-frame listener
(`FrameMetricsRecorder`, called on a `HandlerThread` for every rendered frame), the aggregator it feeds (`FrameStageMeter`)
and the file facade (`FrameStageMetricsKt`) are excluded so the card measures the same code release runs. This was done
as a precaution under the rule above, not because a HotSwan-specific difference was measured.

The one late frame left in every 2-second window is not HotSwan: it is the frame that inserts a row into the result
table, a path that runs once every 2 seconds and stays cold under JIT. It disappears in a release build after
`adb shell cmd package compile -m speed -f com.example.composesample`.

The Pixelate example (#137) excludes its drawing code for the same reason, after measuring the difference. Each pixelated
text draws its content into two offscreen bitmaps on every redraw; with the rewrite the measured draw took about 5.5 ms
(plain `drawContent` 0.33 ms), with the three classes below excluded 0.8-1.0 ms (0.17 ms), and the release build after
`compile -m speed` 0.40-0.55 ms (0.12 ms) on the same Galaxy A72. `PixelBuffers` (the bitmaps per size) and `PixelateNode`
(the `Modifier.Node` variant) are separate classes from the file facade that holds the shared `drawPixelated` function:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.graphics.PixelateModifierKt")
exclude("com.example.composesample.presentation.example.component.ui.graphics.PixelateNode")
exclude("com.example.composesample.presentation.example.component.ui.graphics.PixelBuffers")
```

The Range download example (#139) excludes its download engine for the same reason. The "resume check" card runs six
scenarios, each downloading a 2 MiB file in 16 KiB chunks and then comparing the result byte by byte with two versions;
on the same Galaxy A72 the six took 34.4 s under the rewrite, 7.0 s with the three classes below excluded, and 3.4 s in
the release build after `compile -m speed`:

```groovy
exclude("com.example.composesample.presentation.example.component.data.download.RangeDownloadKt")
exclude("com.example.composesample.presentation.example.component.data.download.FakeFileServer")
exclude("com.example.composesample.presentation.example.component.data.download.RangeDownloader")
```

The ProfilingManager example's heap dump card (#174) excludes its dump parser for the same reason. `parseJavaHeapDump`
walks a `.perfetto-java-heap-dump` file once (17-117 MB, 0.3-5.6 million objects); on the same three device dumps it
took 10.3-38.6 s in `testDebugUnitTest` under the rewrite and 47-72 ms with `-Photswan.dispatchRewriteEnabled=false`.
With the three classes below excluded the debug unit test took 51-72 ms, the debug app on the Pixel Tablet API 35
emulator 325-445 ms for a 105-117 MB dump, and the release build after `compile -m speed` 58-80 ms for 20-27 MB:

```groovy
exclude("com.example.composesample.presentation.example.component.architecture.development.tracing.HeapDumpLabKt")
exclude("com.example.composesample.presentation.example.component.architecture.development.tracing.DumpCursor")
exclude("com.example.composesample.presentation.example.component.architecture.development.tracing.TypeCounter")
```

The trigger card added to the same example later (#193) excludes its snapshot parser for the same reason. `parseTriggerTrace`
walks a system-triggered trace snapshot (17-20 MB, about 0.7 million ftrace events) once; on the Pixel_8_API_36 emulator the
debug app took 266 s for one snapshot under the rewrite. With the two classes below excluded the debug app took 0.3-1.3 s
and the release build after `compile -m speed` 0.6-1.4 s on the same emulator, while the host was heavily loaded:

```groovy
exclude("com.example.composesample.presentation.example.component.architecture.development.tracing.ProfilingTriggerLabKt")
exclude("com.example.composesample.presentation.example.component.architecture.development.tracing.TraceCursor")
```

The same card shows how much of a debug app's Java heap HotSwan itself holds. A heap dump of the running debug app had
4.9-5.6 million objects, and the five classes with the most instances were all `org.objectweb.asm.tree.*`
(`VarInsnNode` 718,500, `LabelNode` 540,840, `InsnNode` 436,233, `MethodInsnNode` 431,079); the release build of the same
screen had 0.36-0.75 million objects, led by `java.lang.String`. Heap sizes and counts taken from a debug build therefore
say little about the release app.

The Gooey text morph example (#178) excludes its pixel analysis for the same reason. Its measurement cards read the screen
with `PixelCopy` and walk every pixel of each capture (about 480,000 on the Pixel Tablet API 35 emulator) to count ink
pixels and connected blobs; on a 2400 x 200 test image `InkAnalysis.analyze` took 829 ms in `testDebugUnitTest` under the
rewrite and 2.1 ms with `-Photswan.dispatchRewriteEnabled=false`. On the emulator the 41-step gap sweep (two captures per
step) needed about 30 s per step and did not finish; with the object below excluded the whole sweep took about 6 s, and
the debug and release builds produced the same counts:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.graphics.InkAnalysis")
```

The dialog background blur example excludes the pixel math of its pre-API-31 fallback for the same reason (found by the
#178 pre-work sibling search, together with a crash fixed in the same change). The card captures a box, scales it down
and runs a two-pass box blur, and shows the time it took; on the Pixel 4 API 30 emulator (904 x 303 capture, radius 6)
the release build took 7-21 ms at downscale 8 and 16-36 ms at downscale 1, the debug build under the rewrite about
170 ms and about 9 s, and the debug build with the object below excluded 16-82 ms and 20-29 ms:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.graphics.SoftwareBlur")
```

The Canvas.drawMesh ribbon example (#179) excludes its per-frame CPU work for the same reason. Its comparison card draws the
ribbon as 80 `drawLine` calls every frame from 81 centreline points computed on the CPU; under the rewrite the recorded
CPU time was 16-19 ms per frame and the screen fell to 27 fps on the Pixel Tablet API 35 emulator (release 35-56 µs). One
frame's worth of the math took 2,080 µs in `testDebugUnitTest` under the rewrite and 57 µs with
`-Photswan.dispatchRewriteEnabled=false`. With the math object and the drawing-helper file below excluded the debug build
recorded 272-418 µs (the remaining gap is the debuggable runtime) at 34 fps:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.graphics.RibbonMath")
exclude("com.example.composesample.presentation.example.component.ui.graphics.MeshRibbonDrawingKt")
```

The Waveform canvas example's re-record card (#182) excludes the tile loop that its neighbour boxes draw, for the same
reason. The card measures how much main-thread draw time a per-frame animation costs when it shares a layer with its
neighbours (`FrameMetrics.DRAW_DURATION`), so the neighbours' own drawing must cost what it costs in release. With 400
tiles re-recorded every frame, the debug build under the rewrite recorded a median of 9.33 ms per frame on the Pixel 4
API 30 emulator; with the file below excluded it recorded 0.54 ms (release 0.38 ms). The draw lambdas that bump the
counters stay in the screen file and are still rewritten:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.canvas.RecordScopeDrawingKt")
```

The PolygonShape example (#148) excludes the code its timing cards run inside the measured region. The morph card times
each `createOutline` that `Modifier.clip` makes through a counting wrapper (`CountingShape`), and the progress lambda it
passes to `MorphPolygonShape` is called inside that call; the cache card runs 1,000 frames of `createOutline` calls in a
loop. Under the rewrite the debug build recorded 299 µs per outline for the cheapest variant and 216 µs per frame for
two cache hits on the Pixel Tablet API 35 emulator. With the three classes below excluded and the loop moved out of the
`withContext { }` block, it recorded 27 µs and 1.56 µs (`-Photswan.dispatchRewriteEnabled=false`: 40 µs and 1.54 µs;
release: 13-16 µs and 0.09 µs). Excluding the file facade alone did not cover the loop: a suspend lambda is always
compiled to its own class, so the measuring loop lives in a plain function of the facade:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.shapes.PolygonShapeLabKt")
exclude("com.example.composesample.presentation.example.component.ui.shapes.CountingShape")
exclude("com.example.composesample.presentation.example.component.ui.shapes.MorphLabState")
```

The progressive blur example (#149) excludes its pixel math for the same reason as `InkAnalysis`. Its cards read the
screen with `PixelCopy` and walk every pixel of each capture to measure sharpness (neighbour luminance difference) and
edge spill. On a 2400 x 300 test image `BlurPixelMath.sharpness` took 1,201 ms in `testDebugUnitTest` under the rewrite,
1.38 ms with `-Photswan.dispatchRewriteEnabled=false` and 1.37 ms with the object below excluded. On the Pixel Tablet
API 35 emulator the first version, which also ran the math on the main thread, blocked it for seconds and logged 28
"Input dispatching timed out" ANRs; the math now runs on `Dispatchers.Default` and the object is excluded:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.graphics.BlurPixelMath")
```

The line-height mode example (#186) excludes its pixel loop for the same reason. For every mode it draws each line of the
paragraph alone into an offscreen bitmap (the other characters are hidden with a transparent span) and walks the pixels to
find the line's ink rows and the pixels it shares with the next line - about twenty to thirty lines of 170,000 pixels per
paragraph. One line took 11,493 µs in `testDebugUnitTest` under the rewrite, 218 µs with
`-Photswan.dispatchRewriteEnabled=false` and 79 µs with the object below excluded. The measuring runs on
`Dispatchers.Default`:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.text.LineInkMath")
```

### A function-reference default argument fails inside the interpreter — one state class is excluded

Found while writing the Embedded Photo Picker real tabs (#154). `PickerLabState(resolver, scope, now = SystemClock::uptimeMillis)`
is created in a `remember` block. On the Pixel 8 API 36 emulator (debug build) the View screen's tab threw
`IllegalArgumentException: field ...PickerLabState.now has type kotlin.jvm.functions.Function0, got com.skydoves.compose.hotswan...`
from `ReflectionArtBridge.putInstanceField`. Compose logged it as "Error was captured in composition while live edit was
enabled" and kept the last frame, so nothing crashed but the screen stopped updating - the tab row and the back button
stopped responding while the bottom sheet still dragged. With the class excluded the constructor and its default argument
run natively and the tab works (0 captured errors):

```groovy
exclude("com.example.composesample.presentation.example.component.ui.media.picker.PickerLabState")
```

If a screen freezes in debug only, search logcat for "Error was captured in composition" before suspecting the code.

### A per-pixel CPU mirror and a microbenchmark — three shader classes are excluded

Found while writing the `RuntimeColorFilter` cards of the AGSL example (#180). Card ① computes the same grading formula as the
shader on the CPU for 96,000 pixels (the expected picture), and card ⑤ times `RuntimeColorFilter(...)` against
`setFloatUniform(...)` in a loop. With the classes rewritten, on the Pixel 8 API 36 emulator (debug build):

| | rewritten | excluded (current setup) | release |
|---|---|---|---|
| CPU mirror, 96,000 pixels | 12,666 ms | 20.6 ms | — |
| `setFloatUniform` median (30 rounds) | 6.5-7.1 µs | 1.1 µs | 0.46-0.83 µs |
| first-creation time kept in a `@Volatile` field of the object | stayed `-1` | recorded | recorded |

The mirror runs off the main thread now, but 12.7 s would still have left the card empty for that long, and the benchmark
measured the interpreter instead of the parse cost. The excluded names (the platform probes and benchmark, the formula
object, and the file facade holding its private helpers):

```groovy
exclude("com.example.composesample.presentation.example.component.ui.shader.RuntimeColorFilterApi36")
exclude("com.example.composesample.presentation.example.component.ui.shader.ColorGradeMath")
exclude("com.example.composesample.presentation.example.component.ui.shader.RuntimeColorFilterLabKt")
```

### KSP-generated AppFunctions serializers break under the rewrite — the generated factory and inventory are excluded

Found while writing the AppFunctions example (#169). The appfunctions KSP compiler generates, next to the service, a serializer
for each `@AppFunctionSerializable` class (`$NoteFactory`) and an inventory of the declared functions. In the debug build the
log printed `BytecodeExtractor: skipping '$NoteFactory_INTERP'`, and at run time `InterpreterDispatcher: class '$NoteFactory' not
registered — returning default for 'toAppFunctionData(...)'`. The function itself ran (the note was saved), but building the
return value got `null` back, so the caller received `AppFunctionAppUnknownException("Something went wrong when executing an
app function")` for every function that returns an object or a list (Pixel 8 API 36 emulator). Release builds were never
affected. With the two generated classes excluded, debug returns the same values as release. The names contain `$`, so the
Groovy strings use single quotes:

```groovy
exclude('com.example.composesample.presentation.example.component.system.ai.appfunctions.$NoteFactory')
exclude('com.example.composesample.presentation.example.component.system.ai.appfunctions.$BaseSampleNoteAppFunctionService_AppFunctionInventory')
```

The generated `SampleNoteAppFunctionService` and its abstract base are `Service` subclasses, which the plugin already leaves
native (`FRAMEWORK_ENTRY_SUBCLASS`).

### Code that takes a Compose `Matrix` reads a null array under the rewrite — the orbit loader's math and drawing are excluded

Found while writing the 3D orbit loader (#192, Compose Loaders screen). Compose's `Matrix` is a `value class` over a
`FloatArray`, so a function that takes one compiles to a method that takes the array (`originalPoints-jber4d0(…, float[], …)`).
Under the rewrite, 5 of the 8 tests in `OrbitLoaderLabTest` failed in `testDebugUnitTest` with
`NullPointerException: FALOAD on null` inside the app functions that read `matrix.values` (`originalPoints`, `OrbitFrame.update`,
`mapReadout`); the matrix came from the app's own `orbitMatrix(tilt)`. With `-Photswan.dispatchRewriteEnabled=false` the same
tests passed. The classes below are excluded: the files and classes that create or read the matrix, and the per-frame drawing
and per-pixel loops of the same example, which should run at release speed. After the exclusion all 8 tests pass under the rewrite,
and on the Pixel 8 API 36 emulator the debug build draws the same frames as release. The screen file
(`OrbitLoaderCardsKt`), which only keeps the matrix in `remember` and passes it on, is still rewritten:

```groovy
exclude("com.example.composesample.presentation.example.component.ui.canvas.OrbitLoaderLabKt")
exclude("com.example.composesample.presentation.example.component.ui.canvas.OrbitFrame")
exclude("com.example.composesample.presentation.example.component.ui.canvas.OrbitPixelMath")
exclude("com.example.composesample.presentation.example.component.ui.canvas.OrbitLoaderDrawingKt")
exclude("com.example.composesample.presentation.example.component.ui.canvas.OrbitBrushCache")
exclude("com.example.composesample.presentation.example.component.ui.canvas.OrbitIdRenderer")
```

### `@Synchronized` loses its mutual exclusion under the dispatch rewrite — use a `synchronized` block

Found while writing the Range download example (#139). Its fake server's `handle()` was marked `@Synchronized` so that
one request sees one file version; four connections call it at the same time. In `testDebugUnitTest` (debug classes,
HotSwan 2.1.0, Kotlin 2.4.21) the requests overlapped: the sequence numbers assigned inside the method were printed out of
order, and three requests read the old file while a fourth was replacing it. The same probe passed with
`-Photswan.dispatchRewriteEnabled=false`, and also under the rewrite once the body was wrapped in a `synchronized(lock) { }`
block instead of the annotation:

| Build | `@Synchronized fun handle()` | `fun handle() = synchronized(lock) { … }` |
|---|---|---|
| debug classes, HotSwan as configured | ❌ overlapping calls | ✅ one at a time |
| debug classes, `-Photswan.dispatchRewriteEnabled=false` | ✅ one at a time | ✅ |

The annotation only sets the method's `ACC_SYNCHRONIZED` flag, while the block compiles to explicit monitor
instructions in the body. In app code that runs under the rewrite, prefer the block (or a `Mutex` in coroutines).

### A Ktor client plugin that throws a checked `IOException` — two more classes are excluded

The origin-failover card of `KtorAdvancedConfigExampleUI` (#130) is a Ktor client plugin: its `on(Send)` lambda throws
`OriginUnavailableException` (an `IOException`) while the cooldown is running, and the `MockEngine` handlers that stand
in for the two servers throw `IOException("connection reset")` to imitate a broken write. Both lambdas are values, so
under the dispatch rewrite the exception reached the caller as `UndeclaredThrowableException` and the scenario's
`catch (e: IOException)` missed it. Measured on 2026-10-12 (HotSwan 2.1.0, Kotlin 2.4.21) in `testDebugUnitTest`:

| Build | Cooldown scenario | Unit test |
|---|---|---|
| debug classes, HotSwan as configured | `UndeclaredThrowableException` (cause `OriginUnavailableException`) | 1 of 2 fails |
| debug classes, file facade and `TwoOrigins` excluded (current setup) | `OriginUnavailableException` caught as `IOException` | 2 of 2 pass |

On the device the debug and release builds then show the same 10 of 10 results. The excluded names:

```groovy
exclude("com.example.composesample.presentation.example.component.data.api.OriginFailoverKt")
exclude("com.example.composesample.presentation.example.component.data.api.TwoOrigins")
```

Ordinary Ktor calls are not affected — the exception has to escape a lambda that exists as a value. A real failover
plugin in a debug build would hit the same wrapping, which is one more reason to classify network errors by their cause
chain (see the section on checked exceptions above).

### A DataStore read that fails with `CorruptionException` — one more class is excluded

The corruption card of `DataStoreExampleUI` (#143) overwrites a DataStore file with junk and reads it again with the
default `ReThrowCorruptionHandler`. `CorruptionException` extends `IOException`, so it is a checked exception. The
read runs inside `DataStoreViewModel.withStore(file) { store -> store.data.first() }`, a private member function that
takes a `suspend (DataStore<T>) -> R` and calls it from inside another suspend lambda. Measured on 2026-10-26
(SM-A725F / Android 13, HotSwan 2.1.0):

| Build | Result of the default-handler read |
|---|---|
| debug, HotSwan as configured | `UndeclaredThrowableException` ← `CorruptionException: Corruption in file …` ← `CorruptionException` (serializer). The stack shows `ReflectionArtBridge.invokeWithSpreader` → `$Proxy2.invoke` |
| release (debug-key signed) | `CorruptionException: Corruption in file …` ← `CorruptionException` |
| debug, `DataStoreViewModel` excluded (current setup) | same as release |

The excluded name:

```groovy
exclude("com.example.composesample.presentation.example.component.data.storage.DataStoreViewModel")
```

Excluding the class does **not** make the card's timings match release. With the exclusion, debug still took
76 ms for 200 `apply()` calls and 2652 ms for 200 separate `updateData` calls, against 23 ms and 361–381 ms in release.
The gap comes from the debuggable build, not from HotSwan, so the card's reading notes quote release numbers.

The same day, a probe file of top-level functions (deleted afterwards) did **not** reproduce the wrapping for a
`suspend () -> R` or `suspend (String) -> R` parameter. That held whether the parameter was called directly or from
inside another suspend lambda, whether it threw directly or through a library `Flow`, and whether it threw after a real
suspension (`delay`, `withContext(Dispatchers.IO)`): 12 shapes, none wrapped. A plain `() -> R` parameter still wrapped
(`UndeclaredThrowableException ← IOException`). So on 2.1.0 the "suspend function-typed parameter" row in the
checked-exception section above does not hold for every call site, and the exact trigger was not isolated. The
advice does not change: classify by cause chain, and confirm checked-exception handling in release.

### A Koin resolution failure inside a plain lambda — one more file is excluded

The Koin Compiler Plugin example (#106) runs two resolutions that pass the build and fail at runtime (a mismatched
`named()` qualifier and a missing `parametersOf`) and prints the exception chain. Koin's `InstanceCreationException`
extends `Exception`, so on the JVM it is a checked exception, and the call is made from a `() -> Any` lambda passed to a
top-level helper in `KoinCompilerPluginLab.kt`. Measured on 2026-11-05 (HotSwan 2.1.0, Kotlin 2.4.21):

| Build | Chain of the qualifier mismatch |
|---|---|
| `testDebugUnitTest`, HotSwan as configured | `UndeclaredThrowableException` ← `InstanceCreationException` ← `NoDefinitionFoundException` |
| release (debug-key signed, Pixel 4 API 30 emulator) | `InstanceCreationException` ← `NoDefinitionFoundException` |
| debug, `KoinCompilerPluginLabKt` excluded (current setup) | same as release (unit tests, and 3 device runs identical to the release run) |

The excluded name:

```groovy
exclude("com.example.composesample.presentation.example.component.architecture.development.di.KoinCompilerPluginLabKt")
```

The unit tests compare the whole chain, which is how this was caught: the first version used `contains(...)` and passed
in debug. The plugin's own rewrite was not affected - `single<T>()` calls that the Koin plugin turned into constructor
lambdas resolved correctly under the interpreter before the exclusion; only the outer wrapper differed.

### Caller-sensitive reflection fails under the interpreter — one more class is excluded

Found while writing the sensitive-types example (#144). Its copy() card reads `Class.getDeclaredMethods()` and calls
`Method.invoke` on a data class's generated `copy`. In `testDebugUnitTest` (debug classes, HotSwan 2.1.0, Kotlin 2.4.21)
the interpreter's reflection bridge threw before the method was even found:

```
java.lang.IllegalAccessException: Attempt to lookup caller-sensitive method using restricted lookup object
    at java.lang.invoke.MethodHandles$Lookup.unreflect(...)
    at com.skydoves.compose.hotswan.interpreter.runtime.ReflectionArtBridge.resolveMethodHandleReflectively(...)
```

| Build | `getDeclaredMethods` / `Method.invoke` |
|---|---|
| debug classes, HotSwan as configured | ❌ `IllegalAccessException` (restricted lookup object) |
| debug classes, `-Photswan.dispatchRewriteEnabled=false` | ✅ 6 of 6 tests pass |
| debug classes, `CopyVisibilityProbe` excluded (current setup) | ✅ 6 of 6; device debug and release show the same rows |

Only the reflection calls were moved into one object so that the rest of the file still hot-reloads:

```groovy
exclude("com.example.composesample.presentation.example.component.architecture.development.language.CopyVisibilityProbe")
```

Plain `Class` lookups that are not caller-sensitive (`javaClass.simpleName`, `::class.java`) were not affected.

The stack trace example's StackTraceRecoverable card (#165) hit the same error: it calls kotlinx.coroutines' internal
`tryCopyException` through `Method.invoke`, and 4 of its 7 debug unit tests failed with the same
`IllegalAccessException` from `ReflectionArtBridge.resolveMethodHandleReflectively`. The call was moved into
`LibraryCopyProbe` (an `object` holding only the reflection) and that class is excluded the same way:

```groovy
exclude("com.example.composesample.presentation.example.component.architecture.development.concurrency.LibraryCopyProbe")
```

The coroutines library's own reflective lookup (`getMethod("copyForStackTraceRecovery")` during stack trace
recovery) was not affected - library classes are not rewritten, only the app's.

### An example that reads NPE frames and Kotlin null-check messages — five platform-type classes are excluded

Found while writing the Java platform types example (#209). Each scenario catches a `NullPointerException` and shows the
first stack frame in the example's package ("where it failed") and the message Kotlin's null check put there (method
and lambda names included). In the debug APK the rewrite copies each scenario method to `name$hotswanCompiled` and
renames the lambda to `tagLine_hotswanCompiled$lambda$0` (dexdump); the two Java classes of the example are not
rewritten. Pixel 8 API 36 emulator, HotSwan 2.4.3:

| Build | "Where it failed", scenarios ①-⑤ | Messages |
|---|---|---|
| debug, HotSwan as configured | "(outside this package)" for all five | not recorded |
| release (debug-key signed, no R8) | `ProfileRepository.declaredNickname`, `ProfileRenderer.headerLength`, … | `method ProfileRenderer.tagLine$lambda$0, parameter it`, … |
| debug, five classes excluded (current setup) | same as release | same as release, character for character |

The classes that run the scenarios are excluded; the screen file still hot-reloads:

```groovy
exclude("com.example.composesample.presentation.example.component.architecture.development.language.platformtype.PlatformTypeLabKt")
exclude("com.example.composesample.presentation.example.component.architecture.development.language.platformtype.ProfileRepository")
exclude("com.example.composesample.presentation.example.component.architecture.development.language.platformtype.ProfileRenderer")
exclude("com.example.composesample.presentation.example.component.architecture.development.language.platformtype.KotlinNicknameListener")
exclude("com.example.composesample.presentation.example.component.architecture.development.language.platformtype.ProfileCard")
```

This is the same loss of "where" as the debug crash stacks below, seen from inside the app.

### A `private var` in an `object` or at the top level reads back its initial value under the dispatch rewrite

Found while writing the clipboard / text processing example (#146). `ProcessTextLog` (an `object`) numbered its records
with `private var nextId = 1` and `val id = nextId++`; on the device every record came out as `#1`, and updating "record
1" changed all of them. `testDebugUnitTest` reproduced it, and the same test passed with
`-Photswan.dispatchRewriteEnabled=false`. Narrowing it down took three probe rounds (HotSwan 2.1.0, Kotlin 2.4.21, debug
unit tests); the decisive one writes 9 and reads the property back in the same function:

| Declaration | `n = 9; return n` under the rewrite | `dispatchRewriteEnabled=false` |
|---|---|---|
| `object { private var n = 5 }` | ❌ `5` | ✅ `9` |
| `object { private var s: String? = "init" }` (`s = "new"`) | ❌ `"init"` | ✅ `"new"` |
| `object { private var n: Int; init { n = 5 } }` | ❌ `5` | ✅ `9` |
| top-level `private var n = 5` | ❌ `5` | ✅ `9` |
| `object { private var n = 0 }` · top-level `private var n = 0` | ✅ `9` | ✅ `9` |
| `object { var n = 5 }` (public) | ✅ `9` | ✅ `9` |

So the write is not what goes missing — reading the property returns the value it was initialized with. Every earlier
failure fits that: `nextId++` from 1 gives `[1, 1]`, `n += 1; return n - 1` from 1 gives `[0, 0]`, and reassigning a
`private var list = listOf()` always reads an empty list. Properties that start at the type's default (`0`, `false`,
`null`) behaved normally — `++seq` from 0, `@Volatile private var holder: Holder? = null` with lazy creation, and plain
setters all gave the expected values — as did `internal`/public properties and a `companion object`'s private
property. There is no error and no `SKIPPED` line in the build log.

In app code that runs under the rewrite, keep mutable singleton state in a `val` holder (`AtomicInteger`,
`MutableStateFlow`, a mutable collection), start a private `var` at its default value, or make it non-private.
`ProcessTextLog` now uses `AtomicInteger`. Prework axis ㉘ looks for private `var`s in an `object` or a file that have a
non-default initializer (or an `init` assignment) and are assigned later; on 2026-10-22 it found none besides the fixed one
(the two hits of a broader first version, `seq = 0` in `PerItemViewModelExampleUI` and `holder = null` in `OutboxWork`,
start at defaults and showed correct values on the device).

### A function that returns a library value class with a private constructor breaks the debug compile

Found while writing the adaptive multi-pane example (#118). A small mapper
`private fun BackMode.toBehavior(): BackNavigationBehavior = when (this) { … }` returned
`androidx.compose.material3.adaptive.navigation.BackNavigationBehavior`, a `value class` whose constructor is private.
`:app:compileDebugKotlin` failed under HotSwan 2.1.0 with

```
e: org.jetbrains.kotlin.fir.pipeline.IrGenerationExtensionException: B3: value class BackNavigationBehavior has no
   primary constructor — cannot build dispatch return bridge for toBehavior.
```

The dispatch rewrite needs to rebuild the value class to return it from the interpreter path, and it cannot reach that
constructor. A throwaway probe confirmed the scope: a plain, non-composable `internal fun probeBehavior(…): BackNavigationBehavior`
fails `:app:compileDebugKotlin` with the same message, while `:app:compileReleaseKotlin` compiles it. Looking the value up instead of returning
it from our own function avoids the bridge: the example keeps a `Map<BackMode, BackNavigationBehavior>` and calls
`getValue(mode)` where it needs one, and its composables take the app's own enum instead of the library value class.

**Fixed in 2.4.x.** The 2.4.0 notes list "functions returning a value class with a private constructor (KeyboardType,
ImeAction)" among the fixed build failures; on 2.4.1 the same throwaway probe compiles in `:app:compileDebugKotlin`
(2026-12-10). The example keeps its lookup table — it works on either version.

### Stack traces from a debug build show no app frames — read crashes and ANRs from release

Found while writing the process exit post-mortem example (#159). The same deliberate failures — a crash thrown from a
click handler and an ANR from a click handler that sleeps on the main thread — were triggered in debug (HotSwan 2.1.0 as
configured) and in release (debug-key signed) on a Galaxy A72 (API 33) and a Pixel Tablet API 35 emulator:

| Trace | debug, HotSwan as configured | release |
|---|---|---|
| Crash stack in logcat (`AndroidRuntime: FATAL EXCEPTION`, Galaxy A72) | 71 frames, **0 app frames**, 16 `com.skydoves.compose.hotswan.interpreter.runtime.*` frames — the exception is created through `Constructor.newInstance` by the interpreter | 55 frames, 4 app frames on top (`triggerCrash`, the click lambda) |
| ANR trace, `"main"` thread (`ApplicationExitInfo.getTraceInputStream`, both devices) | 94–95 frames, **0 app frames** — `Thread.sleep` is followed by `MethodHandle.invokeExact` / `Transformers$…` frames | 61–62 frames, 5 app frames — `blockMainThreadForAnr` at line 6–7, then `triggerAnr`, the click lambda, Compose `performClick` |

The exception message and type are unchanged, so "what" still reads correctly; "where" does not. Anything that groups
or symbolicates by the top app frame — a crash reporter, an ANR upload, a log search for a class name — sees nothing of
the app in a debug build. When the location matters, reproduce in release (or exclude the class from the rewrite and
compare). The example's reading card and guide state the same numbers.

### Side effect: the interpreter baseline needs a large heap — the debug variant sets `largeHeap`

On start, HotSwan fills an interpreter baseline with the app's class bytecode on a background thread
(`hotswan-baseline-fill`, "registered 2391 interpreter baseline class(es)" on 2026-10-22). As the examples grew, a debug
build used about 160 MB of Java heap right after start (Galaxy A72, `dumpsys meminfo` Dalvik heap allocated), and on
devices whose `dalvik.vm.heapgrowthlimit` is 192m — the Pixel 7 Pro API 34 and Pixel Tablet API 35 AVDs — that thread
died with `OutOfMemoryError` every time, taking the app down before the first screen (DEBUG-HEAP-OOM-01, found while
measuring #146). `app/src/debug/AndroidManifest.xml` now sets `android:largeHeap="true"`, which raises the limit to
`heapsize` (512–576 MB) for the debug variant only; the merged release manifest has no `largeHeap`
(`aapt2 dump xmltree`). With it the Pixel Tablet API 35 AVD starts the debug app, finishes the baseline fill and opens
examples. Because debug now has far more headroom than release, measure memory behaviour in release.

### Side effect: the debug variant's minSdk becomes 26

`interpreter-runtime:2.0.0` declares `minSdkVersion="26"`, and the plugin adds it to debug only. The merged manifests
therefore differ by variant — verified in `app/build/outputs/logs/manifest-merger-*-report.txt` on 2026-09-16:

| Variant | Merged `minSdkVersion` |
|---------|------------------------|
| debug   | **26** (raised by the HotSwan runtime) |
| release | 24 (the value declared in `libs.versions.toml`) |

Two consequences worth knowing:

1. Debug builds cannot be installed on API 24-25 devices. Release builds still can.
2. `lint` analyses the debug variant, so it reports 23 `ObsoleteSdkInt` warnings ("SDK_INT is always >= 26") for guards
   that are **still required by the release variant**. Do not delete those guards on lint's advice.

## Version Requirements

- **HotSwan 2.4.x (current: 2.4.3):** adds Kotlin 2.5.0 (2.3.21+ keep working, per the 2.3.0 notes), AGP 9.x, device API 28+ — runs here on Kotlin 2.5.0 (2.4.21 until 2026-12-11) / AGP 9.5.3 / Gradle 9.9.4 (see "Current Status")
- **HotSwan 2.0.x–2.1.x:** Kotlin 2.3.x–2.4.x, AGP 9.x (official), IntelliJ IDEA / Android Studio 2025.1+, device API 28+ — fails on Kotlin 2.5.0 (`NoSuchMethodError` on `IrPluginContext.getMessageCollector()`)
- **HotSwan 1.3.5–1.3.7:** Kotlin 2.4.0 or later (projects on Kotlin 2.2.x–2.3.x should stay on 1.3.4)
- **HotSwan 1.2.1:** Kotlin 2.3.x — fails at compiler-extension registration on Kotlin 2.4.0
- The Gradle plugin adds its runtime dependency and the required compiler flags itself — no extra dependency is needed. The only configuration block in this project is the `hotSwanCompiler { exclude(...) }` list (Power-Assert and the other cases above; still needed on 2.4.3)

## Installation (Gradle setup already applied to the project)

### 1. Install the IDE plugin
`Settings → Plugins → Marketplace` → search **"Compose HotSwan"** → Install → restart the IDE

### 2. Gradle setup

**libs.versions.toml:**
```toml
[plugins]
hotswan-compiler = { id = "com.github.skydoves.compose.hotswan.compiler", version = "2.4.3" }
```

**root build.gradle:**
```groovy
alias(libs.plugins.hotswan.compiler) apply false
```

**app/build.gradle:**
```groovy
alias(libs.plugins.hotswan.compiler)
```

### 3. IDE configuration
`Settings → Tools → Compose HotSwan`
- Module Path: `:app` (default)
- App Package Name: `com.example.composesample` (matches applicationId)

## Notes

- **The IDE and Gradle plugin versions must match** (current Gradle plugin: 2.4.3)
- When you update the IDE plugin, also change the version in `libs.versions.toml`
- Structural changes (class hierarchy changes, adding interfaces, etc.) may require an app restart
- Hot Reload is a development convenience tool and does not affect the final build — its tasks are absent from the release task graph

## References

- Official site: https://hotswan.dev
- Install guide: https://hotswan.dev/install
- Blog: https://hotswan.dev/blog/compose-hot-reload
- JetBrains Marketplace: https://plugins.jetbrains.com/plugin/30551-compose-hotswan/
- Issue tracker: https://github.com/skydoves/compose-hotswan-issuetracker
