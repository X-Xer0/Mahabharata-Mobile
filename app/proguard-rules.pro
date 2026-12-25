# Personal reader: keep framework entry points; app code is not obfuscated
# away by default rules. No reflection-based serialization is used (org.json).
-keepattributes Signature,InnerClasses,EnclosingMethod
-keep class ai.onnxruntime.** { *; }
