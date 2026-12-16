import su.afk.yummy.tv.buildlogic.buildConfigProperty

plugins {
    id("yummytv.android.library")
    alias(libs.plugins.kotlinSerialization)
}

android {
    namespace = "su.afk.yummy.tv.external.s3mirror"
    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        buildConfigField("String", "S3_MIRROR_BASE_URL", buildConfigProperty("yummytv.s3MirrorBaseUrl", ""))
        buildConfigField("String", "S3_MIRROR_HEADER_NAME", buildConfigProperty("yummytv.s3MirrorHeaderName", ""))
        buildConfigField("String", "S3_MIRROR_TOKEN", buildConfigProperty("yummytv.s3MirrorToken", ""))
        buildConfigField("String", "S3_POSTERS_FIRST", buildConfigProperty("yummytv.s3PostersFirst", "false"))
        buildConfigField("String", "S3_STILLS_FIRST", buildConfigProperty("yummytv.s3StillsFirst", "false"))
    }
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:featuretoggle"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}
