# ПЗ 27: правила R8/ProGuard для release-збірки.
# Наразі мінімізація вимкнена (optimization.enable = false в build.gradle.kts),
# тому ці правила поки не застосовуються, але готові на майбутнє, коли її увімкнуть.

# Retrofit/Gson: DTO повинні зберігати імена полів — вони десеріалізуються за рядковим ключем.
-keep class com.pavlov.energymonitor.data.remote.dto.** { *; }
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes *Annotation*

# Room: згенеровані класи сутностей/DAO не можна перейменовувати чи видаляти.
-keep class com.pavlov.energymonitor.data.local.** { *; }

# Журнал показників (ПЗ 22): серіалізується через Gson у CSV/JSON-незалежний формат.
-keep class com.pavlov.energymonitor.domain.EnergyLogEntry { *; }

# Стандартні правила для Retrofit/OkHttp/Gson (R8 інколи видаляє потрібні для рефлексії класи).
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keepattributes Exceptions
