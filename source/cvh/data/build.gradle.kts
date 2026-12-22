plugins {
    id("yummytv.jvm.library")
}

dependencies {
    implementation(libs.koinCore)
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":feature:details:domain"))
    implementation(project(":feature:player:domain"))
    implementation(project(":feature:player:extractor"))
    implementation(project(":source:availability:domain"))

    implementation(libs.kotlinx.coroutines.core)
    compileOnly(libs.org.json)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(testFixtures(project(":feature:player:extractor")))
    testImplementation(libs.org.json)
}
