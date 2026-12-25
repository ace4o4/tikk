-keepclassmembers class * extends androidx.room.RoomDatabase {
    public <init>();
}
-dontwarn androidx.glance.**
-keep,allowobfuscation interface com.tikk.app.ui.mascot.BloopShaderRenderer { *; }
-keep,allowobfuscation class com.tikk.app.ui.mascot.AgslBloopRenderer { *; }
-keep,allowobfuscation class com.tikk.app.ui.mascot.BloopShader { *; }

