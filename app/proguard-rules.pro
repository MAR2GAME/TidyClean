# R8 full mode needs the generic base types and their type arguments at runtime.
# AAPT supplies the concrete Activity / XML View entry points.
-keepattributes Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keep,allowobfuscation class com.tidyclean.storagecleaner.base.activity.BaseViewActivity
-keep,allowobfuscation class com.tidyclean.storagecleaner.base.activity.BaseMvvmActivity
-keep,allowobfuscation class com.tidyclean.storagecleaner.base.fragment.BaseMvvmFragment
-keep class * extends com.tidyclean.storagecleaner.base.fragment.BaseMvvmFragment {
    public <init>();
}

# BaseViewActivity and BaseMvvmActivity call inflate(LayoutInflater) by name.
-keep,allowobfuscation class com.tidyclean.storagecleaner.databinding.Activity*Binding
-keepclassmembers class com.tidyclean.storagecleaner.databinding.Activity*Binding {
    public static *** inflate(android.view.LayoutInflater);
}

# BaseMvvmFragment calls the three-argument overload.
-keep,allowobfuscation class com.tidyclean.storagecleaner.databinding.Fragment*Binding
-keepclassmembers class com.tidyclean.storagecleaner.databinding.Fragment*Binding {
    public static *** inflate(android.view.LayoutInflater, android.view.ViewGroup, boolean);
}

# BaseMvvmActivity reads VM from its generic superclass before ViewModelProvider
# constructs it. Fragment VMs use the same Application constructor.
-keepclasseswithmembers,allowobfuscation class * extends com.tidyclean.storagecleaner.base.viewmodel.BaseViewModel {
    public <init>(android.app.Application);
}

# SafeChecker reads these unannotated Gson fields by their server-side JSON names.
-keep class com.tidyclean.storagecleaner.bean.PlayIntegrityBean,
            com.tidyclean.storagecleaner.bean.AccountDetails,
            com.tidyclean.storagecleaner.bean.AppIntegrity,
            com.tidyclean.storagecleaner.bean.DeviceIntegrity,
            com.tidyclean.storagecleaner.bean.RequestDetails {
    <fields>;
    <init>();
}

-keep class com.tidyclean.storagecleaner.utils.SafeChecker { *; }

# Singular 12.9.1 includes reflective attribution and WebView entry points and
# does not ship consumer rules. The other mediation SDKs supply their own rules.
-keep class com.singular.sdk.** { *; }

-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
