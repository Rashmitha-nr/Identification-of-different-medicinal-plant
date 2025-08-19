plugins {
    id ("com.android.application")
  //  id ("com.google.gms.google-services")

}

android {
    namespace ="com.example.sampleplant"
    compileSdk =35



    defaultConfig {
        applicationId ="com.example.sampleplant"
        minSdk= 26
        targetSdk =33
        versionCode= 1
        versionName ="1.0"

        testInstrumentationRunner ="androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility =JavaVersion.VERSION_1_8
                targetCompatibility =JavaVersion.VERSION_1_8
    }
    buildFeatures {
        mlModelBinding= true
        viewBinding =true
    }




}

dependencies {

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    //  implementation(libs.litert.support.api)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    //  implementation ("org.tensorflow:tensorflow-lite-select-tf-ops:2.11.0")

    implementation("org.tensorflow:tensorflow-lite:2.11.0")
    implementation("org.tensorflow:tensorflow-lite-support:0.4.2") // for TensorImage, TensorBuffer
    implementation("org.tensorflow:tensorflow-lite-metadata:0.4.2") // for metadata parsing if needed


    implementation ("androidx.camera:camera-core:1.1.0")
    implementation ("androidx.camera:camera-lifecycle:1.1.0")
    implementation("androidx.camera:camera-view:1.0.0-alpha25")
    implementation ("androidx.camera:camera-extensions:1.0.0-alpha25")
    implementation ("androidx.camera:camera-camera2:1.1.0")
    implementation ("com.github.yalantis:ucrop:2.2.8")

}
