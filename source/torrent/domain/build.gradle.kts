plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.koinCompiler)
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

dependencies {
    implementation(libs.koinCore)
    api(project(":core:model"))
    api(libs.kotlinx.coroutines.core)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
}
