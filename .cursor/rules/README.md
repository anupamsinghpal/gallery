# Cursor Rules Summary - Smart Gallery Project

## 📋 Overview

This directory contains modern, comprehensive coding rules and architectural guidelines for the Smart Gallery Android app. These rules are designed to be consumed by AI assistants (like GitHub Copilot and Cursor) to maintain consistency and quality across the codebase.

## 🗂️ Rules Structure

### Always Applied (to all Kotlin files)

| File | Purpose | Key Topics |
|------|---------|------------|
| `project-overview.mdc` | Project context and tech stack | Architecture overview, feature list, development workflow |
| `architecture.mdc` | Clean Architecture patterns | Layer separation, MVVM, UDF, package structure |
| `kotlin-compose.mdc` | Kotlin & Compose conventions | Naming, state management, sealed interfaces, modern APIs |
| `best-practices.mdc` | Common patterns & anti-patterns | DO's and DON'Ts across all areas |
| `privacy.mdc` | Privacy-first principles | On-device processing, consent management, data classification |

### Context-Specific Rules

| File | Glob Pattern | Purpose |
|------|--------------|---------|
| `flow-reactive.mdc` | `**/*.kt` | Reactive programming with Kotlin Flow |
| `performance.mdc` | `**/*.kt` | Performance optimization techniques |
| `security.mdc` | `**/*.kt` | Security best practices |
| `room-database.mdc` | `**/db/**/*.kt` | Room entity/DAO patterns |
| `ml-module.mdc` | `**/ml/**/*.kt` | ML interfaces and clustering logic |
| `mediastore.mdc` | `**/data/**/*.kt` | MediaStore API handling |
| `ui-patterns.mdc` | `**/presentation/**/*.kt` | UI/UX patterns and components |
| `navigation.mdc` | `**/navigation/**/*.kt` | Type-safe navigation |
| `hilt-di.mdc` | `**/di/**/*.kt` | Dependency injection with Hilt |
| `testing.mdc` | `**/test/**/*.kt` | Modern testing patterns |

## 🎯 Key Principles

### 1. Clean Architecture
- **Presentation** → Domain ← **Data**
- Strict layer boundaries
- Pure Kotlin domain layer (no Android dependencies)
- Repository pattern with interfaces

### 2. Modern MVVM + UDF
```kotlin
User Action → ViewModel (StateFlow) → UI Re-renders
                  ↓
            Repository → Data Source
```
- `StateFlow` for state
- `SharedFlow` for events
- Sealed interfaces for type safety
- Single action handler

### 3. Reactive Programming
- Kotlin Flow throughout
- `stateIn` and `shareIn` for hot flows
- Proper error handling with `catch`
- Lifecycle-aware collection

### 4. Privacy First
- All data on-device by default
- ML inference locally only
- Encrypted sync with explicit opt-in
- No telemetry without consent

### 5. Type Safety
- Sealed interfaces over sealed classes
- Type-safe navigation routes
- Strong typing throughout
- Null safety best practices

## 🛠️ Modern Stack

### Core Technologies
- **Language**: Kotlin 1.9+
- **UI**: Jetpack Compose + Material 3
- **Async**: Coroutines + Flow
- **DI**: Hilt 2.48+
- **Database**: Room 2.6+ with encryption
- **Navigation**: Compose Navigation (Type-safe)

### Libraries
- **Image Loading**: Coil 3
- **Video**: Media3 ExoPlayer
- **Maps**: Google Maps Compose
- **ML**: TensorFlow Lite (pluggable)
- **Testing**: JUnit, Turbine, MockK

## 📝 Code Examples

### ViewModel Pattern
```kotlin
@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val useCase: GetMediaItemsUseCase
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    
    private val _events = MutableSharedFlow<Event>()
    val events: SharedFlow<Event> = _events.asSharedFlow()
    
    fun onAction(action: Action) { /* handle */ }
}
```

### Screen Pattern
```kotlin
@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    LaunchedEffect(Unit) {
        viewModel.events.collect { /* handle events */ }
    }
    
    GalleryContent(
        uiState = uiState,
        onAction = viewModel::onAction
    )
}
```

### Repository Pattern
```kotlin
class MediaRepositoryImpl @Inject constructor(
    private val dataSource: MediaStoreDataSource,
    private val cache: MediaCacheDao,
    @IoDispatcher private val dispatcher: CoroutineDispatcher
) : MediaRepository {
    
    override fun observeMediaItems(): Flow<List<MediaItem>> {
        return dataSource.observeChanges()
            .debounce(500)
            .mapLatest { queryMediaStore() }
            .catch { emit(emptyList()) }
            .flowOn(dispatcher)
    }
}
```

## ✅ Development Checklist

Before submitting code:
- [ ] Follows Clean Architecture (domain layer is pure Kotlin)
- [ ] Uses StateFlow/SharedFlow correctly
- [ ] Sealed interfaces for states and events
- [ ] Proper error handling
- [ ] Tests included (unit + integration)
- [ ] No hardcoded strings
- [ ] Performance optimized (stable keys, image sizing)
- [ ] Security reviewed (no PII in logs)
- [ ] Privacy compliant (on-device first)
- [ ] Type-safe navigation
- [ ] Null safety patterns

## 🧪 Testing Strategy

### Test Pyramid
```
E2E Tests (Few)         ← Critical user flows
Integration Tests (More) ← Feature interactions  
Unit Tests (Many)       ← Fast, isolated tests
```

### Key Tools
- **Turbine**: Flow testing
- **MockK**: Mocking
- **Fake implementations**: In-memory test doubles
- **Compose Test**: UI testing
- **Hilt Test**: DI in tests

## 🔐 Security & Privacy

### Security
- Encrypted SharedPreferences
- Certificate pinning
- Input validation
- ProGuard/R8 obfuscation
- No sensitive data in logs

### Privacy
- On-device ML processing
- No automatic data upload
- Granular consent controls
- Data classification and handling
- Clear privacy messaging

## 📊 Performance

### Optimization Areas
- Image sizing with Coil
- LazyGrid stable keys
- Room indexed queries
- Flow backpressure handling
- Bitmap recycling
- Manual pagination

## 🔄 Migration Notes

### From Old to Modern Patterns

| Old Pattern | Modern Pattern |
|-------------|----------------|
| `LiveData` | `StateFlow` |
| `sealed class` | `sealed interface` |
| String routes | Serializable routes |
| Manual state | `stateIn`/`shareIn` |
| Direct navigation | Navigation events |
| No keys | Stable keys |

## 📚 Learning Resources

For team members new to:
- **Clean Architecture**: Read `architecture.mdc`
- **Compose**: Read `kotlin-compose.mdc` and `ui-patterns.mdc`
- **Flow**: Read `flow-reactive.mdc`
- **Testing**: Read `testing.mdc`
- **Navigation**: Read `navigation.mdc`

## 🚀 Quick Start for New Contributors

1. Read `project-overview.mdc` for context
2. Review `architecture.mdc` for structure
3. Study relevant domain-specific rules
4. Look at existing code examples
5. Write tests first (TDD)
6. Follow the checklist above

## 📞 Support

If rules are unclear or need updates:
1. Check existing code for examples
2. Discuss with team
3. Propose rule updates via PR
4. Keep rules up-to-date with latest practices

---

**Last Updated**: January 2026  
**Maintained By**: Smart Gallery Team  
**Version**: 2.0 (Modern Architecture Edition)

