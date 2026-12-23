plugins {
    id("billing.kmp-library")
}

kotlin {
    // Not shipped yet. Compiling for iOS stops Android- or Java-only code from entering the domain.
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
