plugins {
    id("yummytv.android.library")
    alias(libs.plugins.kotlinSerialization)
}

android {
    sourceSets.getByName("main").kotlin.srcDir("src/jvmMain/kotlin")
    namespace = "su.afk.yummy.tv.core.network"
    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:preferences:api"))
    api(project(":core:common"))
    api(project(":core:network:transport"))
    implementation(project(":core:utils"))

    api(libs.ktor.client.core)
    api(libs.okhttp)
    implementation(libs.okhttp.dnsoverhttps)

    implementation(libs.bundles.ktor.client.json)

    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test.network)
}

// HttpClientGuardTest читает исходники всех модулей: без этого Gradle считал бы тест актуальным
// после правки чужого модуля и не запускал бы сторожа.
tasks.withType<Test>().configureEach {
    inputs.files(
        fileTree(rootDir) {
            include("**/src/main/**/*.kt", "**/src/main/**/*.java")
            exclude("**/build/**")
        },
    ).withPropertyName("repositorySources").withPathSensitivity(PathSensitivity.RELATIVE)
}
