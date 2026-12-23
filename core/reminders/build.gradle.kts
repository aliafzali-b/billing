plugins {
    id("billing.android-library")
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":shared:domain"))
    implementation(libs.androidx.work.runtime)
    implementation(libs.koin.androidx.workmanager)
}
