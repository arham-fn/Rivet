# Room generates everything needed at compile time; keep model names readable in crash reports if obfuscated.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keep class com.future.life.data.db.** { *; }
-keep class com.future.life.domain.** { *; }
