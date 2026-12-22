plugins {
    id("yummytv.jvm.library")
    `java-test-fixtures`
}

dependencies {
    implementation(libs.koinCore)
    api(project(":feature:player:domain"))

    implementation(project(":core:common"))
    implementation(project(":core:network:transport"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.ktor.client.core)
    compileOnly(libs.org.json)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.ktor.client.encoding)
    testImplementation(libs.org.json)

    testFixturesApi(project(":feature:player:domain"))
    testFixturesApi(libs.mockk)
}
