# UniBrief R8 rules.
# Libraries (Retrofit, OkHttp, Coil, Room, WorkManager, Compose) ship consumer
# rules; only app-specific reflective entry points are kept here.

# Gson model classes: fields are populated reflectively from JSON names.
-keepattributes Signature,InnerClasses,EnclosingMethod,AnnotationDefault
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepclassmembers class eu.unibrief.app.data.model.Country { <fields>; }
-keepclassmembers class eu.unibrief.app.data.model.University { <fields>; }
-keepclassmembers class eu.unibrief.app.data.model.DepartmentFeed { <fields>; }

# Framework-instantiated entry points (also referenced from AndroidManifest.xml).
-keep class eu.unibrief.app.MainActivity { public <init>(); }
-keep class eu.unibrief.app.UniBriefApplication { public <init>(); }
-keep class eu.unibrief.app.widget.UniBriefWidgetProvider { public <init>(); }

# WorkManager instantiates workers reflectively via their (Context, WorkerParameters) ctor.
-keep class eu.unibrief.app.work.FeedRefreshWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Rome locates feed parser/provider implementations reflectively (rome.properties).
-keep class com.rometools.rome.io.impl.** { *; }
-keep class com.rometools.rome.feed.synd.impl.** { *; }
-keep class com.rometools.rome.feed.module.mediarss.** { *; }
