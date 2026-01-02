# Smart Gallery

A production-grade Android gallery app with AI-powered features, built with Kotlin and Jetpack Compose.

## Documentation

| Document | Description |
|----------|-------------|
| [README.md](README.md) | Project overview, setup instructions, feature list |
| [ARCHITECTURE.md](ARCHITECTURE.md) | System architecture, design patterns, data flow |
| [CODING_STANDARDS.md](CODING_STANDARDS.md) | Kotlin/Compose patterns, Room conventions, ML guidelines |
| [.cursor/rules/](.cursor/rules/) | AI assistant rules (directory-based) |

### Cursor Rules (`.cursor/rules/`)

| Rule File | Scope | Description |
|-----------|-------|-------------|
| `project-overview.mdc` | Always | Project context and tech stack |
| `architecture.mdc` | `**/*.kt` | Clean Architecture layers and MVVM |
| `kotlin-compose.mdc` | `**/*.kt` | Kotlin/Compose conventions |
| `room-database.mdc` | `**/db/**/*.kt` | Room entity/DAO patterns |
| `ml-module.mdc` | `**/ml/**/*.kt` | ML interfaces and clustering |
| `mediastore.mdc` | `**/data/**/*.kt` | MediaStore API patterns |
| `ui-patterns.mdc` | `**/presentation/**/*.kt` | UI/UX guidelines |
| `hilt-di.mdc` | `**/di/**/*.kt` | Dependency injection |
| `privacy.mdc` | `**/*.kt` | Privacy-first principles |
| `best-practices.mdc` | `**/*.kt` | Common pitfalls and DO's/DON'Ts |
| `testing.mdc` | `**/test/**/*.kt` | Testing patterns |

## Features

### Iteration 1 ✅
- **Gallery Grid View**: Browse photos and videos from device storage
- **Media Viewer**: Full-screen image/video viewing with pinch-to-zoom
- **Swipe Navigation**: Horizontal swipe between media items (HorizontalPager)
- **Metadata Bottom Sheet**: Swipe up to view EXIF data and file information
  - File name, size, dimensions
  - Date taken
  - Camera model, ISO, exposure, aperture, focal length
  - GPS coordinates (when available)
  - Copy metadata to clipboard
- **Video Playback**: Integrated ExoPlayer for video content
- **Filter Chips**: Quick filter by All/Photos/Videos
- **Selection Mode**: Long-press to select multiple items

### Iteration 2 (Current) ✅
- **Bottom Navigation**: Gallery, Albums, Map, People tabs
- **Albums Tab**: 
  - Grid view of all albums/folders
  - Album cover shows the last added photo
  - Item count per album
  - Tap album to view contents
  - Grid view of album contents with media thumbnails
- **Map Mode**: 
  - Google Maps integration
  - Photos grouped by location (150m threshold)
  - Geohash-based clustering
  - Draggable bottom sheet with location cards
  - 3 thumbnails + "+N" per group
  - Pan map → updates visible photos
  - Tap group → centers map + shows all photos
  - Slide down → full-screen map

### Iteration 3 (Planned)
- **Moments**: Smart time-based grouping (2-hour windows)

### Iteration 4 ✅
- **People Tab**: Complete face detection and clustering architecture
  - Face detection (FakeFaceDetector → TFLite ready)
  - Face embedding (FakeFaceEmbedder → FaceNet/ArcFace ready)
  - Centroid-based clustering with cosine similarity
  - Per-person confidence thresholds
- **Review System**: UI for uncertain matches
  - Confirm / Reject / Create New Person actions
  - Similarity score display with confidence indicator
  - Automatic threshold adjustment based on feedback
- **Face Scanning**: Scans images, detects faces, extracts embeddings, clusters
- **Pluggable ML**: Interfaces ready for TFLite/ONNX swap

### Iteration 5 (Current) ✅
- **AI Features - Age & Emotion Recognition**:
  - Age Estimator with calibration (per-user offset adjustment)
  - Emotion Recognizer with calibration (confusion matrix adjustment)
  - FakeAgeEstimator + FakeEmotionRecognizer (TFLite ready)
  - Prediction storage in Room with user corrections
  - Calibration Manager:
    - Age: Simple bias offset (avg correction)
    - Emotion: Bayesian confusion matrix adjustment
  - UI: Prediction chips in metadata sheet
    - Age chip with predicted value
    - Emotion chip with predicted value
    - "Correct" buttons for user feedback
  - No training - only statistical calibration based on feedback

### Iteration 5 (Current) ✅
- **AI Features - Age & Emotion Recognition**:
  - Age Estimator with calibration (per-user offset adjustment)
  - Emotion Recognizer with calibration (confusion matrix adjustment)
  - FakeAgeEstimator + FakeEmotionRecognizer (TFLite ready)
  - Prediction storage in Room with user corrections
  - Calibration Manager:
    - Age: Simple bias offset (avg correction)
    - Emotion: Bayesian confusion matrix adjustment
  - UI: Prediction chips in metadata sheet
    - Age chip with predicted value
    - Emotion chip with predicted value
    - "Correct" buttons for user feedback
  - No training - only statistical calibration based on feedback

### Future Iterations (Planned)
- **Iteration 6**: Settings, privacy controls, and server sync stubs

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3
- **Architecture**: Clean Architecture + MVVM
- **DI**: Hilt
- **Database**: Room
- **Async**: Coroutines + Flow
- **Paging**: Paging 3
- **Image Loading**: Coil
- **Video**: Media3 ExoPlayer
- **Maps**: Google Maps Compose (Iteration 2)
- **ML**: TensorFlow Lite (Iteration 4+)

## Project Structure

```
app/src/main/java/com/smartgallery/
├── app/
│   └── SmartGalleryApp.kt          # Application class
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
│       └── MediaRepositoryImpl.kt
├── di/
│   ├── AppModule.kt
│   ├── DatabaseModule.kt
│   ├── MLModule.kt
│   └── RepositoryModule.kt
├── domain/
│   ├── model/
│   │   └── MediaItem.kt
│   ├── repository/
│   │   └── MediaRepository.kt
│   └── usecase/
│       ├── GetMediaItemsUseCase.kt
│       └── GetMediaMetadataUseCase.kt
├── ml/
│   ├── MLProcessor.kt              # ML interfaces (FaceDetector, FaceEmbedder, etc)
│   ├── FakeMLImplementations.kt    # Fake detector/embedder for testing
│   ├── PlaceholderMLProvider.kt    # ML provider binding
│   └── FaceClusterManager.kt       # Centroid clustering + review logic
├── presentation/
│   ├── MainActivity.kt
│   ├── gallery/
│   │   ├── GalleryScreen.kt
│   │   └── GalleryViewModel.kt
│   ├── viewer/
│   │   ├── ViewerScreen.kt
│   │   └── ViewerViewModel.kt
│   ├── navigation/
│   │   └── NavGraph.kt
│   └── theme/
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
├── sync/
│   ├── SyncManager.kt              # Server sync stubs
│   └── SyncSettings.kt             # Privacy preferences
└── util/
    └── Extensions.kt
```

## Database Schema

### Core Tables
| Table | Description |
|-------|-------------|
| `media_cache` | Cached media metadata for faster queries |
| `face_embeddings` | Face embeddings (128/512-dim vectors) with bounding boxes |
| `persons` | Person clusters with centroid embeddings and thresholds |
| `face_review_items` | Uncertain matches pending user review |
| `face_cluster_feedback` | User feedback for threshold tuning |
| `age_predictions` | Age estimates with corrections |
| `emotion_predictions` | Emotion recognition with corrections |
| `sync_queue` | Pending server sync operations |

## Setup & Run Instructions

### Prerequisites
- Android Studio Ladybug (2024.2.1) or later
- JDK 17
- Android SDK 35
- Android device/emulator with API 26+

### Steps

1. **Clone the repository**
   ```bash
   cd /Users/anupamsinghpal/src/gallery
   ```

2. **Copy local.properties**
   ```bash
   cp local.properties.example local.properties
   # Edit local.properties and set your sdk.dir
   ```

3. **Open in Android Studio**
   - Open Android Studio
   - Select "Open" and navigate to the project directory
   - Wait for Gradle sync to complete

4. **Run the app**
   - Connect an Android device or start an emulator
   - Click "Run" (▶) or press Shift+F10
   - Grant storage permissions when prompted

### Build from Command Line
```bash
# Debug build
./gradlew assembleDebug

# Install on connected device
./gradlew installDebug

# Run tests
./gradlew test
```

## Permissions

The app requires these permissions:
- `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` (Android 13+)
- `READ_EXTERNAL_STORAGE` (Android 12 and below)
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` (for map features)
- `INTERNET` (for future sync features)

## Privacy & Security

### Current (Device-Only Mode)
- All data stays on device
- No network calls
- No data collection

### Future (Optional Server Sync)
- **Disabled by default**
- Opt-in per feature
- Never uploads raw photos
- Only uploads:
  - Hashed/encrypted embeddings
  - Anonymized feedback signals
  - Aggregated statistics
- All uploads can be encrypted (AES-GCM)

## Next Iteration Checklist

### Iteration 2: Map Features
- [ ] Add Google Maps API key
- [ ] Implement MapScreen with Compose
- [ ] Create location-based photo grouping
- [ ] Add cluster markers for dense areas
- [ ] Implement bounds-based filtering
- [ ] Add draggable bottom sheet for photo strip
- [ ] Handle zoom level transitions (grid → clusters)

### Iteration 3: Moments
- [ ] Implement date-based grouping algorithm
- [ ] Create MomentsScreen with grouped display
- [ ] Add time proximity detection
- [ ] Design moment cards UI
- [ ] Add header with date and item count

### Iteration 4: People ✅
- [x] Create FaceDetector and FaceEmbedder interfaces
- [x] Implement FakeFaceDetector + FakeFaceEmbedder (for testing)
- [x] Define switch points for TFLite/ONNX backends
- [x] Create face_review_items table for uncertain matches
- [x] Implement centroid-based clustering in FaceClusterManager
- [x] Build Review UI with Confirm/Reject/New Person actions
- [x] Update person centroids on user feedback
- [x] Implement per-person threshold adjustment
- [ ] **Future**: Integrate real TFLite face detection model
- [ ] **Future**: Integrate real TFLite face embedding model
- [ ] Add person naming feature
- [ ] Implement face merge/split functionality

### Iteration 5: AI Features
- [ ] Integrate age estimation model
- [ ] Integrate emotion recognition model
- [ ] Add calibration UI for corrections
- [ ] Implement feedback storage
- [ ] Create AI insights view

### Iteration 6: Settings & Polish
- [ ] Create comprehensive SettingsScreen
- [ ] Implement sync consent flow
- [ ] Add sync status indicators
- [ ] Performance optimization pass
- [ ] Add onboarding flow
- [ ] Implement deep links

## License

Copyright © 2026. All rights reserved.

