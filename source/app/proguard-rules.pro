# Entry points: META-INF/xposed/java_init.list (modern API) and assets/xposed_init (legacy).
# Each entry and its nested classes reference one API flavour only; keeping them stops R8 from
# merging them into shared code that would then fail to load under the other framework.
-keep class io.github.f0xs1x.tiktokpatch.ModuleMain* { *; }
-keep class io.github.f0xs1x.tiktokpatch.MainHook* { *; }
-repackageclasses
-allowaccessmodification
