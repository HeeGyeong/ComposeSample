# Dependency Injection Architecture Documentation

## Table of Contents
- [Core Specifications](#core-specifications)
- [Module Specifications](#module-specifications)
- [Implementation Rules](#implementation-rules)
- [Usage Examples](#usage-examples)
- [Validation Rules](#validation-rules)
- [Testing Strategies](#testing-strategies)
- [Performance Monitoring](#performance-monitoring)

## Core Specifications

### Framework Configuration
```
DI_FRAMEWORK: Koin
SYNTAX: Koin DSL
```

## Module Specifications

### 1. Entry Point Module (`InjectModules.kt`)
```kotlin
// PATTERN: Module aggregation
val KoinModules = listOf(
    apiModule,
    viewModelModule,
    networkModule,
    ktorModule
)
```

### 2. API Module (`ApiModule.kt`)
```kotlin
// PATTERN: Retrofit configuration
COMPONENTS:
- HTTP client setup
- API interface implementations
- Interceptor configuration

// IMPLEMENTATION
single<Retrofit>(named("DomainName")) {
    Retrofit.Builder()
        .baseUrl("DomainUrl")
        .client(get())
        .addConverterFactory(get<GsonConverterFactory>())
        .build()
}

single<APIInterface>(named("InterfaceName")) {
    get<Retrofit>(named(DomainName)).create(APIInterface::class.java)
}
```

### 3. ViewModel Module (`ViewModelModule.kt`)
```kotlin
// PATTERN: ViewModel dependency provision
RULES:
- One ViewModel per declaration
- Named qualifiers for API dependencies
- SavedStateHandle via parametersOf

// IMPLEMENTATION
viewModel { 
    SampleViewModel(
        api = get(named("ApiName")),
        state = get()
    )
}
```

### 4. Network Module (`NetworkModule.kt`)
```kotlin
// PATTERN: Network utility provision
FEATURES:
- Network status monitoring
- Interceptor management
- Utility functions

// IMPLEMENTATION METHODS
Class-level: private val network: NetworkUtil by inject()
Compose-level: val network: NetworkUtil = get()
```

## Implementation Rules

### 1. Initialization
```kotlin
// REQUIRED: Application class initialization
class Application : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@Application)
            modules(communityKoinModules)
        }
    }
}
```

### 2. Dependency Injection Rules
```
NAMING_RULES:
- API dependencies: Must use named qualifier
- ViewModels: Pascal case naming

SCOPE_RULES:
- single: Global singletons
- factory: New instance per injection
- viewModel: Lifecycle-aware instances
```

### 3. Best Practices
```
REQUIRED_PRACTICES:
1. API Dependencies:
   - MUST use named qualifiers
   - MUST specify base URL
   - MUST include error handling

2. ViewModel Dependencies:
   - MUST handle SavedStateHandle when needed
   - MUST follow lifecycle awareness
   - SHOULD implement clean architecture

3. Network Utilities:
   - MUST monitor network status
   - MUST handle connection changes
   - MUST implement error handling
```

### 4. Error Handling
```
ERROR_HANDLING_RULES:
1. Network Errors:
   - Monitor via NetworkStatusLiveData
   - Handle connection timeouts
   - Implement retry logic

2. Dependency Errors:
   - Provide meaningful error messages
   - Handle circular dependencies
   - Implement fallback mechanisms
```

## Usage Examples

### 1. API Dependency
```kotlin
// PATTERN: ViewModel with API dependency
// Koin uses named() qualifier in the module — do NOT use @Named annotation
class SampleViewModel(
    private val api: ApiInterface  // injected via named() in ViewModelModule
) : ViewModel()

// ViewModelModule.kt
viewModel { SampleViewModel(api = get(named("apiName"))) }
```

### 2. Global State Usage
```kotlin
// PATTERN: Global state access
class SampleComponent {
    private val globalState: GlobalState by inject()
}
```

### 3. Network Utility
```kotlin
// PATTERN: Network utility usage
class NetworkAwareComponent {
    private val networkUtil: NetworkUtil by inject()
    private val networkViewModel: NetworkViewModel by viewModel()
}
```

## Validation Rules

1. **Dependency Declaration**
   - MUST use Koin DSL
   - MUST follow naming conventions
   - MUST specify appropriate scope

2. **Module Organization**
   - MUST separate concerns
   - MUST maintain single responsibility
   - MUST document dependencies

3. **Testing Considerations**
   - MUST allow dependency mocking
   - MUST support test configurations
   - SHOULD include unit tests

4. **Compile-time Graph Check** (Koin Compiler Plugin 1.3.0-Beta1 on `:app`, #106 — see `KoinCompilerPluginExampleUI`)
   - The build fails on a missing definition: `KOIN-D001` for a constructor parameter of `single<T>()` / `factory<T>()`
     (`org.koin.plugin.module.dsl`), `KOIN-D002` for a `get()` / `koinViewModel()` call site, `KOIN-D004` for a cycle
   - MUST hand modules to the entry point with `modules(...)` built from `listOf` / `+` — modules added with
     `loadKoinModules` count as runtime loading (63 call sites failed with D002 once a second entry point existed)
   - MUST NOT choose the module list at runtime (`modules(if (flag) a else b)`): one such entry point (`KOIN-W003`)
     switched off the D001 / D002 checks of the whole compilation unit (measured on 1.2.2 – 1.2.4 and 1.3.0-Beta1). Since 1.2.4 the
     `KOIN-W003` that reports it is shown only with `koinCompiler { userLogs = true }`, so a default build passes silently
   - Still found only at runtime: a `named()` qualifier inside a hand-written lambda, a missing `parametersOf`
   - Before raising Kotlin, check the plugin's verified Kotlin list. Outside it the plugin falls back to the nearest adapter:
     harmless for 2.4.21 on 1.2.4 (one warning per compile), but on 2.5.0 1.2.4 reported false D002s and failed the release
     compile. 1.3.0-Beta1 lists 2.3.20 – 2.5.0

## Testing Strategies

- **Mocking Dependencies**: Use libraries like MockK or Mockito to mock dependencies in unit tests.
- **Integration Tests**: Set up integration tests to verify the correct wiring of dependencies in the application context.

## Performance Monitoring

- **Startup Time**: Measure the impact of DI on app startup time using Android Profiler.
- **Memory Usage**: Monitor memory usage to ensure DI does not introduce memory leaks or excessive overhead.
