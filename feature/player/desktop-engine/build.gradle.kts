plugins {
    id("yummytv.jvm.library")
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    implementation(libs.jna)
    testImplementation(project(":core:network:transport"))
    testImplementation(project(":source:dreamerscast:parser"))
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.register("desktopTest") { dependsOn(tasks.test) }
