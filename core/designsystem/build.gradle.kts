plugins {
    id("billing.android-compose")
}

dependencies {
    implementation(project(":shared:domain"))
    api(platform(libs.compose.bom))
    api(libs.compose.material3)
    api(libs.compose.ui)
}
