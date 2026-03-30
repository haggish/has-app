# Add project specific ProGuard rules here.

# Ktor
-dontwarn io.ktor.**
-keep class io.ktor.** { *; }

# SLF4J (pulled in by ktor-client-logging, no Android impl needed)
-dontwarn org.slf4j.**

# Koin
-keep class org.koin.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class **$$serializer { *; }
-keep @kotlinx.serialization.Serializable class * { *; }

# SQLDelight
-keep class app.cash.sqldelight.** { *; }

# Koin
-keep class com.has.** { *; }
