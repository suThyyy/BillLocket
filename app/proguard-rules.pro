# R8 rules for BillLocket (docs/report/logs/startup.md lists why each rule exists).
# Libraries in use (Room, Hilt, WorkManager, Glance, Compose, coroutines, ML Kit, Maps) ship their own
# consumer rules; only app-specific reflection and persisted names are covered here.

-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room instantiates the generated database via Class.forName("<Database>_Impl").
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# WorkManager persists the worker class name in its own DB and recreates it by reflection;
# a renamed class would break periodic work already enqueued by an older install.
-keepnames class * extends androidx.work.ListenableWorker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Glance keys widget sessions/state by the GlanceAppWidget/receiver class name.
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidget
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }

# Enum names are stored in the DB, SharedPreferences and backup JSON and read back with valueOf().
-keepclassmembers enum com.billlocket.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
