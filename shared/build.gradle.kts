plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKmpLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    android {
        namespace = "com.has.shared"
        compileSdk = 35
        minSdk = 26
    }

    jvm() // host target for unit tests

    listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            // Ktor — HTTP client for BVG REST API
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.neg)
            implementation(libs.ktor.serialization.json)
            implementation(libs.ktor.client.logging)

            // SQLDelight — local storage for saved routes
            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)

            // Coroutines + serialization
            implementation(libs.coroutines.core)
            implementation(libs.kotlinx.serialization)

            // Koin DI
            implementation(libs.koin.core)
        }

        androidMain.dependencies {
            implementation(libs.ktor.client.android)
            implementation(libs.sqldelight.android)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
        }

        val jvmMain by getting {
            dependencies {
                // JVM SQLite driver — needed for jvmMain's platformModule actual
                implementation(libs.sqldelight.jvm)
            }
        }

        jvmTest.dependencies {
            // jvmTest inherits jvmMain's sqldelight-jvm; no extra deps needed here
        }
    }
}

sqldelight {
    databases {
        create("HasDatabase") {
            packageName.set("com.has.data.db")
        }
    }
}

// sqlite-jdbc JNI is broken on Windows + JDK 21 in SQLDelight 2.0.x;
// there are no migration files in this project so this task is a no-op anyway.
tasks.matching { it.name.startsWith("verify") && it.name.endsWith("Migration") }.configureEach {
    enabled = false
}
