import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val defaultMapsApiKey = "DEFAULT_API_KEY"
val mapsKeyFileNames = listOf("local.defaults.properties", "secrets.properties")
val mapsKeyProperties = Properties()
val mapsKeyFiles = mapsKeyFileNames.map { fileName -> rootProject.file(fileName) }
val existingMapsKeyFiles = mapsKeyFiles.filter { keyFile -> keyFile.exists() }
for (keyFile in existingMapsKeyFiles) {
    keyFile.inputStream().use { stream -> mapsKeyProperties.load(stream) }
}
val mapsApiKey: String = mapsKeyProperties.getProperty("MAPS_API_KEY", defaultMapsApiKey)

android {
    namespace = "com.example.concertx"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.concertx"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.volley)
    implementation(libs.play.services.maps)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}