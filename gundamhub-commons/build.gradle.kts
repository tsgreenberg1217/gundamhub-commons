plugins {
    `java-library`
    id("gundamhub.java-conventions")
}

description = "Shared GundamHub service code: response envelope, exceptions, error handling, structured logging."

dependencies {
    api(platform(project(":gundamhub-platform")))
    annotationProcessor(platform(project(":gundamhub-platform")))

    // Types that appear in this library's public API.
    api("org.springframework:spring-web")
    api("io.projectreactor:reactor-core")
    api("com.fasterxml.jackson.core:jackson-annotations")
    api("io.github.resilience4j:resilience4j-circuitbreaker")

    implementation("tools.jackson.core:jackson-databind")
    implementation("org.slf4j:slf4j-api")

    // Present in every consuming Spring Boot service; only needed here to compile the auto-configuration.
    compileOnly("org.springframework.boot:spring-boot-autoconfigure")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux")
    testImplementation("org.springframework.boot:spring-boot-starter-validation")
    testImplementation("io.projectreactor:reactor-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
