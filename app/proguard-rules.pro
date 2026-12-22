# ==============================================================================
# Production ProGuard & R8 Obfuscation, Reflection & Serialization Rules
# ==============================================================================

# General Obfuscation & Optimization Attributes
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses

# Preserve attributes required for reflection, generics, annotations, and stack traces
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,AnnotationDefault
-keepattributes Signature,InnerClasses,EnclosingMethod,Exceptions,MethodParameters
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations

# Strip verbose, debug, info, and warn logs in production release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int d(...);
    public static int v(...);
    public static int i(...);
    public static int w(...);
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
-keep class com.example.MainActivity {
    <init>();
    public void onPaymentSuccess(java.lang.String, com.razorpay.PaymentData);
    public void onPaymentError(int, java.lang.String, com.razorpay.PaymentData);
}
-keep class com.example.utils.MyFirebaseMessagingService { *; }
-keep class com.example.utils.CallForegroundService { *; }
-keep class * implements androidx.startup.Initializer {
    <init>();
}
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(android.app.Application, ...);
}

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
-keep class com.google.firebase.firestore.FirebaseFirestore { *; }
-keep class com.google.firebase.auth.FirebaseAuth { *; }
-keep class com.google.firebase.functions.FirebaseFunctions { *; }
-keep class com.google.firebase.remoteconfig.FirebaseRemoteConfig { *; }
-keep class com.google.firebase.perf.FirebasePerformance { *; }
-keep class com.google.firebase.crashlytics.FirebaseCrashlytics { *; }
-keep class com.google.firebase.appcheck.FirebaseAppCheck { *; }
-keep interface com.google.firebase.appcheck.AppCheckProviderFactory { *; }
-keep class com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory {
    public static ** getInstance();
    public com.google.firebase.appcheck.AppCheckProvider create(com.google.firebase.FirebaseApp);
}
-keep class androidx.core.splashscreen.SplashScreen { *; }
-keep class androidx.datastore.preferences.core.Preferences { *; }
-keep class androidx.datastore.preferences.protobuf.GeneratedMessageLite { *; }
-keep class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite { *; }

# Explicitly preserve startup configuration and feed DTOs deserialized or read during cold start
-keep class com.example.ui.models.AppConfig { *; }
-keep class com.example.utils.RemoteConfigState { *; }
-keep class com.example.ui.models.PublicDreamItem { *; }
-keep class com.example.ui.models.DreamCommentItem { *; }
-keep class com.example.ui.models.WalletTransaction { *; }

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
# Serialized Firestore / Gson DTOs use @androidx.annotation.Keep or @IgnoreExtraProperties
# directly on the model class so R8 can shrink and optimize all other app classes.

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
-dontwarn androidx.biometric.**
-dontwarn com.google.android.play.core.integrity.**

# Razorpay Checkout SDK (targeted keeps; rely on bundled consumer ProGuard rules where present)
-dontwarn com.google.android.apps.nbu.paisa.inapp.client.api.**
-dontwarn proguard.annotation.Keep
-dontwarn proguard.annotation.KeepClassMembers
-dontwarn com.razorpay.**
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
-keep @proguard.annotation.Keep class com.razorpay.** { *; }
-keepclasseswithmembers class com.razorpay.** {
    @proguard.annotation.Keep <fields>;
    @proguard.annotation.Keep <methods>;
    @proguard.annotation.Keep <init>(...);
}
-keep class com.razorpay.Checkout {
    public <init>(...);
    public void setKeyID(java.lang.String);
    public void open(android.app.Activity, org.json.JSONObject);
    public static void preload(android.content.Context);
    public static void handleActivityResult(android.app.Activity, int, int, android.content.Intent, com.razorpay.PaymentResultWithDataListener, com.razorpay.ExternalWalletListener);
    public static void clearUserData(android.content.Context);
}
-keep class com.razorpay.CheckoutActivity { *; }
-keep class com.razorpay.RzpTokenReceiver { *; }
-keep class com.razorpay.PaymentData { *; }
-keep interface com.razorpay.PaymentResultListener { *; }
-keep interface com.razorpay.PaymentResultWithDataListener { *; }
-keep interface com.razorpay.ExternalWalletListener { *; }
-keepclassmembers class * implements com.razorpay.PaymentResultListener {
    public void onPaymentSuccess(java.lang.String);
    public void onPaymentError(int, java.lang.String);
}
-keepclassmembers class * implements com.razorpay.PaymentResultWithDataListener {
    public void onPaymentSuccess(java.lang.String, com.razorpay.PaymentData);
    public void onPaymentError(int, java.lang.String, com.razorpay.PaymentData);
}
-keepclassmembers class * implements com.razorpay.ExternalWalletListener {
    public void onExternalWalletSelected(java.lang.String, com.razorpay.PaymentData);
}

# Agora Voice SDK (targeted JNI, native bridge, and event handler keeps)
-dontwarn io.agora.**
-keepclasseswithmembernames class io.agora.** {
    native <methods>;
}
-keepclasseswithmembers class io.agora.** {
    @io.agora.base.internal.CalledByNative <methods>;
    @io.agora.base.internal.CalledByNative <fields>;
    @io.agora.base.internal.CalledByNative <init>(...);
}
-keepclasseswithmembers class io.agora.** {
    @io.agora.base.internal.CalledByNativeUnchecked <methods>;
    @io.agora.base.internal.CalledByNativeUnchecked <fields>;
    @io.agora.base.internal.CalledByNativeUnchecked <init>(...);
}
-keep @io.agora.base.internal.CalledByNative class io.agora.** { *; }
-keep class io.agora.rtc2.RtcEngine { *; }
-keep class io.agora.rtc2.RtcEngineConfig { *; }
-keep class io.agora.rtc2.ChannelMediaOptions { *; }
-keep class io.agora.rtc2.IRtcEngineEventHandler { *; }
-keep class * extends io.agora.rtc2.IRtcEngineEventHandler {
    <methods>;
}
-keep class io.agora.rtc2.Constants { *; }
-keep class io.agora.rtc2.internal.RtcEngineEvent { *; }

# WorkManager workers & Room database (reflection instantiation)
-keep class com.example.utils.SessionEndWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }

# Credential Manager & Google Identity Services (library ships consumer ProGuard rules)
-dontwarn android.adservices.topics.**
