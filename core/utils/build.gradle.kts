plugins {
    id("yummytv.android.library")
}

android {
    namespace = "su.afk.yummy.tv.core.utils"
}

dependencies {
    implementation(libs.koinCore)
    api(project(":core:common"))
    api(project(":core:paging"))
    api(project(":core:model"))
    implementation(project(":core:thumbnail"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.kotlinx.coroutines.android)
    // Только ради GoogleApiAvailability в CastSupport: у basement уже объявлены <queries>
    // для com.google.android.gms, поэтому проверка версии GMS работает и на API 30+.
    implementation(libs.play.services.base)
    // Доверенное время Google: системные часы приставок без NTP уезжают на дни.
    implementation(libs.play.services.time)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}
