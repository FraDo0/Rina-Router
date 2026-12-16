# Rina Route ProGuard Rules
#
# Release builds run R8 (isMinifyEnabled + isShrinkResources). These rules
# protect the parts R8 cannot see on its own.

# --- Room -----------------------------------------------------------------
# Room loads the generated implementation reflectively:
#   Room.getGeneratedImplementation() -> Class.forName("<Database>_Impl")
# so the generated class NAME and its no-arg constructor must survive R8.
# These rules are package-independent on purpose: a package move must not
# turn into a launch-time crash.
-keep class **_*_Impl { <init>(); }
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Entities and DAO interfaces are read by Room's generated code via their
# fields / method signatures.
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * { @androidx.room.* <methods>; }

# --- Annotations ----------------------------------------------------------
# Room and DataStore read runtime annotations. AGP's default proguard file
# keeps these today; don't depend on that.
-keepattributes *Annotation*, Signature, InnerClasses
