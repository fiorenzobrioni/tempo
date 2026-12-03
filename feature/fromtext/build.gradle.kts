plugins {
    alias(libs.plugins.tempo.android.feature)
}

android {
    namespace = "com.callbackdev.tempo.feature.fromtext"
}

dependencies {
    // The draft's date read from the calendar, its changes while the sheet is on screen, and
    // whether an app takes the event.
    implementation(project(":core:calendar"))
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.androidx.junit)
    // The view model's tests build the settings' own store, as a fresh process would.
    testImplementation(libs.androidx.datastore.preferences)
}
