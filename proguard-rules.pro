-optimizationpasses 5
-allowaccessmodification
-overloadaggressively
-repackageclasses ''

-keep class com.fireclient.mod.FireClientMod { *; }
-keep class com.fireclient.mod.client.FireClientModClient { *; }

-keep class com.fireclient.mod.client.mixin.** { *; }

-keepclassmembers class com.fireclient.mod.client.config.ModConfig { *; }
-keepclassmembers class com.fireclient.mod.client.config.ModConfig$* { *; }
-keep class com.fireclient.mod.client.config.HudElementType { *; }

-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses

-dontwarn net.minecraft.**
-dontwarn net.fabricmc.**
-dontwarn com.mojang.**

-ignorewarnings

-keep class com.fireclient.mod.client.cosmetics.FcState { *; }
-keep class com.fireclient.mod.client.cosmetics.FxData { *; }