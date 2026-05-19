plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.kotlin.jpa)
    alias(libs.plugins.dependency.management)
}

kotlin {
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":communicator"))
            implementation(libs.kotlinx.coroutinesCore)
        }
        jvmMain.dependencies {
            implementation(libs.spring.boot.starter.data.jpa)
            implementation(libs.jackson.module.kotlin)
            runtimeOnly(libs.postgresql)
        }
    }
}