# Add project specific ProGuard rules here.

# Keep Room entities
-keep class com.smartgallery.data.local.db.entity.** { *; }

# Keep ML model classes
-keep class com.smartgallery.ml.** { *; }

# TensorFlow Lite
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**

# Coil
-dontwarn coil.**

# ExoPlayer
-keep class androidx.media3.** { *; }

