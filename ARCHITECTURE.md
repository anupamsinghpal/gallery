# Smart Gallery - Architecture & Design Rules

## 📐 Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────┐
│                         PRESENTATION LAYER                           │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐ │
│  │   Gallery   │  │     Map     │  │   People    │  │   Viewer    │ │
│  │   Screen    │  │    Screen   │  │   Screen    │  │   Screen    │ │
│  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘ │
│         │                │                │                │         │
│  ┌──────▼──────┐  ┌──────▼──────┐  ┌──────▼──────┐  ┌──────▼──────┐ │
│  │  ViewModel  │  │  ViewModel  │  │  ViewModel  │  │  ViewModel  │ │
│  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘ │
└─────────┼────────────────┼────────────────┼────────────────┼────────┘
          │                │                │                │
┌─────────▼────────────────▼────────────────▼────────────────▼────────┐
│                          DOMAIN LAYER                                │
│  ┌──────────────────────────────────────────────────────────────┐   │
│  │                        USE CASES                              │   │
│  │  GetMediaItems  │  GetMediaWithLocation  │  GetFaceClusters  │   │
│  │  GetMetadata    │  GroupByLocation       │  ClusterFaces     │   │
│  └──────────────────────────────────────────────────────────────┘   │
│  ┌──────────────────────────────────────────────────────────────┐   │
│  │                     DOMAIN MODELS                             │   │
│  │  MediaItem  │  MediaMetadata  │  Person  │  FaceEmbedding    │   │
│  └──────────────────────────────────────────────────────────────┘   │
│  ┌──────────────────────────────────────────────────────────────┐   │
│  │                   REPOSITORY INTERFACES                       │   │
│  │            MediaRepository  │  FaceRepository                 │   │
│  └──────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
                                  │
┌─────────────────────────────────▼───────────────────────────────────┐
│                           DATA LAYER                                 │
│  ┌────────────────────────────────────────────────────────────────┐ │
│  │                   REPOSITORY IMPLEMENTATIONS                    │ │
│  └────────────────────────────────────────────────────────────────┘ │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────────┐ │
│  │   MediaStore    │  │      Room       │  │    ML Processor     │ │
│  │   DataSource    │  │    Database     │  │    (TFLite/ONNX)    │ │
│  └─────────────────┘  └─────────────────┘  └─────────────────────┘ │
└─────────────────────────────────────────────────────────────────────┘
                                  │
┌─────────────────────────────────▼───────────────────────────────────┐
│                         INFRASTRUCTURE                               │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────────┐ │
│  │   Hilt (DI)     │  │  Sync Manager   │  │  Settings Store     │ │
│  └─────────────────┘  └─────────────────┘  └─────────────────────┘ │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 🎯 Design Principles

### 1. **Clean Architecture**
```
Presentation → Domain ← Data
     ↓           ↓        ↓
  Compose    Pure Kotlin  Android APIs
```

- **Presentation**: Compose UI + ViewModels (Android-aware)
- **Domain**: Pure Kotlin (no Android dependencies)
- **Data**: Android APIs, Room, MediaStore

### 2. **MVVM Pattern**
```kotlin
// ViewModel exposes state
class GalleryViewModel : ViewModel() {
    val uiState: StateFlow<GalleryUiState>
    val mediaItems: Flow<PagingData<MediaItem>>
    
    fun onAction(action: GalleryAction)
}

// Screen observes state
@Composable
fun GalleryScreen(viewModel: GalleryViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    // Render based on state
}
```

### 3. **Unidirectional Data Flow (UDF)**
```
User Action → ViewModel → Repository → DataSource
                  ↓
              Update State
                  ↓
              UI Re-renders
```

---

## 📦 Package Structure

```
com.smartgallery/
├── app/
│   └── SmartGalleryApp.kt              # Application + Coil config
│
├── data/
│   ├── local/
│   │   ├── db/
│   │   │   ├── SmartGalleryDatabase.kt
│   │   │   ├── converter/
│   │   │   ├── dao/
│   │   │   └── entity/
│   │   └── mediastore/
│   │       └── MediaStoreDataSource.kt
│   └── repository/
│       ├── MediaRepositoryImpl.kt
│       └── FaceRepositoryImpl.kt
│
├── di/
│   ├── AppModule.kt                    # ContentResolver, Dispatchers
│   ├── DatabaseModule.kt               # Room database
│   ├── RepositoryModule.kt             # Repository bindings
│   └── MLModule.kt                     # ML providers
│
├── domain/
│   ├── model/
│   │   ├── MediaItem.kt
│   │   ├── MediaMetadata.kt
│   │   ├── LocationGroup.kt
│   │   └── Person.kt
│   ├── repository/
│   │   ├── MediaRepository.kt
│   │   └── FaceRepository.kt
│   └── usecase/
│       ├── media/
│       ├── location/
│       └── face/
│
├── ml/
│   ├── MLProcessor.kt                  # Core interfaces (FaceProcessor, etc)
│   ├── FakeMLImplementations.kt        # FakeFaceDetector, FakeFaceEmbedder
│   ├── PlaceholderMLProvider.kt        # ML provider binding
│   └── FaceClusterManager.kt           # Centroid clustering + review logic
│
├── presentation/
│   ├── MainActivity.kt
│   ├── navigation/
│   │   └── NavGraph.kt
│   ├── components/                     # Shared UI components
│   ├── theme/
│   ├── gallery/
│   ├── viewer/
│   ├── map/
│   ├── people/
│   └── settings/
│
├── sync/
│   ├── SyncManager.kt
│   └── SyncSettings.kt
│
└── util/
    └── Extensions.kt
```

---

## 📏 Coding Rules

### 1. **Naming Conventions**

| Type | Convention | Example |
|------|------------|---------|
| Package | lowercase | `com.smartgallery.presentation.gallery` |
| Class | PascalCase | `GalleryViewModel` |
| Function | camelCase | `getMediaItems()` |
| Constant | SCREAMING_SNAKE | `PAGE_SIZE = 50` |
| Composable | PascalCase | `GalleryScreen()` |
| State | camelCase + State suffix | `galleryUiState` |
| Flow | camelCase + Flow suffix | `mediaItemsFlow` |
| Entity | PascalCase + Entity suffix | `MediaCacheEntity` |
| DAO | PascalCase + Dao suffix | `MediaCacheDao` |

### 2. **File Organization**

```kotlin
// 1. Package declaration
package com.smartgallery.presentation.gallery

// 2. Imports (sorted, no wildcards)
import androidx.compose...
import com.smartgallery...
import javax.inject...

// 3. Public API first
@Composable
fun GalleryScreen(...) { }

// 4. Private helpers last
@Composable
private fun MediaGridItem(...) { }

private fun formatDate(...): String { }
```

### 3. **Compose Guidelines**

```kotlin
// ✅ Good: State hoisting
@Composable
fun MediaItem(
    item: MediaItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
)

// ❌ Bad: Internal state management
@Composable
fun MediaItem(item: MediaItem) {
    var isSelected by remember { mutableStateOf(false) }
}

// ✅ Good: Explicit parameter naming
MediaItem(
    item = media,
    isSelected = selected,
    onClick = { viewModel.select(media) },
    onLongClick = { viewModel.toggleSelection() },
)

// ❌ Bad: Positional parameters
MediaItem(media, selected, { viewModel.select(media) }, { })
```

### 4. **ViewModel Rules**

```kotlin
@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val getMediaItemsUseCase: GetMediaItemsUseCase,
) : ViewModel() {

    // Private mutable state
    private val _uiState = MutableStateFlow(GalleryUiState())
    
    // Public immutable state
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()
    
    // Reactive flows
    val mediaItems: Flow<PagingData<MediaItem>> = ...
    
    // Actions (public)
    fun setFilter(filter: MediaType) { }
    
    // Internal operations (private)
    private fun loadData() { }
}
```

### 5. **Repository Pattern**

```kotlin
// Domain layer - interface
interface MediaRepository {
    fun getMediaItems(): Flow<PagingData<MediaItem>>
    suspend fun getMediaItem(id: Long): MediaItem?
}

// Data layer - implementation
class MediaRepositoryImpl @Inject constructor(
    private val mediaStoreDataSource: MediaStoreDataSource,
) : MediaRepository {
    override fun getMediaItems() = ...
}

// DI binding
@Module
abstract class RepositoryModule {
    @Binds
    abstract fun bindMediaRepository(impl: MediaRepositoryImpl): MediaRepository
}
```

### 6. **Use Case Pattern**

```kotlin
// Single responsibility
class GetMediaItemsUseCase @Inject constructor(
    private val repository: MediaRepository,
) {
    operator fun invoke(
        mediaType: MediaType = MediaType.ALL,
    ): Flow<PagingData<MediaItem>> {
        return repository.getMediaItems(mediaType)
    }
}

// Usage in ViewModel
class GalleryViewModel @Inject constructor(
    private val getMediaItemsUseCase: GetMediaItemsUseCase,
) {
    val mediaItems = getMediaItemsUseCase(MediaType.ALL)
}
```

---

## 🗄️ Database Schema

### Tables

```sql
-- Media cache for faster queries
CREATE TABLE media_cache (
    id INTEGER PRIMARY KEY,
    uri TEXT NOT NULL,
    display_name TEXT NOT NULL,
    mime_type TEXT NOT NULL,
    date_added TEXT NOT NULL,
    date_taken TEXT,
    size INTEGER NOT NULL,
    width INTEGER NOT NULL,
    height INTEGER NOT NULL,
    latitude REAL,
    longitude REAL,
    bucket_id INTEGER,
    cached_at TEXT NOT NULL
);

-- Face embeddings (128/512-dimensional vectors)
CREATE TABLE face_embeddings (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    media_id INTEGER NOT NULL,
    embedding BLOB NOT NULL,      -- FloatArray stored as blob
    bounding_box TEXT NOT NULL,   -- "x,y,width,height" format
    confidence REAL NOT NULL,
    person_id INTEGER,
    is_blurry INTEGER DEFAULT 0,
    blur_score REAL,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL,
    FOREIGN KEY (person_id) REFERENCES persons(id) ON DELETE SET NULL
);

-- Person clusters (centroids)
CREATE TABLE persons (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT,
    centroid_embedding BLOB NOT NULL,  -- Cluster centroid vector
    face_count INTEGER DEFAULT 0,
    representative_face_id INTEGER,
    confidence_threshold REAL DEFAULT 0.6,
    is_hidden INTEGER DEFAULT 0,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

-- Face review items (uncertain matches)
CREATE TABLE face_review_items (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    face_id INTEGER NOT NULL UNIQUE,
    media_id INTEGER NOT NULL,
    suggested_person_id INTEGER NOT NULL,
    similarity_score REAL NOT NULL,
    status TEXT DEFAULT 'PENDING',  -- PENDING, CONFIRMED, REJECTED, SKIPPED
    face_crop_uri TEXT,
    bounding_box TEXT NOT NULL,
    created_at TEXT NOT NULL,
    reviewed_at TEXT,
    FOREIGN KEY (face_id) REFERENCES face_embeddings(id) ON DELETE CASCADE,
    FOREIGN KEY (suggested_person_id) REFERENCES persons(id) ON DELETE CASCADE
);

-- Face clustering feedback (for threshold tuning)
CREATE TABLE face_cluster_feedback (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    face_id INTEGER NOT NULL,
    person_id INTEGER NOT NULL,
    suggested_person_id INTEGER,
    action TEXT NOT NULL,           -- CONFIRM, REJECT, REASSIGN
    similarity_score REAL,
    created_at TEXT NOT NULL,
    synced INTEGER DEFAULT 0
);

-- Sync queue for future server
CREATE TABLE sync_queue (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sync_type TEXT NOT NULL,
    payload TEXT NOT NULL,
    status TEXT DEFAULT 'PENDING',
    retry_count INTEGER DEFAULT 0,
    created_at TEXT NOT NULL
);
```

---

## 🧭 Navigation Structure

```
MainActivity
└── SmartGalleryNavHost
    ├── MainScreen (BottomNavigation)
    │   ├── Gallery Tab → GalleryScreen
    │   ├── Map Tab → MapScreen
    │   └── People Tab → PeopleScreen
    │
    ├── ViewerScreen (fullscreen, no bottom nav)
    └── SettingsScreen
```

---

## 🎨 Theming

```kotlin
// Color palette
Primary = #00897B (Teal)
Secondary = #FFB300 (Amber)
Surface = #121212 (Dark)
Error = #CF6679

// Typography scale
DisplayLarge  - 57sp Bold
HeadlineMedium - 28sp SemiBold
TitleMedium   - 16sp Medium
BodyMedium    - 14sp Normal
LabelSmall    - 11sp Medium
```

---

## 🤖 ML Architecture (People Tab + AI Insights)

### Pluggable ML Abstraction

The ML system uses interfaces to allow swapping between backends:

```
┌─────────────────────────────────────────────────────────────────┐
│                     ML MODEL PROVIDER                           │
│  ┌─────────────────────┐    ┌─────────────────────┐            │
│  │    FaceDetector     │    │    FaceEmbedder     │            │
│  │   (Interface)       │    │    (Interface)      │            │
│  └──────────┬──────────┘    └──────────┬──────────┘            │
│             │                          │                        │
│  ┌──────────▼──────────┐    ┌──────────▼──────────┐            │
│  │  FakeFaceDetector   │    │  FakeFaceEmbedder   │ ◄── Current│
│  │  (Testing/Dev)      │    │  (Testing/Dev)      │            │
│  └─────────────────────┘    └─────────────────────┘            │
│  ┌─────────────────────┐    ┌─────────────────────┐            │
│  │ TFLiteFaceDetector  │    │ TFLiteFaceEmbedder  │ ◄── Future │
│  │  (BlazeFace)        │    │  (FaceNet/ArcFace)  │            │
│  └─────────────────────┘    └─────────────────────┘            │
│  ┌─────────────────────┐    ┌─────────────────────┐            │
│  │  OnnxFaceDetector   │    │  OnnxFaceEmbedder   │ ◄── Future │
│  │  (RetinaFace)       │    │  (ArcFace)          │            │
│  └─────────────────────┘    └─────────────────────┘            │
│                                                                  │
│  ┌─────────────────────┐    ┌──────────────────────┐           │
│  │   AgeEstimator      │    │  EmotionRecognizer   │           │
│  │    (Interface)      │    │     (Interface)      │           │
│  └──────────┬──────────┘    └──────────┬───────────┘           │
│             │                          │                        │
│  ┌──────────▼──────────┐    ┌──────────▼──────────┐            │
│  │  FakeAgeEstimator   │    │FakeEmotionRecognizer│ ◄── Current│
│  │  (Testing/Dev)      │    │   (Testing/Dev)     │            │
│  └─────────────────────┘    └─────────────────────┘            │
│  ┌─────────────────────┐    ┌─────────────────────┐            │
│  │  TFLiteAgeEstimator │    │TFLiteEmotionRecog.  │ ◄── Future │
│  │  (DEX/IMDB-WIKI)    │    │   (FER2013)         │            │
│  └─────────────────────┘    └─────────────────────┘            │
└─────────────────────────────────────────────────────────────────┘
```

### Key Interfaces

```kotlin
// Face Detection
interface FaceDetector {
    suspend fun detectFaces(bitmap: Bitmap): List<DetectedFaceResult>
    fun isReady(): Boolean
    fun release()
}

// Face Embedding
interface FaceEmbedder {
    suspend fun embed(faceBitmap: Bitmap): FloatArray?  // 128 or 512 dim
    fun getEmbeddingDimension(): Int
    fun isReady(): Boolean
    fun release()
}
```

### Centroid-Based Clustering

```
Face Processing Flow:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

1. DETECTION
   Image → FaceDetector → List<BoundingBox, Confidence>

2. EMBEDDING  
   FaceCrop → FaceEmbedder → FloatArray[128/512]

3. MATCHING
   Embedding → CosineSimilarity(centroid) → Similarity Score

4. DECISION
   ┌─────────────────────────────────────────────────────────────┐
   │  Score >= threshold        → Auto-assign to cluster        │
   │  threshold-0.15 <= Score   → Create REVIEW ITEM (uncertain)│
   │  Score < threshold-0.15    → Leave unclustered / New person│
   └─────────────────────────────────────────────────────────────┘

5. FEEDBACK LOOP
   User Confirm/Reject → Update centroid + Adjust threshold
```

### Clustering Algorithm

```kotlin
// Centroid update (weighted average + L2 norm)
fun updateCentroid(personId: Long) {
    val faces = getFacesForPerson(personId)
    val centroid = average(faces.map { it.embedding })
    val normalized = l2Normalize(centroid)
    saveCentroid(personId, normalized)
}

// Threshold adjustment
fun adjustThreshold(personId: Long, wasCorrect: Boolean) {
    val adjustment = if (wasCorrect) -0.02f else +0.03f
    val newThreshold = (currentThreshold + adjustment)
        .coerceIn(0.4f, 0.85f)
    saveThreshold(personId, newThreshold)
}
```

### Review System

| Status    | Description                                    |
|-----------|------------------------------------------------|
| PENDING   | Face needs user review                         |
| CONFIRMED | User confirmed suggested assignment            |
| REJECTED  | User rejected suggestion (stays unclustered)   |
| SKIPPED   | User skipped (review later)                    |

### Switching ML Backend

To switch from FAKE to TFLite:

```kotlin
// 1. Create TFLite implementations
class TFLiteFaceDetector : FaceDetector { ... }
class TFLiteFaceEmbedder : FaceEmbedder { ... }

// 2. Update MLModule.kt bindings
@Module
abstract class MLModule {
    @Binds
    abstract fun bindFaceDetector(impl: TFLiteFaceDetector): FaceDetector
    
    @Binds
    abstract fun bindFaceEmbedder(impl: TFLiteFaceEmbedder): FaceEmbedder
}
```

---

## 🔒 Privacy Rules

1. **All data stays on device by default**
2. **No network calls without explicit opt-in**
3. **Sync features are OFF by default**
4. **Never upload raw photos**
5. **Only upload anonymized data (embeddings, feedback)**
6. **Encrypt sensitive data (AES-GCM)**

---

## 📱 Performance Guidelines

1. **Paging**: Use Paging 3 for large lists (50 items/page)
2. **Image Loading**: Coil with 300px thumbnails
3. **Lazy Loading**: LazyVerticalGrid for grids
4. **Caching**: Room for metadata, memory cache for ML
5. **Background**: Coroutines on IO dispatcher
6. **Memory**: Limit media list to 1000 items in viewer

---

## 🎯 Age & Emotion Prediction with Calibration

### Age Estimation

**Model Architecture (Future TFLite)**:
- Input: 224x224 RGB face crop
- Output: Single float (age in years)
- Suggested models: DEX, IMDB-WIKI, UTKFace trained
- Expected accuracy: ±5 years before calibration

**Calibration Strategy - Simple Offset**:
```kotlin
// Compute user-specific bias
userBias = AVG(correctedAge - predictedAge) across all corrections

// Apply at inference
calibratedAge = predictedAge + userBias
```

**Implementation**:
- User corrections stored in `age_predictions` table
- `CalibrationManager.getAgeCalibrationOffset()` queries average bias
- `CalibratedAgeEstimator` wrapper applies offset transparently
- No model retraining - statistical adjustment only

### Emotion Recognition

**Model Architecture (Future TFLite)**:
- Input: 48x48 grayscale or 224x224 RGB face crop
- Output: 7-class softmax (Happy, Sad, Angry, Surprised, Neutral, Fear, Disgust)
- Suggested models: FER2013, AffectNet trained

**Calibration Strategy - Confusion Matrix**:
```kotlin
// Build confusion matrix from user corrections
P(true | predicted) = count(pred, true) / count(pred)

// Apply Bayesian adjustment
adjustedConfidence = confidence * P(true | predicted)
```

**Important: NO TRAINING** - Only statistical adjustments based on user feedback.

---

## 🧪 Testing Strategy

```
Unit Tests (domain/)
├── Use cases
├── Business logic
└── Utilities

Integration Tests (data/)
├── Repository implementations
├── Room DAOs
└── MediaStore queries

UI Tests (presentation/)
├── Screen composables
├── Navigation flows
└── Gesture interactions
```

---

## 📋 Feature Flags

Follow the naming convention: `{scope}_{feature}_{descriptor}`

Examples:
- `gallery_grid_adaptive`
- `map_clustering_enabled`
- `people_face_detection`
- `sync_feedback_upload`
- `ml_age_estimation_beta`

---

## 🔄 Git Workflow

```
main
├── develop
│   ├── feature/gallery-grid
│   ├── feature/map-mode
│   └── feature/face-clustering
└── release/1.0.0
```

Commit format: `type(scope): description`
- `feat(gallery): add adaptive grid`
- `fix(viewer): correct zoom gesture`
- `refactor(data): optimize MediaStore query`

---

## 📚 Dependencies

| Category | Library | Version |
|----------|---------|---------|
| UI | Jetpack Compose | BOM 2024.12 |
| DI | Hilt | 2.53.1 |
| DB | Room | 2.6.1 |
| Paging | Paging 3 | 3.3.5 |
| Images | Coil | 2.7.0 |
| Video | Media3 ExoPlayer | 1.5.0 |
| Maps | Google Maps Compose | 6.2.1 |
| ML | TensorFlow Lite | 2.16.1 |

---

*Last Updated: January 2, 2026*

