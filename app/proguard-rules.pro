# 保留 Kotlin 序列化生成的序列化器
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.yokitu.yokapkos.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.yokitu.yokapkos.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
