plugins {
    id("yummytv.jvm.library")
}

dependencies {
    api(project(":feature:player:domain"))
    api(project(":feature:player:extractor"))
    api(libs.mockk)
}
