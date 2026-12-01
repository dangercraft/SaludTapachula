# Proguard / R8 rules para Salud Tapachula v1.7.0
-keep class com.tapachula.salud.domain.model.** { *; }
-keep class com.tapachula.salud.widget.** { *; }
-keep class com.tapachula.salud.data.alarms.MedicationAlarmReceiver { *; }
-keep class com.tapachula.salud.data.alarms.BootReceiver { *; }

# Health Connect SDK
-keep class androidx.health.connect.** { *; }
-keep class androidx.health.platform.** { *; }
-dontwarn androidx.health.connect.**
-dontwarn androidx.health.platform.**

# OSMDroid
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
-dontwarn org.slf4j.**

# ML Kit Text Recognition (unbundled Play Services)
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.vision.** { *; }
-dontwarn com.google.mlkit.**

# ZXing QR Code
-keep class com.google.zxing.qrcode.** { *; }
-dontwarn com.google.zxing.**
