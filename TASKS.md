# Smart Gallery – Task List

Ordered from lowest → highest complexity.  
Mark completed tasks with ~~strikethrough~~ as they are finished.

---

## ✅ Already Done (This Session)
- ~~Fix swipe not working in viewer~~
- ~~Fix day/night theme not following system~~
- ~~Implement share intent from viewer~~
- ~~Implement delete confirmation in viewer~~
- ~~Create comprehensive SettingsScreen~~
- ~~Implement sync consent flow (via Settings)~~
- ~~Persist theme mode (System/Light/Dark) via DataStore~~

---

## 🔴 Remaining Tasks

### Low Complexity
- [x] ~~1. Wire up search/filter by name in People screen~~
- [x] ~~2. Implement age correction input dialog (real number picker)~~
- [x] ~~3. Implement emotion correction selection dialog (real options list)~~
- [x] ~~4. Add face crop URI for person thumbnail in PeopleViewModel~~
- [x] ~~5. Add Google Maps API key to local.properties~~

### Low–Medium Complexity
- [x] ~~6. Add sync status indicators in Settings~~ / top-bar
- [x] ~~7. Add draggable bottom sheet for photo strip on Map screen~~
- [x] ~~8. Add person naming feature (rename a person from People screen)~~
- [x] ~~9. Add time proximity detection (for Moments grouping)~~
- [x] ~~10. Add header with date and item count to gallery sections~~

### Medium Complexity
- [ ] 11. Implement date-based grouping algorithm (2-hour windows)
- [ ] 12. Create MomentsScreen with grouped display
- [ ] 13. Create location-based photo grouping logic
- [ ] 14. Implement bounds-based filtering on Map screen
- [ ] 15. Add calibration UI for age/emotion corrections
- [ ] 16. Implement feedback storage pipeline (persist corrections end-to-end)
- [ ] 17. Add onboarding flow (first-launch permissions + feature intro)
- [ ] 18. Implement deep links (open media item from external intent)

### Medium–High Complexity
- [ ] 19. Add cluster markers for dense areas on Map
- [ ] 20. Handle zoom level transitions (grid → clusters) on Map
- [ ] 21. Implement MapScreen with full Compose integration
- [ ] 22. Implement face merge/split functionality in People screen
- [ ] 23. Create AI insights view (aggregated stats per person)

### High Complexity
- [ ] 24. Integrate age estimation TFLite model (replace FakeAgeEstimator)
- [ ] 25. Integrate emotion recognition TFLite model (replace FakeEmotionRecognizer)
- [ ] 26. Performance optimization pass (profiling + Baseline Profiles)
- [ ] 27. Integrate real TFLite face detection model (replace FakeFaceDetector)
- [ ] 28. Integrate real TFLite face embedding model (replace FakeFaceEmbedder)

### Research / Developer Infrastructure
- [ ] 29. Add Gradle wrapper scripts (gradlew / gradlew.bat)
- [ ] 30. Add experiment config layer (Fake vs Real ML backend toggle in Settings)
- [ ] 31. Add structured telemetry tables (inference latency, correction rates)
- [ ] 32. Add unit tests for clustering and calibration math
- [ ] 33. Add ViewModel unit tests (Settings, Viewer, People)
- [ ] 34. Add CI workflow (build + lint + unit tests)
- [ ] 35. Add Macrobenchmark module (startup, scroll, viewer open)
- [ ] 36. Add data export (CSV/JSON of anonymised experiment metrics)
- [ ] 37. Integrate prediction use cases with face detection pipeline (PredictionUseCases.kt)
