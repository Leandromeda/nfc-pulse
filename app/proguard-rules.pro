# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.github.leandromeda.nfcpulse.**$$serializer { *; }
-keepclassmembers class io.github.leandromeda.nfcpulse.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.leandromeda.nfcpulse.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Room Entities and DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *

# Keep HCE service
-keep class io.github.leandromeda.nfcpulse.data.nfc.NfcPulseHceService { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
