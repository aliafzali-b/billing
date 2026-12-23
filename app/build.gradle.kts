plugins {
    id("billing.android-app")
}

val releaseKeystore = providers.environmentVariable("RELEASE_KEYSTORE_FILE").orNull

android {
    namespace = "app.billing"

    defaultConfig {
        // Placeholder. Choose the final ID before the first Play Store upload; it cannot change later.
        applicationId = "com.example.billing"
        versionCode = providers.environmentVariable("VERSION_CODE").orNull?.toInt() ?: 1
        versionName = providers.environmentVariable("VERSION_NAME").orNull ?: "0.1.0"
    }

    signingConfigs {
        // A shared debug key lets every CI build install over the previous one.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storeType = "pkcs12"
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    lint {
        checkDependencies = true
    }
}

dependencies {
    implementation(project(":core:autosend"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:googleauth"))
    implementation(project(":core:reminders"))
    implementation(project(":core:sms"))
    implementation(project(":feature:bills"))
    implementation(project(":feature:cards"))
    implementation(project(":feature:dashboard"))
    implementation(project(":feature:guide"))
    implementation(project(":feature:installments"))
    implementation(project(":shared:di"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.workmanager)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(libs.androidx.work.runtime)
    testImplementation(libs.junit)
    testImplementation(libs.koin.test)
}
