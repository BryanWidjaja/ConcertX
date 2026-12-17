import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val secretsProperties = Properties()
val secretsFile = rootProject.file("secrets.properties")
if (secretsFile.exists()) {
    secretsFile.inputStream().use { stream -> secretsProperties.load(stream) }
}
val mapsApiKey = secretsProperties.getProperty("MAPS_API_KEY", "DEFAULT_API_KEY")

android {
    namespace = "com.example.concertx"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.concertx"
        minSdk = 37
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.androidx.recyclerview)
    implementation(libs.volley)
    implementation(libs.play.services.maps)
}
