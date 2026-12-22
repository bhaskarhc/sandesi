# Project-specific R8/ProGuard rules. Add keep rules here only when a release build breaks.

# android-smsmms: we exclude its transitive HTTP/logging libraries because we never call the classes that use them.
-dontwarn com.squareup.okhttp.**
-dontwarn com.klinker.android.logger.**
-dontwarn org.apache.http.**
