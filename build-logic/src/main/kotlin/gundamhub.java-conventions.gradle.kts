// Shared build conventions for every GundamHub Java service and library.
// Quality gates from backend-service-practices.md section 11:
// Checkstyle with zero warnings, SpotBugs at max effort / high threshold, JaCoCo 80% line coverage.
//
// Apply in a service with:
//   settings.gradle.kts: pluginManagement { includeBuild("../gundamhub-commons/build-logic") }
//                        includeBuild("../gundamhub-commons")
//   build.gradle.kts:    plugins { id("gundamhub.java-conventions") }

import com.github.spotbugs.snom.Confidence
import com.github.spotbugs.snom.Effort
import com.github.spotbugs.snom.SpotBugsTask

plugins {
    java
    checkstyle
    jacoco
    id("com.github.spotbugs")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:all,-processing,-serial", "-Werror"))
}

private val conventionResources = object {}.javaClass

checkstyle {
    toolVersion = "14.4.0"
    config = resources.text.fromString(
        conventionResources.getResource("/gundamhub/checkstyle.xml")!!.readText()
    )
    maxWarnings = 0
    maxErrors = 0
}

spotbugs {
    toolVersion = "4.10.5"
    effort = Effort.MAX
    reportLevel = Confidence.HIGH
    ignoreFailures = false
}

tasks.withType<SpotBugsTask>().configureEach {
    reports.create("html") { required = true }
}

jacoco {
    toolVersion = "0.8.16"
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    finalizedBy(tasks.named("jacocoTestReport"))
}

tasks.named<JacocoReport>("jacocoTestReport") {
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

tasks.named("check") {
    dependsOn(tasks.named("jacocoTestCoverageVerification"))
}
