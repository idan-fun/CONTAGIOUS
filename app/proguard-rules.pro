# ProGuard rules for CONTAGIOUS
-keepattributes *Annotation*
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepattributes Signature, InnerClasses, EnclosingMethod

# Keep @kotlinx.serialization.Serializable classes, Companion serializer methods, and $$serializer classes
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1>$$serializer {
    *;
}
-keep @kotlinx.serialization.Serializable class ** {
    *;
}

# Keep model classes and enum values/valueOf methods for DataStore and Europe PMC JSON serialization
-keep class com.contagious.app.model.** { *; }
-keepclassmembers enum com.contagious.app.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
