-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Entry points & Media3 service
-keep class com.example.vayu.MainActivity { *; }
-keep class com.example.vayu.VayuApplication { *; }
-keep class com.example.vayu.playback.VayuPlaybackService { *; }

# Glance widgets, receivers, ActionCallbacks, and widget helpers
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { <init>(...); }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { <init>(...); }
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
-keep class com.example.vayu.widget.** { *; }
