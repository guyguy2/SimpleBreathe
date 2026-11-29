# Simple Breathe R8 / ProGuard keep rules

# Keep @Serializable navigation routes and backup payloads
-keepattributes *Annotation*, InnerClasses
-keep class com.happypuppy.simplebreathe.data.backup.** { *; }
-keep class com.happypuppy.simplebreathe.feature.navigation.** { *; }

# Keep Room entities, DAOs, and converters
-keep class com.happypuppy.simplebreathe.data.local.** { *; }

# Keep Koin modules and ViewModels
-keep class com.happypuppy.simplebreathe.di.** { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
