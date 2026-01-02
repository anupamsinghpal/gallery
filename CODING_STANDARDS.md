# Smart Gallery Coding Standards

## Quick Reference

### Architecture at a Glance
```
┌─────────────────────────────────────────────────────────────┐
│                      PRESENTATION                            │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │   Screen    │  │  ViewModel  │  │   State     │         │
│  │ (Composable)│◄─│  (Hilt)     │◄─│ (StateFlow) │         │
│  └─────────────┘  └──────┬──────┘  └─────────────┘         │
└──────────────────────────┼──────────────────────────────────┘
                           │ Uses
┌──────────────────────────▼──────────────────────────────────┐
│                        DOMAIN                                │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │  Use Case   │  │   Model     │  │ Repository  │         │
│  │  (Optional) │  │ (Data Class)│  │ (Interface) │         │
│  └─────────────┘  └─────────────┘  └─────────────┘         │
└──────────────────────────┬──────────────────────────────────┘
                           │ Implements
┌──────────────────────────▼──────────────────────────────────┐
│                         DATA                                 │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │ Repository  │  │    Room     │  │ MediaStore  │         │
│  │   Impl      │──│   (DAO)     │  │ DataSource  │         │
│  └─────────────┘  └─────────────┘  └─────────────┘         │
└─────────────────────────────────────────────────────────────┘
```

---

## Kotlin Style Guide

### Imports
```kotlin
// ✅ GOOD: Organized imports
import android.graphics.Bitmap
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import com.smartgallery.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

// ❌ BAD: Wildcard imports mixed randomly
import android.graphics.*
import com.smartgallery.*
```

### Null Handling
```kotlin
// ✅ GOOD: Safe null handling
val displayName = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
    .takeIf { it >= 0 }
    ?.let { cursor.getString(it) }
    ?: "Unknown"

// ✅ GOOD: Elvis with meaningful default
val latitude = mediaItem.latitude ?: return null

// ❌ BAD: Force unwrap
val name = item!!.name

// ❌ BAD: Swallowing nulls silently
val data = cursor.getString(index) // might be null!
```

### Extension Functions
```kotlin
// ✅ GOOD: Focused, single-purpose extension
fun MediaItem.hasLocation(): Boolean = 
    latitude != null && longitude != null

// ✅ GOOD: Utility extension with clear naming
fun FloatArray.toByteArray(): ByteArray {
    val buffer = ByteBuffer.allocate(size * 4)
    buffer.asFloatBuffer().put(this)
    return buffer.array()
}

// ❌ BAD: Overly broad extension
fun Any.doSomething() { ... }
```

### Sealed Classes for State
```kotlin
// ✅ GOOD: Sealed class for UI state
sealed class GalleryUiState {
    object Loading : GalleryUiState()
    data class Success(val items: List<MediaItem>) : GalleryUiState()
    data class Error(val message: String) : GalleryUiState()
}

// ✅ GOOD: Exhaustive when
when (state) {
    is GalleryUiState.Loading -> LoadingIndicator()
    is GalleryUiState.Success -> GalleryGrid(state.items)
    is GalleryUiState.Error -> ErrorMessage(state.message)
}
```

---

## Jetpack Compose Patterns

### State Hoisting
```kotlin
// ✅ GOOD: State hoisted to caller
@Composable
fun MediaThumbnail(
    item: MediaItem,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Stateless composable
}

// ✅ GOOD: State managed in parent
@Composable
fun GalleryScreen(viewModel: GalleryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    var selectedId by remember { mutableStateOf<Long?>(null) }
    
    LazyVerticalGrid(...) {
        items(state.items) { item ->
            MediaThumbnail(
                item = item,
                isSelected = item.id == selectedId,
                onSelect = { selectedId = item.id }
            )
        }
    }
}

// ❌ BAD: State buried inside child
@Composable
fun MediaThumbnail(item: MediaItem) {
    var isSelected by remember { mutableStateOf(false) } // Hard to manage!
}
```

### Remember and Keys
```kotlin
// ✅ GOOD: Proper key for remember
val formattedDate = remember(item.dateTaken) {
    dateFormatter.format(item.dateTaken)
}

// ✅ GOOD: derivedStateOf for computed values
val hasSelection by remember {
    derivedStateOf { selectedItems.isNotEmpty() }
}

// ❌ BAD: Remember without key (stale data)
val formattedDate = remember {
    dateFormatter.format(item.dateTaken) // Won't update when item changes!
}
```

### LaunchedEffect
```kotlin
// ✅ GOOD: Side effect with proper key
LaunchedEffect(mediaId) {
    viewModel.loadMetadata(mediaId)
}

// ✅ GOOD: One-time effect
LaunchedEffect(Unit) {
    viewModel.initialize()
}

// ❌ BAD: Effect that re-runs unnecessarily
LaunchedEffect(state) { // Runs on every state change!
    analyticsTracker.logView()
}
```

### Modifier Order
```kotlin
// ✅ GOOD: Logical modifier order
Box(
    modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)          // Padding inside fill
        .clip(RoundedCornerShape(8.dp))
        .background(Color.White)
        .clickable { onClick() }
)

// ❌ BAD: Padding before size (confusing)
Box(
    modifier = Modifier
        .padding(16.dp)
        .fillMaxWidth()  // This padding won't look right
)
```

---

## Room Database Patterns

### Entity Definition
```kotlin
// ✅ GOOD: Well-defined entity
@Entity(
    tableName = "face_embeddings",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["media_uri"]),
        Index(value = ["person_id"])
    ]
)
data class FaceEmbeddingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    @ColumnInfo(name = "media_uri")
    val mediaUri: String,
    
    @ColumnInfo(name = "person_id")
    val personId: Long?,
    
    @ColumnInfo(name = "embedding_data")
    val embeddingData: ByteArray,
    
    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime = LocalDateTime.now()
) {
    // Important: Override equals/hashCode for ByteArray
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FaceEmbeddingEntity) return false
        return id == other.id && 
               mediaUri == other.mediaUri &&
               embeddingData.contentEquals(other.embeddingData)
    }
    
    override fun hashCode(): Int {
        return Objects.hash(id, mediaUri, embeddingData.contentHashCode())
    }
}
```

### DAO Methods
```kotlin
@Dao
interface FaceClusterDao {
    // ✅ GOOD: Observable query with Flow
    @Query("SELECT * FROM persons WHERE is_hidden = 0 ORDER BY name")
    fun getAllVisiblePersons(): Flow<List<PersonEntity>>
    
    // ✅ GOOD: One-shot query with suspend
    @Query("SELECT * FROM face_embeddings WHERE id = :id")
    suspend fun getFaceEmbeddingById(id: Long): FaceEmbeddingEntity?
    
    // ✅ GOOD: Column aliasing for camelCase
    @Query("""
        SELECT 
            predicted_emotion AS predictedEmotion,
            corrected_emotion AS correctedEmotion,
            COUNT(*) AS count
        FROM emotion_feedback
        GROUP BY predicted_emotion, corrected_emotion
    """)
    suspend fun getEmotionConfusionMatrix(): List<EmotionConfusionEntry>
    
    // ✅ GOOD: Transaction for multiple operations
    @Transaction
    suspend fun updatePersonWithFaces(person: PersonEntity, faceIds: List<Long>) {
        updatePerson(person)
        faceIds.forEach { setPersonForFace(it, person.id) }
    }
}
```

### Type Converters
```kotlin
class Converters {
    @TypeConverter
    fun fromFloatArray(value: FloatArray?): ByteArray? {
        return value?.let {
            ByteBuffer.allocate(it.size * 4).apply {
                asFloatBuffer().put(it)
            }.array()
        }
    }
    
    @TypeConverter
    fun toFloatArray(bytes: ByteArray?): FloatArray? {
        return bytes?.let {
            FloatArray(it.size / 4).also { arr ->
                ByteBuffer.wrap(it).asFloatBuffer().get(arr)
            }
        }
    }
    
    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): Long? =
        value?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    
    @TypeConverter
    fun toLocalDateTime(millis: Long?): LocalDateTime? =
        millis?.let {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault())
        }
}
```

---

## ViewModel Patterns

### State Management
```kotlin
@HiltViewModel
class GalleryViewModel @Inject constructor(
    private val getMediaItemsUseCase: GetMediaItemsUseCase
) : ViewModel() {
    
    // ✅ GOOD: Private mutable, public immutable
    private val _uiState = MutableStateFlow<GalleryUiState>(GalleryUiState.Loading)
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()
    
    // ✅ GOOD: Events with SharedFlow
    private val _events = MutableSharedFlow<GalleryEvent>()
    val events: SharedFlow<GalleryEvent> = _events.asSharedFlow()
    
    init {
        loadMedia()
    }
    
    fun loadMedia() {
        viewModelScope.launch {
            _uiState.value = GalleryUiState.Loading
            getMediaItemsUseCase()
                .catch { e -> _uiState.value = GalleryUiState.Error(e.message ?: "Unknown error") }
                .collect { items -> _uiState.value = GalleryUiState.Success(items) }
        }
    }
    
    fun onItemClick(item: MediaItem) {
        viewModelScope.launch {
            _events.emit(GalleryEvent.NavigateToViewer(item.id))
        }
    }
}

sealed class GalleryEvent {
    data class NavigateToViewer(val itemId: Long) : GalleryEvent()
    data class ShowError(val message: String) : GalleryEvent()
}
```

---

## ML Module Patterns

### Interface Definition
```kotlin
// ✅ GOOD: Clean interface with lifecycle methods
interface FaceDetector {
    /**
     * Detect faces in the given bitmap.
     * @param bitmap Source image (should be properly oriented)
     * @return List of detected faces with bounding boxes and confidence
     */
    suspend fun detectFaces(bitmap: Bitmap): List<DetectedFace>
    
    /** Check if the detector is initialized and ready */
    fun isReady(): Boolean
    
    /** Release resources (call when no longer needed) */
    fun release()
}

// ✅ GOOD: Data class for results
data class DetectedFace(
    val boundingBox: RectF,
    val confidence: Float,
    val blurScore: Float = 0f
)
```

### Fake Implementation
```kotlin
/**
 * FAKE IMPLEMENTATION - FOR DEVELOPMENT ONLY
 * 
 * This generates random face detections for testing UI/flow.
 * Replace with TFLiteFaceDetector for production.
 * 
 * @see TFLiteFaceDetector (future implementation)
 */
@Singleton
class FakeFaceDetector @Inject constructor() : FaceDetector {
    
    override suspend fun detectFaces(bitmap: Bitmap): List<DetectedFace> {
        // Simulate processing delay
        delay(100)
        
        // Generate 0-3 random faces
        val numFaces = Random.nextInt(0, 4)
        return List(numFaces) { index ->
            DetectedFace(
                boundingBox = generateRandomBoundingBox(bitmap.width, bitmap.height),
                confidence = Random.nextFloat() * 0.5f + 0.5f,
                blurScore = Random.nextFloat() * 0.3f
            )
        }
    }
    
    private fun generateRandomBoundingBox(width: Int, height: Int): RectF {
        val size = minOf(width, height) * (0.1f + Random.nextFloat() * 0.2f)
        val left = Random.nextFloat() * (width - size)
        val top = Random.nextFloat() * (height - size)
        return RectF(left, top, left + size, top + size)
    }
    
    override fun isReady(): Boolean = true
    override fun release() { /* No resources to release */ }
}
```

### Clustering Logic
```kotlin
class FaceClusterManager @Inject constructor(
    private val faceClusterDao: FaceClusterDao
) {
    companion object {
        const val CONFIDENT_THRESHOLD = 0.7f
        const val UNCERTAIN_LOWER = 0.5f
        const val UNCERTAIN_UPPER = 0.7f
    }
    
    /**
     * Match embedding against existing persons.
     * 
     * @return MatchResult with one of:
     *   - Confident match (similarity >= person's threshold)
     *   - Uncertain match (similarity in uncertain range)
     *   - No match (similarity too low)
     */
    suspend fun findBestMatch(embedding: FloatArray): MatchResult {
        val persons = faceClusterDao.getAllPersonsWithEmbeddings()
        
        var bestMatch: PersonEntity? = null
        var bestSimilarity = 0f
        
        for (person in persons) {
            val centroid = person.centroidEmbedding ?: continue
            val similarity = cosineSimilarity(embedding, centroid)
            
            if (similarity > bestSimilarity) {
                bestSimilarity = similarity
                bestMatch = person
            }
        }
        
        return when {
            bestMatch == null -> MatchResult.NoMatch
            bestSimilarity >= (bestMatch.confidenceThreshold ?: CONFIDENT_THRESHOLD) ->
                MatchResult.Confident(bestMatch, bestSimilarity)
            bestSimilarity >= UNCERTAIN_LOWER ->
                MatchResult.Uncertain(bestMatch, bestSimilarity)
            else -> MatchResult.NoMatch
        }
    }
    
    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        require(a.size == b.size) { "Embedding dimensions must match" }
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        return dot / (sqrt(normA) * sqrt(normB))
    }
}

sealed class MatchResult {
    data class Confident(val person: PersonEntity, val similarity: Float) : MatchResult()
    data class Uncertain(val person: PersonEntity, val similarity: Float) : MatchResult()
    object NoMatch : MatchResult()
}
```

---

## Error Handling

### Repository Level
```kotlin
class MediaRepositoryImpl @Inject constructor(
    private val mediaStoreDataSource: MediaStoreDataSource
) : MediaRepository {
    
    override fun getMediaItems(): Flow<List<MediaItem>> = flow {
        try {
            val items = mediaStoreDataSource.queryMediaItems(0, 100)
            emit(items)
        } catch (e: SecurityException) {
            // Permission denied - emit empty and let UI handle
            emit(emptyList())
            throw MediaAccessException("Permission denied", e)
        } catch (e: Exception) {
            throw MediaAccessException("Failed to load media", e)
        }
    }
}

class MediaAccessException(message: String, cause: Throwable? = null) : Exception(message, cause)
```

### ViewModel Level
```kotlin
fun loadMedia() {
    viewModelScope.launch {
        _uiState.value = GalleryUiState.Loading
        
        repository.getMediaItems()
            .catch { e ->
                val message = when (e) {
                    is MediaAccessException -> "Unable to access photos. Please grant permission."
                    is IOException -> "Error reading media. Please try again."
                    else -> "Unexpected error: ${e.localizedMessage}"
                }
                _uiState.value = GalleryUiState.Error(message)
            }
            .collect { items ->
                _uiState.value = GalleryUiState.Success(items)
            }
    }
}
```

---

## Testing Patterns

### ViewModel Test
```kotlin
@OptIn(ExperimentalCoroutinesApi::class)
class GalleryViewModelTest {
    
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()
    
    private lateinit var viewModel: GalleryViewModel
    private lateinit var fakeRepository: FakeMediaRepository
    
    @Before
    fun setup() {
        fakeRepository = FakeMediaRepository()
        viewModel = GalleryViewModel(GetMediaItemsUseCase(fakeRepository))
    }
    
    @Test
    fun `initial state is loading`() = runTest {
        assertEquals(GalleryUiState.Loading, viewModel.uiState.value)
    }
    
    @Test
    fun `loadMedia emits success with items`() = runTest {
        val items = listOf(createTestMediaItem(1), createTestMediaItem(2))
        fakeRepository.setItems(items)
        
        viewModel.loadMedia()
        advanceUntilIdle()
        
        val state = viewModel.uiState.value
        assertTrue(state is GalleryUiState.Success)
        assertEquals(2, (state as GalleryUiState.Success).items.size)
    }
}
```

### Room DAO Test
```kotlin
@RunWith(AndroidJUnit4::class)
class FaceClusterDaoTest {
    
    private lateinit var database: SmartGalleryDatabase
    private lateinit var dao: FaceClusterDao
    
    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SmartGalleryDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.faceClusterDao()
    }
    
    @After
    fun teardown() {
        database.close()
    }
    
    @Test
    fun insertAndRetrievePerson() = runBlocking {
        val person = PersonEntity(name = "Test Person")
        val id = dao.insertPerson(person)
        
        val retrieved = dao.getPersonById(id)
        assertNotNull(retrieved)
        assertEquals("Test Person", retrieved?.name)
    }
}
```

---

## Performance Guidelines

### Image Loading
```kotlin
// ✅ GOOD: Use Coil with proper sizing
AsyncImage(
    model = ImageRequest.Builder(LocalContext.current)
        .data(item.uri)
        .size(Size(thumbnailSize, thumbnailSize))
        .crossfade(true)
        .build(),
    contentDescription = item.displayName,
    modifier = Modifier.fillMaxSize()
)

// ❌ BAD: Loading full-size images for thumbnails
AsyncImage(
    model = item.uri,  // Loads full resolution!
    contentDescription = item.displayName
)
```

### List Performance
```kotlin
// ✅ GOOD: Stable keys for LazyColumn/Grid
LazyVerticalGrid(columns = GridCells.Adaptive(100.dp)) {
    items(
        items = mediaItems,
        key = { it.id }  // Stable, unique key
    ) { item ->
        MediaThumbnail(item)
    }
}

// ✅ GOOD: contentType for heterogeneous lists
items(
    items = mixedContent,
    key = { it.id },
    contentType = { it::class }  // Helps with recycling
) { item ->
    when (item) {
        is HeaderItem -> HeaderRow(item)
        is MediaItem -> MediaThumbnail(item)
    }
}
```

### Memory Management
```kotlin
// ✅ GOOD: Release ML resources
override fun onCleared() {
    super.onCleared()
    mlProvider.releaseAll()
}

// ✅ GOOD: Cancel jobs on ViewModel clear
private val processingJob = Job()
private val processingScope = CoroutineScope(Dispatchers.Default + processingJob)

override fun onCleared() {
    processingJob.cancel()
    super.onCleared()
}
```

---

## Documentation Standards

### Class Documentation
```kotlin
/**
 * Manages face clustering and person identification.
 *
 * This class handles:
 * - Storing face embeddings extracted from photos
 * - Matching new faces against existing person clusters
 * - Creating new person clusters when no match is found
 * - Processing user feedback to improve clustering accuracy
 *
 * ## Usage
 * ```kotlin
 * val result = faceClusterManager.storeFaceEmbedding(embedding, mediaUri)
 * when (result) {
 *     is ClusterResult.AssignedToPerson -> // Show person name
 *     is ClusterResult.CreatedNewPerson -> // Prompt for name
 *     is ClusterResult.PendingReview -> // Queue for user review
 * }
 * ```
 *
 * @see FaceEmbeddingEntity
 * @see PersonEntity
 * @see FaceClusterFeedbackEntity
 */
@Singleton
class FaceClusterManager @Inject constructor(...)
```

### Method Documentation
```kotlin
/**
 * Store a face embedding and attempt to match it to an existing person.
 *
 * @param embedding The 128-dimensional face embedding vector
 * @param mediaUri URI of the source media file
 * @param boundingBox Location of the face in the original image
 * @return [ClusterResult] indicating the outcome:
 *   - [ClusterResult.AssignedToPerson] if confidently matched
 *   - [ClusterResult.CreatedNewPerson] if no match found
 *   - [ClusterResult.PendingReview] if match is uncertain
 * @throws IllegalArgumentException if embedding dimensions are invalid
 */
suspend fun storeFaceEmbedding(
    embedding: FloatArray,
    mediaUri: String,
    boundingBox: RectF
): ClusterResult
```

