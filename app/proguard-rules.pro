# Add project specific ProGuard/R8 rules here.
# Keep source file names and line numbers for readable stack traces during local diagnostics.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Room database generated implementations and entities (expanded in Prompt 03).
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Preserve WorkManager CoroutineWorker subclasses instantiated via HiltWorkerFactory.
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(...);
}
