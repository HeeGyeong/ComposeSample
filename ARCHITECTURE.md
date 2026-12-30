# ARCHITECTURE.md — Architecture Decision Record

Records ComposeSample's architecture structure and **"why it is designed this way."**
For rules (how to write code) see `CLAUDE.md`; for API listings see the per-module READMEs.

---

## Module Structure

```
ComposeSample
├── app         # UI layer (Compose, ViewModel, DI modules, examples)
├── data        # Data layer (Repository implementations, API, Room)
├── domain      # Domain layer (Repository interfaces, UseCase, Model) — pure Kotlin(JVM)
├── Core        # Navigation interface
├── Coordinator # Coordinator pattern implementation
├── companionlab # Kotlin companion blocks/extensions example (#126) — compiled with its own experimental flag
└── valueclasslab # Kotlin 2.5.0 full value class example (#195) — compiled with its own experimental flag
```

## Layer Dependency Rules

| Layer | Allowed dependencies | Forbidden |
|-------|----------------------|-----------|
| domain | none (pure Kotlin) | Android framework, Retrofit, Gson |
| data | domain | presentation |
| app(presentation) | domain, data | - |

- Dependencies are wired at runtime via Koin; compile-time dependencies never go beyond the table above.
- `Coordinator`/`Core` are auxiliary modules for abstracting screen transitions.
- `companionlab` is an example-only module (pure Kotlin/JVM + one Java class). app depends on it and calls only its Java entry point `CompanionLab` (see ARCH-06).
- `valueclasslab` is the same kind of module for `-Xfull-value-classes`; app calls only its Java entry point `ValueClassLab` (see ARCH-08).

---

## Key Architecture Decisions (ARCH refactoring)

### ARCH-01 / ARCH-02 — Remove Retrofit/Gson from domain
- **Decision**: domain Repository interfaces, which used to return `retrofit2.Call`, now expose `suspend fun`s that return domain types. `MovieResponse`/`PostData` match their property names to the JSON keys to drop the `@SerializedName`(Gson) dependency.
- **Why**: if framework types leak into the domain contract, the domain becomes tied to the network implementation, breaking its purity and testability.

### ARCH-03 — Remove presentation → data direct reference (DataCache)
- **Decision**: `DataCacheViewModel`, which used to reference `RoomSingleton` directly, was separated into a `UserCacheRepository` (interface) + `UserCacheRepositoryImpl` (delegating to ExampleDao) abstraction registered in `RepositoryModule`.
- **Trade-off**: because `UserData` is a Room `@Entity` it cannot live in the pure-Kotlin domain, so the **abstraction interface was placed in the data layer, not domain** (mapping to a domain model was kept out of scope). The layer rule (presentation depends on an abstraction instead of referencing data directly) is still honored.

### ARCH-04 — Convert the domain module to pure Kotlin(JVM)
- **Decision**: domain was converted from `com.android.library` + `kotlin.android` to `kotlin("jvm")`. The config.gradle/core-dependencies.gradle application was removed to block transitive Room/Retrofit/Ktor dependencies.
- **Why**: after confirming domain has zero external dependencies (only suspend/List), framework dependencies are made **physically impossible** at the build-system level. The androidTest template, unsupported in pure jvm, was removed; only `testImplementation(junit)` is kept.

### ARCH-05 — Move UI-only models from domain to app
- **Decision**: moved `ExampleObject`/`ExampleMoveType` from `domain.model` to the app `presentation.example.model` package (imports updated across 8 referencing files).
- **Why**: example-list items and the move type are not business models but **UI/app-only concepts**. Only pure business models remain in domain.

### ARCH-06 — Confine an experimental compiler flag to its own module (2026-12-02, #126)
- **Decision**: the Kotlin companion blocks/extensions example lives in a new pure-Kotlin/JVM module `companionlab`, which alone is compiled with `-Xcompanion-blocks-and-extensions`. app depends on it but calls only the Java class `CompanionLab`, which exchanges JDK types (`String`, `List`, `Class`).
- **Why**: Kotlin 2.4.21 has only this combined flag, and it marks **every** class of the compilation as pre-release (Kotlin metadata `xi` 48 → 50). A compiler without the flag refuses to load such a class when it is referenced ("was compiled by a pre-release version of Kotlin"). Turning it on in app would have marked the classes of every other example. A Java class carries no Kotlin metadata, so app's compiler never loads a pre-release class.
- **Verified**: adding the module and the dependency left app's Kotlin/Java classes and KSP output byte-identical (9,095 files), the HotSwan SKIPPED list identical (104), and the resolved classpaths changed only by `project ':companionlab'` and the `kotlin-stdlib` 2.4.21 already in use. 2.4.21 rejects the block-only `-Xcompanion-blocks` ("flag is not supported by this version of the compiler"). The Kotlin blog says 2.5.0 has that flag and that only the combined flag produces pre-release binaries — when upgrading to 2.5.0, re-check; block-only code could then move back to app, while companion extensions would stay here.
- **Re-checked on Kotlin 2.5.0 (2026-12-11, DEP-CURRENCY-42)**: the module stays. 2.5.0 accepts `-Xcompanion-blocks`, whose output is not pre-release (`xi` 48), but a consumer without the flag still cannot call a block member ("the feature 'companion blocks' is experimental"), so moving blocks into app would put an experimental flag on app; companion extensions still need the combined flag, which still marks every class pre-release (`xi` 50).

### ARCH-07 — One ViewModelStoreOwner per open example (2026-12-04, AUDIT-09)
- **Decision**: `BlogExampleScreen` keeps a lifecycle 2.11 `ViewModelStoreProvider` and `ExampleCaseUI` composes each example under `rememberViewModelStoreOwner(exampleType, provider)`. Examples keep calling `koinViewModel()` / `viewModel()` as before; only the store they land in changes. The host clears the key when the example closes (`clearKey`, skipped while `isChangingConfigurations`).
- **Why**: every example ViewModel used to live in the `BlogExampleActivity` store, so `onCleared` only ran when the activity finished. Closing an example left its loops, service bindings and listeners running under the list (measured on the Pixel 8 API 36 emulator: the Multi-Process example's `:remote` service stayed bound after closing; now the binding is gone and the process drops to cached-empty, while a dark-mode recreation keeps the same ViewModel). Several examples had worked around it screen by screen with `DisposableEffect`; new examples no longer need to.
- **Exception**: the Retain API example's comparison card passes the activity as `viewModelStoreOwner` on purpose, to keep showing "a ViewModel stays while its owner lives" next to `retain`.
- **Checked**: all 227 registry screens opened and closed under an example-scoped owner in a temporary instrumented audit (no crash, no empty root).
- **Amended (2026-12-30, #208)**: the owner is now created inside `SaveableStateHolder.SaveableStateProvider(exampleType)` (holder kept by `BlogExampleScreen` with `rememberSaveableStateHolder()`), and closing an example calls `removeState(key)` next to `clearKey(key)`. Before this, the example owner shared the activity's `SavedStateRegistry`; lifecycle 2.11.1's owner only installs a `SavedStateHandlesProvider` when the registry has none, and the activity's provider saves only the activity store's handles, so an example ViewModel's `SavedStateHandle` came back empty after process death. `SaveableStateProvider` gives each key its own `SavedStateRegistryOwner` (the same mechanism Nav3 entries use). Measured on the Pixel 8 API 36 emulator with the SavedState layer example: after `am kill` the example ViewModel's value was lost before and restored after; a nested owner that shares the example's registry still loses it (that card shows the pitfall); a dark-mode recreation keeps all ViewModels; closing and reopening starts fresh. A temporary audit opened and closed all 233 registry screens wrapped the same way (no crash, no empty root).

### ARCH-08 — Same confinement for full value classes (2026-12-11, #195)
- **Decision**: the Kotlin 2.5.0 full value class example lives in a second example-only module `valueclasslab` (pure Kotlin/JVM + the Java entry point `ValueClassLab`), the only module compiled with `-Xfull-value-classes`. The flag is not added to `companionlab`, so each experimental flag marks only its own example's classes.
- **Why**: the flag marks every class of the compilation as pre-release, including a data class that uses no value class (Kotlin metadata `xi` 50, measured with the standalone 2.5.0 compiler and on the device). A compiler without the flag refuses such a class with both "was compiled by a pre-release version of Kotlin" and "the feature "full value classes" is experimental", so the reasoning of ARCH-06 applies unchanged: app sees only Java signatures with JDK types (`String`, `List`, `Class`).
- **Checked**: app's own classes stay `xi` 48 (`ValueClassLabTest`); adding the module changed the resolved app classpaths only by `project ':valueclasslab'`.

### Auxiliary decisions
- **DI-04**: the Koin registration of `ApiExampleViewModel` is now explicit via `named()` arguments (application/postApiInterface/ktorClient) instead of positional → removes the risk of argument-order mistakes.
- **CONV-04**: the UseCase invocation convention was unified from `execute()` to `operator fun invoke()`.

---

## Intentionally Kept Exceptions (educational)

Some code was **deliberately excluded** from refactoring. We make "why it was not changed" explicit.

- **`ApiExampleViewModel` ↔ `ApiExampleUseCaseViewModel`**: a **contrast pair** comparing a direct API call vs going through a UseCase (noted in KDoc). Cleaning up only one side would lose the comparison, so both are kept.
- **The `legacy/` area** (MovieViewModel/SubActivityViewModel/SubUI, etc.): intentionally preserved as learning material showing older patterns. Isolated in the `legacy` package.
- **Material 2 demo examples** (BottomSheet M2, SwipeToDismiss M2, etc.): intentionally kept to compare **side by side** with their M3 replacement examples (made explicit with `@Suppress("DEPRECATION")` + comments).

---

## Known Limitations / Deferrals

For deferred version upgrades, items planned for splitting, etc., see [`docs/KnownLimitations.md`](app/src/main/java/com/example/composesample/docs/KnownLimitations.md).
