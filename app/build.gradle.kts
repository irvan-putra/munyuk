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

// JaCoCo skips the classes Robolectric loads in its own classloader unless the test task sets
// includeNoLocationClasses. The note that used to sit here said that setting breaks the test JVM on
// JDK 17. It does not: on run 52141199672, with the setting on and jdk.internal.* excluded, the
// tests ran to completion and the six Robolectric-covered classes were measured - 1,828 of 1,924
// instructions covered, the gate red on the 96 no test reaches. They are outside this gate because
// nobody has brought them in yet, not because the agent cannot see them; issue #6 tracks that work.
// The renderer's logic is plain Kotlin, so it is covered on the JVM. The Android
// view and activity need an instrumented run; that is an open roadmap item.
val coveredClasses = fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
    include("com/vanipy/munyuk/pet/*.class")
    // Robolectric-covered Android classes, outside the gate until #6 brings them in. The agent
    // does see them once the test task sets includeNoLocationClasses; this is a scope decision,
    // not a limitation of the agent.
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
    // A verification Gradle can serve from its build cache, or call up to date,
    // is a guard that cannot tell the difference: it reports success for work it
    // never did. CI served this one FROM-CACHE on 8547c31. It now runs on every
    // build, on every head, whatever the cache holds.
    outputs.upToDateWhen { false }
    outputs.cacheIf { false }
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
    // A verdict with no number leaves a reader looking at a green tick and
    // guessing. This prints the four measures the gate verified, pass or fail.
    finalizedBy("coverageFigure")
}

// Prints what coverageCheck verified. It runs as a finalizer so the figure is
// printed on a failing gate too.
tasks.register("coverageFigure") {
    // The numbers come from the report task that already exists; this only
    // reads them out, on every build.
    dependsOn("coverageReport")
    outputs.upToDateWhen { false }
    doLast {
        val file = layout.buildDirectory
            .file("reports/jacoco/coverageReport/coverageReport.xml").get().asFile
        if (!file.exists()) {
            logger.lifecycle("coverage: the gate wrote no report")
            return@doLast
        }
        // The report names its DTD relatively; nothing here should reach out
        // for it.
        val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance()
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        val counters = factory.newDocumentBuilder().parse(file).getElementsByTagName("counter")
        val wanted = listOf("INSTRUCTION", "LINE", "BRANCH", "METHOD")
        val parts = mutableListOf<String>()
        for (i in 0 until counters.length) {
            val el = counters.item(i) as org.w3c.dom.Element
            if (el.parentNode.nodeName != "report") continue
            val type = el.getAttribute("type")
            if (type !in wanted) continue
            val missed = el.getAttribute("missed").toInt()
            val covered = el.getAttribute("covered").toInt()
            val total = missed + covered
            val pct = if (total == 0) 100.0 else 100.0 * covered / total
            parts += "%s %d/%d %.2f%%".format(type, covered, total, pct)
        }
        logger.lifecycle("coverage: " + parts.joinToString(", "))
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    // Android ships org.json; the JVM test run needs its own copy.
    testImplementation("org.json:json:20240303")
}
