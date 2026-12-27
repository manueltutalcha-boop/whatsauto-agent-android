# R8 Full Mode keep rules for MC AutoAgent

# Preserve Room entities, DAOs, database implementations, and enum type converters
-keep class com.whatsauto.agent.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers enum com.whatsauto.agent.data.local.MatchType {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Android entry points (Application, Activity, Services, Receivers, FileProvider)
-keep public class com.whatsauto.agent.WhatsAutoApplication
-keep public class com.whatsauto.agent.MainActivity
-keep public class com.whatsauto.agent.service.** { *; }
-keep public class androidx.core.content.FileProvider { *; }

# Preserve ViewModel factories and Compose navigation/state classes
-keep class com.whatsauto.agent.ui.state.** { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Preserve Kotlin coroutines & DataStore internals
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-keep class androidx.datastore.preferences.** { *; }

# Preserve JSON parsing classes used by GitHubUpdateChecker
-keep class org.json.** { *; }

# Keep line numbers for crash diagnostics while obfuscating internal symbols
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod
