plugins {
    id("billing.android-compose")
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:googleauth"))
    implementation(project(":shared:domain"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.koin.core.viewmodel)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
