# AGENTS.md

Field Visit Time Tracker is a single-module Android app (`:app`) written in Kotlin with Jetpack Compose. It follows a three-layer clean architecture.

## Commands

```bash
./gradlew assembleDebug              # build
./gradlew testDebugUnitTest          # JVM unit tests
./gradlew connectedDebugAndroidTest  # UI tests, needs a device or emulator
./gradlew lintDebug                  # Android lint
```

## Architecture

```
presentation ──> domain <── data
```

- **domain** defines what the app does: models, repository interfaces and use cases. It depends on neither of the other layers.
- **data** implements the domain's repository interfaces using Room, network or platform APIs.
- **presentation** holds Compose screens and ViewModels. It knows only the domain.
- **core** holds the Hilt modules that bind implementations to interfaces. It is the only package that may import from every layer.

Everything is in one Gradle module, so the compiler does not enforce these rules. Check imports yourself:

- `domain` must not import `android.*`, `androidx.*`, `data` or `presentation`. The Kotlin standard library, coroutines, `java.time` and `javax.inject` are fine.
- `presentation` must not import `data`. DAOs, entities and `*Impl` classes never reach a ViewModel or composable.
- `data` must not import `presentation`.

### Package layout

Each layer is split by feature. `visit` is only an example name here.

```
localhost/company/myapplication/
├── MainActivity.kt                  # @AndroidEntryPoint, sets theme and App()
├── <Name>Application.kt             # @HiltAndroidApp
├── core/
│   └── DI.kt                        # RepositoryModule and other app-wide modules
├── domain/
│   └── visit/
│       ├── VisitRepository.kt       # interface
│       ├── models/Visit.kt
│       └── usecases/                # only when needed, see below
├── data/
│   ├── core/database/
│   │   ├── AppDatabase.kt
│   │   └── DatabaseModule.kt        # provides the database and DAOs
│   └── visit/
│       ├── VisitRepositoryImpl.kt
│       ├── dao/VisitDao.kt
│       ├── entities/VisitEntity.kt
│       └── mappers/VisitMappers.kt
├── presentation/
│   ├── App.kt                       # NavHost with all destinations
│   ├── Routes.kt                    # @Serializable route types
│   ├── components/                  # composables shared by several screens
│   ├── utils/
│   └── screens/
│       └── visit_details/           # snake_case, one package per screen
│           ├── VisitDetailsScreen.kt
│           ├── VisitDetailsViewModel.kt
│           └── components/          # composables used only by this screen
└── ui/theme/                        # Color, Theme, Type
```

## Domain layer

- Models are immutable `data class`es or enums with no Room, serialization or UI annotations.
- A repository interface is named `<Feature>Repository`. It exposes `suspend` functions for one-off work and `Flow` for observed data, named `observe…`. It takes and returns domain models only.
- ViewModels call repositories directly by default. Add a use case only when logic combines several repositories or is shared by more than one ViewModel. Do not write use cases that just forward to a repository.
- A use case is a class named `<Verb><Noun>UseCase` with an `@Inject` constructor and a single `operator fun invoke`.

### Time

- Use `java.time` for dates, times and durations. `minSdk` is 26, so it works without desugaring.
- Save the start and end of a visit as `Instant`s in Room as soon as they happen. Android can kill the process at any time, so a visit in progress must never exist only in memory.
- Calculate elapsed time from the stored `Instant`s. Do not count it up in a ViewModel. A ticker may only trigger a recalculation for display.
- Inject `java.time.Clock` and call `clock.instant()`. Never call `Instant.now()`, `LocalDate.now()` or `System.currentTimeMillis()` directly, because tests need to control the time.
- Convert to the user's time zone only for display and for grouping by day.

## Data layer

- Room entities are separate from domain models. Name them `<Name>Entity` and convert with `toDomain()` and `toEntity()` extension functions in `mappers/`. Repository implementations do the conversion, so entities never leave `data`.
- An implementation is named `<Feature>RepositoryImpl` and has an `@Inject` constructor.
- Repository functions must be safe to call from the main thread. Room's `suspend` and `Flow` queries already are. Wrap other blocking work in `withContext` with an injected dispatcher.
- Repositories let failures reach the caller as exceptions, unless the failed step is optional, in which case log it.
- Keep Room schemas in `app/schemas` and commit them. Every schema change bumps the version and adds a migration (`AutoMigration` where possible). Do not use destructive migration.

## Presentation layer

**ViewModels**

- Name them `<Screen>ViewModel` and annotate them with `@HiltViewModel`.
- Expose one `StateFlow<<Screen>UiState>` called `uiState`, backed by a private `MutableStateFlow`. Change it with `update { it.copy(…) }`.
- Use a `data class` for the state of forms and lists. Use a `sealed` type when the screen is in exactly one of several modes, such as loading, success or error.
- Send one-off effects (snackbars, navigating after a save) as a sealed `<Screen>UiEvent` through a private `Channel(Channel.BUFFERED)`, exposed as `val events = channel.receiveAsFlow()`. Do not use a `SharedFlow`: by default it drops events while nothing is collecting, for example during a rotation. Collect `events` in one place only. Anything that must not be missed belongs in `uiState`.
- Keep the state and event types in the same file as the ViewModel.
- Launch in `viewModelScope` without hard-coding `Dispatchers.IO`.
- Catch repository exceptions here and turn them into state or an event. When catching `Exception` in a coroutine, rethrow `CancellationException`.
- Refer to user-visible text by `@StringRes` id, never as a literal.
- Read navigation arguments with `savedStateHandle.toRoute<<Screen>Route>()`.

**Screens**

- Split each screen in two. `<Screen>Screen` gets the ViewModel from `hiltViewModel()`, collects state and events, and takes navigation as callbacks. `<Screen>Content` is stateless and takes only the state and callbacks. Previews and UI tests use `<Screen>Content`.
- Collect state with `collectAsStateWithLifecycle()`, not `collectAsState()`, so that collection stops while the app is in the background.
- Only `App.kt` touches the `NavController`. Screens never receive it.
- Navigation is type-safe. Each destination has a `@Serializable` class or object named `<Screen>Route` in `presentation/Routes.kt`. Do not use string routes. Pass ids as arguments, not whole models.
- Move a composable to `presentation/components` once a second screen needs it.
- Put all user-visible text, including content descriptions, in `strings.xml`.

## Dependency injection

- Use Hilt only. Do not add another DI framework.
- Bind repositories with `@Binds @Singleton` in `RepositoryModule` in `core/DI.kt`.
- Provide `Clock` (`Clock.systemUTC()`) and the coroutine dispatchers from modules in `core/DI.kt`.
- Use `javax.inject` annotations, not `jakarta.inject`.

## Testing

New or changed logic comes with unit tests, and new or changed screens come with UI tests.

| What | Where | How |
|---|---|---|
| ViewModels, use cases, repositories | `app/src/test` | MockK for dependencies, `runTest` from `kotlinx-coroutines-test`, Turbine for `Flow`s |
| Mappers, domain logic | `app/src/test` | Plain JUnit, no mocks |
| Screens | `app/src/androidTest` | Compose UI test on `<Screen>Content` with a hand-built state |

- Mock with MockK rather than writing fakes. Mock the repository interface in ViewModel and use case tests, and the DAO in repository tests. Use `coEvery` and `coVerify` for `suspend` functions.
- Do not mock domain models, state classes or `Clock`. Construct them, using `Clock.fixed(…)` for time.
- ViewModel tests must replace the main dispatcher with `Dispatchers.setMain` and reset it afterwards. Keep that in one shared JUnit rule.
- `android.util.Log` throws in JVM tests by default. Set `testOptions.unitTests.isReturnDefaultValues = true` when adding the first test of code that logs.

## Dependencies

- Declare every version and library in `gradle/libs.versions.toml` and refer to it as `libs.…`. No inline coordinates in build files.
- Use KSP for annotation processors, not kapt.

## Adding a feature

1. Add the model and repository interface in `domain/<feature>`.
2. Add the entity, DAO, mappers and `RepositoryImpl` in `data/<feature>`. Register the entity and DAO in `AppDatabase` and `DatabaseModule`, and add the migration.
3. Bind the repository in `core/DI.kt`.
4. Add the ViewModel, `Screen` and `Content` in `presentation/screens/<screen>`, then the route in `Routes.kt` and its destination in `App.kt`.
5. Add the tests, then run the build, unit tests and lint.

## Working flow

After implementing a change, go through these steps in order:

1. **Code review.** Spawn a code review agent with a fresh context. Give it the diff and the requirements, but not your reasoning or your own opinion of the code, so that its review is unbiased. Address its findings, then review again with a new agent. Repeat until everything is resolved.
2. **Security review.** Do the same with a security review agent.
3. **Manual end-to-end test.** Unless requested otherwise, run the app on a device or emulator and go through the affected flows by hand. Fix any issues you find. If you changed anything, test again.
