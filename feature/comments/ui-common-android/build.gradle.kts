plugins {
    id("yummytv.android.library.compose")
}

android { namespace = "su.afk.yummy.tv.feature.comments.ui.common.android" }

dependencies {
    implementation(project(":feature:comments:presentation"))
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
}
