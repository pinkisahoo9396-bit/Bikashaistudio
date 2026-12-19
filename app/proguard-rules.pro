# Add project specific ProGuard rules here.
# Preserves Kotlin metadata, annotations, and reflection-accessed studio models/SDKs.

-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class kotlin.Metadata { *; }

# App data models, Room entities, DAOs, and Navigation state
-keep class com.example.data.models.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.editor.EditorTimelineClip { *; }
-keep class com.example.ui.navigation.** { *; }
-keep class com.example.util.AppCheckVariantInstaller { *; }

# Keep @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
    @androidx.annotation.Keep <methods>;
}

# Moshi & Codegen
-keep class com.squareup.moshi.** { *; }
-keepclassmembers class *JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-keep @com.squareup.moshi.JsonClass class * { *; }

# Retrofit & OkHttp
-keepattributes Exceptions
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# Room Persistence Library
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Firebase, Firestore, Auth, App Check & reCAPTCHA Enterprise
-keep class com.google.firebase.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keep class com.google.android.recaptcha.** { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn javax.naming.**
-dontwarn org.slf4j.**

# Jetpack Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager { *; }
-keepclassmembers class * {
    @javax.inject.Inject <init>(...);
}

# Media3 / ExoPlayer / Transformer reflection-instantiated renderers & effects
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# WorkManager Workers instantiated via reflection
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# EncryptedSharedPreferences & Tink crypto keysets
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**

# Modular :core-engines, Tier 2 Cloud Worker & Tier 3 Orchestrator models
-keep class com.example.engines.** { *; }
-keep class com.example.tier2.** { *; }
-keep class com.example.tier3.** { *; }

# Strip verbose debug logs in release R8 builds so secrets or diagnostics never leak via Log.d/Log.v
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
