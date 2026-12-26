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
        versionCode = 31
        versionName = "0.1.30"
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

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

jacoco {
    toolVersion = "0.8.16"
}

// JaCoCo cannot see classes Robolectric loads in its own classloader on JDK 17
// (includeNoLocationClasses breaks the test JVM), so the coverage gate covers
// the plain-Kotlin classes. PetNotification is tested under Robolectric but is
// outside this gate; issue #6 tracks making the agent see it.
// The renderer's logic is plain Kotlin, so it is covered on the JVM. The Android
// view and activity need an instrumented run; that is an open roadmap item.
val coveredClasses = fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
    include("com/vanipy/munyuk/pet/*.class")
    // Robolectric-covered Android classes: the agent cannot see them on JDK 17.
    exclude("**/PetView*", "**/PetNotification*", "**/PetSchedule*", "**/PetUpdateReceiver*", "**/PetPoster*", "**/PetThumbnail*")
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
            // A limit with no counter checks the default one (instructions) and
            // nothing else, so a gate written that way stays green while a
            // branch is never taken. Every measure JaCoCo counts is at 100.
            listOf("INSTRUCTION", "LINE", "BRANCH", "METHOD").forEach { counter ->
                limit {
                    this.counter = counter
                    value = "COVEREDRATIO"
                    minimum = "1.0".toBigDecimal()
                }
            }
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    // Android ships org.json; the JVM test run needs its own copy.
    testImplementation("org.json:json:20240303")
}
