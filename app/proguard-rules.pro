# Room and AndroidX dependencies provide consumer rules. Keep the generated
# Room implementation and AndroidViewModel constructor reachable by reflection.
-keep class com.sanjay.save365.VaultDatabase_Impl { *; }
-keepclassmembers class com.sanjay.save365.SavingsModel {
    public <init>(android.app.Application);
}
