# Digital Discipline Coach — Production R8 / ProGuard Rules
# Keep source file names and line numbers for readable local crash diagnostics.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Preserve Room database generated implementations, entities, DAOs, and type converters.
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *
-keep class com.digitaldiscipline.coach.data.local.db.converter.CoachTypeConverters { *; }
-dontwarn androidx.room.paging.**

# Preserve persisted and Intent-serialized enum names (Room TypeConverters, DataStore, Intent extras).
-keepclassmembers enum com.digitaldiscipline.coach.domain.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.digitaldiscipline.coach.protection.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve WorkManager CoroutineWorker subclasses instantiated via HiltWorkerFactory.
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(...);
}
-keep class com.digitaldiscipline.coach.worker.DailyStreakWorker { *; }

# Preserve Android manifest-declared entry points and system receivers/services.
-keep class com.digitaldiscipline.coach.DigitalDisciplineApplication
-keep class com.digitaldiscipline.coach.presentation.MainActivity
-keep class com.digitaldiscipline.coach.presentation.feature.intervention.InterventionActivity
-keep class com.digitaldiscipline.coach.protection.admin.CoachDeviceAdminReceiver
-keep class com.digitaldiscipline.coach.protection.accessibility.CoachAccessibilityService
-keep class com.digitaldiscipline.coach.protection.detection.CoachVpnService
-keep class com.digitaldiscipline.coach.protection.boot.ProtectionBootReceiver

# Strip verbose and debug Android logs in minified release builds while preserving warnings/errors.
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
