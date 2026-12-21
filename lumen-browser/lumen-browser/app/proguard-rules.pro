# Keep GeckoView classes and JNI hooks
-keep class org.mozilla.gecko.** { *; }
-keep class org.mozilla.geckoview.** { *; }
-dontwarn org.mozilla.**

# Keep Room entities & DAOs
-keep class app.geckoflow.browser.data.db.** { *; }

# Keep Kotlin Coroutines metadata
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
