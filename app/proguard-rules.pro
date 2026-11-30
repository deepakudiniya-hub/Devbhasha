# ==============================================================================
# Production ProGuard & R8 Obfuscation, Reflection & Serialization Rules
# ==============================================================================

# General Obfuscation & Optimization Attributes
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-dontoptimize

# Preserve attributes required for reflection, generics, annotations, and stack traces
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,AnnotationDefault
-keepattributes Signature,InnerClasses,EnclosingMethod,Exceptions,MethodParameters
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations

# Strip verbose debug logs in production release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Preserve standard Java & Android Enum methods accessed via reflection (Gson, Firestore, Retrofit)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    @com.google.gson.annotations.SerializedName <fields>;
}

# ==============================================================================
# 1. Firebase Suite (Firestore, Auth, Functions, Messaging, Analytics, AppCheck)
# ==============================================================================
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Keep Firebase component registrars & initialization entry points
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
}
-keep class com.google.firebase.provider.FirebaseInitProvider { *; }
-keep class com.example.DevbhashaApp { *; }
-keep class com.example.DevbhashaApplication { *; }
-keep class com.example.utils.MyFirebaseMessagingService { *; }
-keep class com.example.utils.CallForegroundService { *; }

# Keep classes & members annotated with AndroidX / Firebase / Play Services Keep annotations
-keep @androidx.annotation.Keep class * { *; }
-keep @com.google.firebase.annotations.PublicApi class * { *; }
-keep @com.google.android.gms.common.annotation.KeepName class *
-keep @com.google.android.gms.common.annotation.KeepForSdkWithFieldsAndMethods class * { *; }

-keepclasseswithmembers class * {
    @androidx.annotation.Keep <methods>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <fields>;
}
-keepclasseswithmembers class * {
    @androidx.annotation.Keep <init>(...);
}
-keepclassmembers class * {
    @com.google.android.gms.common.annotation.KeepName *;
}

# Firebase Firestore CustomClassMapper & Reflection Deserialization (DocumentSnapshot.toObject)
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * {
    <init>(...);
    <fields>;
    <methods>;
}
-keep @com.google.firebase.firestore.ThrowOnExtraProperties class * {
    <init>(...);
    <fields>;
    <methods>;
}
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.DocumentId <methods>;
    @com.google.firebase.firestore.ServerTimestamp <fields>;
    @com.google.firebase.firestore.ServerTimestamp <methods>;
    @com.google.firebase.firestore.Exclude <fields>;
    @com.google.firebase.firestore.Exclude <methods>;
}

# Keep Firebase core entry points, JNI targets, and AppCheck provider factories
-keep,allowobfuscation,allowshrinking class com.google.firebase.firestore.** { *; }
-keep,allowobfuscation,allowshrinking class com.google.firebase.auth.** { *; }
-keep,allowobfuscation,allowshrinking class com.google.firebase.functions.** { *; }
-keep,allowobfuscation,allowshrinking class com.google.firebase.remoteconfig.** { *; }
-keep,allowobfuscation,allowshrinking class com.google.firebase.perf.** { *; }
-keep class com.google.firebase.firestore.FirebaseFirestore { *; }
-keep class com.google.firebase.auth.FirebaseAuth { *; }
-keep class com.google.firebase.functions.FirebaseFunctions { *; }
-keep class com.google.firebase.remoteconfig.FirebaseRemoteConfig { *; }
-keep class com.google.firebase.perf.FirebasePerformance { *; }
-keep class com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory {
    public static ** getInstance();
}
-keep class com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory {
    public static ** getInstance();
}

# Protobuf & gRPC (used internally by Cloud Firestore & Firebase Functions)
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
-dontwarn com.google.protobuf.**
-dontwarn io.grpc.**
-keepclassmembers class io.grpc.** {
    @io.grpc.Internal *;
}

# ==============================================================================
# 2. Retrofit 2 Rules (Dynamic Proxies, Suspend Functions & Generic Signatures)
# ==============================================================================
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement

# Keep Retrofit service interface methods and annotations
-keep interface * {
    @retrofit2.http.* <methods>;
}
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Retain generic return types and Kotlin suspend Continuation parameters for Retrofit
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking class kotlin.Unit

# ==============================================================================
# 3. OkHttp 4 & Okio Rules (TLS/SSL Reflection & Platform Detection)
# ==============================================================================
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# OkHttp PublicSuffixDatabase and Platform TLS reflection targets
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-keepclassmembers class okhttp3.internal.platform.** {
    *;
}

# ==============================================================================
# 4. Google Gson Rules (Reflection-Based JSON Serialization & Deserialization)
# ==============================================================================
-dontwarn com.google.gson.**
-dontwarn sun.misc.Unsafe

# Keep Unsafe used by Gson for zero-arg object allocation when default constructors are absent
-keep class sun.misc.Unsafe { *; }

# Keep Gson TypeToken and all anonymous subclasses to preserve generic type arguments at runtime
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# Keep custom Gson TypeAdapters, TypeAdapterFactories, Serializers, Deserializers & InstanceCreators
-keep class * extends com.google.gson.TypeAdapter {
    public <init>();
}
-keep class * implements com.google.gson.TypeAdapterFactory {
    public <init>();
}
-keep class * implements com.google.gson.JsonSerializer {
    public <init>();
}
-keep class * implements com.google.gson.JsonDeserializer {
    public <init>();
}
-keep class * implements com.google.gson.InstanceCreator {
    public <init>();
}

# Keep classes and fields annotated with Gson annotations
-keep @com.google.gson.annotations.JsonAdapter class * {
    <init>(...);
    <fields>;
    <methods>;
}
-keepclasseswithmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
    @com.google.gson.annotations.SerializedName <methods>;
    @com.google.gson.annotations.Expose <fields>;
    @com.google.gson.annotations.Since <fields>;
    @com.google.gson.annotations.Until <fields>;
}

# ==============================================================================
# 5. Reflection-Based Data Classes, DTOs & Serialized Objects
# ==============================================================================
# Preserve all domain, UI, and repository data models (constructors, fields, getters/setters, copy())
-keep class com.example.ui.models.** {
    <init>(...);
    <fields>;
    <methods>;
}
-keepclassmembers class com.example.ui.models.** {
    *;
}

-keep class com.example.data.** {
    <init>(...);
    <fields>;
    <methods>;
}
-keepclassmembers class com.example.data.** {
    *;
}

# Preserve repository & billing DTOs in com.example.utils and UI component models
-keep class com.example.utils.CardComment { *; }
-keep class com.example.utils.PublicFaqQuestion { *; }
-keep class com.example.utils.FirestoreCardContent { *; }
-keep class com.example.utils.StartedSession { *; }
-keep class com.example.utils.AgoraJoinInfo { *; }
-keep class com.example.utils.VerifiedSadhakInfo { *; }
-keep class com.example.utils.TopicFaqItem { *; }
-keep class com.example.utils.TopicFaq { *; }
-keep class com.example.ui.components.PromoBannerData { *; }
-keep class com.example.ui.components.SpiritualCategoryItem { *; }
-keep class com.example.ui.screens.PaymentReceiptItem { *; }
-keep class com.example.ui.screens.ConsultationRecord { *; }
-keep class com.example.ui.screens.ChatMessage { *; }
-keep class com.example.ui.screens.SattvicChatMessage { *; }
-keep class com.example.ui.screens.ChatScreenMessage { *; }
-keep class com.example.ui.screens.WalletRechargePack { *; }
-keep class com.example.ui.screens.VedicMantraItem { *; }

# Preserve Kotlin data class synthetic componentN() and copy() methods for reflection consumers
-keepclassmembers class com.example.** {
    public ** component1();
    public ** component2();
    public ** component3();
    public ** component4();
    public ** component5();
    public <init>(...);
}

# Standard Java Serializable preservation
-keepnames class * implements java.io.Serializable
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    !private <fields>;
    !private <methods>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Standard Android Parcelable preservation
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Kotlinx Serialization preservation
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class * {
    @kotlinx.serialization.Serializable class *;
    *** Companion;
    *** serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }

# ==============================================================================
# 6. Security, Biometrics, Play Integrity, Razorpay & Agora SDKs
# ==============================================================================
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**
-keep class com.google.android.play.core.integrity.** { *; }
-dontwarn com.google.android.play.core.integrity.**

# Razorpay Checkout SDK
-dontwarn com.google.android.apps.nbu.paisa.inapp.client.api.**
-dontwarn proguard.annotation.Keep
-dontwarn proguard.annotation.KeepClassMembers
-dontwarn com.razorpay.**
-keep class com.razorpay.** { *; }
-optimizations !class/merging/vertical*,!class/merging/horizontal*
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Agora Voice SDK
-keep class io.agora.** { *; }
-dontwarn io.agora.**

# Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn android.adservices.topics.**
