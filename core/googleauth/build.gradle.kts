plugins {
    id("billing.android-compose")
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":shared:domain"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.auth)
}
