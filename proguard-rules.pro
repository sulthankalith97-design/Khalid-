# Readable crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Resources looked up by name at runtime (NotificationHelper.rawId -> adhan, adhan_2, adhan_3, adhan_fajr)
-keepclassmembers class **.R$raw {
    public static <fields>;
}
