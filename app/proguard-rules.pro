# Room creates the generated database class by name.
-keep class * extends androidx.room3.RoomDatabase { <init>(); }

# Optional classes that Ktor refers to but Android does not have.
-dontwarn java.lang.management.**
-dontwarn org.slf4j.impl.**
