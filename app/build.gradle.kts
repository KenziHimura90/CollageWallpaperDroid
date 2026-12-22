plugins{id("com.android.application");id("org.jetbrains.kotlin.android")}
android{
 namespace="com.example.collage"
 compileSdk=34
 defaultConfig{applicationId="com.example.collage";minSdk=24;targetSdk=34;versionCode=1;versionName="1.0"}
 signingConfigs{
  getByName("debug"){
   val ks=file("collage.p12")
   if(ks.exists()){storeFile=ks;storePassword="c768aca26c25a65f";keyAlias="collage";keyPassword="c768aca26c25a65f"}
  }
 }
 compileOptions{sourceCompatibility=JavaVersion.VERSION_17;targetCompatibility=JavaVersion.VERSION_17}
 kotlinOptions{jvmTarget="17"}
}
dependencies{
 implementation("androidx.appcompat:appcompat:1.7.0")
 implementation("androidx.documentfile:documentfile:1.0.1")
}
