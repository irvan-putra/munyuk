import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    jacoco
}

android {
    namespace = "com.vanipy.munyuk"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.vanipy.munyuk"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "0.1.1"
    }

    signingConfigs {
        create("release") {
            // The keystore is never in the repo: CI writes it from an Actions
            // secret, and a local build points MUNYUK_KEYSTORE at it.
            storeFile = file(System.getenv("MUNYUK_KEYSTORE") ?: "../keystore/munyuk.jks")
            storePassword = System.getenv("MUNYUK_STORE_PASSWORD")
            keyAlias = System.getenv("MUNYUK_KEY_ALIAS") ?: "munyuk"
            keyPassword = System.getenv("MUNYUK_KEY_PASSWORD")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

jacoco {
    toolVersion = "0.8.12"
}

// The renderer's logic is plain Kotlin, so it is covered on the JVM. The Android
// view and activity need an instrumented run; that is an open roadmap item.
val coveredClasses = fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
    include("com/vanipy/munyuk/pet/*.class")
    exclude("**/PetView*")
}

val coveredExec = fileTree(layout.buildDirectory) {
    include("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
}

tasks.register<JacocoReport>("coverageReport") {
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(coveredClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(coveredExec)
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

tasks.register<JacocoCoverageVerification>("coverageCheck") {
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(coveredClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(coveredExec)
    violationRules {
        rule {
            limit {
                minimum = "1.0".toBigDecimal()
            }
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Android ships org.json; the JVM test run needs its own copy.
    testImplementation("org.json:json:20240303")
}
