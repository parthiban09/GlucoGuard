# Release builds: remove debug/info/verbose logging so no health data or
# phone numbers can end up in the system log.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Harder to reverse-engineer: move every class into one package with short names.
-repackageclasses ''
-allowaccessmodification
