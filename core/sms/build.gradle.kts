plugins {
    id("billing.android-library")
}

dependencies {
    implementation(project(":shared:domain"))
    implementation(libs.koin.android)
}
