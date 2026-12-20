plugins {
    id("yummytv.desktop.compose")
}

dependencies {
    api(project(":core:model"))
    api(project(":core:designsystem-theme"))
    api(libs.compose.resources)
    implementation(libs.desktopFoundation)
    implementation(libs.desktopMaterial)
    implementation(libs.coil.compose)
}

compose.resources {
    publicResClass = true
    packageOfResClass = "su.afk.yummy.tv.core.designsystem.desktop"
}
