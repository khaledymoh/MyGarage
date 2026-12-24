plugins {
    id(libs.plugins.app.android.library.get().pluginId)
}

android {
    namespace = "com.almudier.mygarage.core.testing"
}

dependencies {
    api(libs.junit)
    implementation(libs.kotlinx.coroutines.test)
}
