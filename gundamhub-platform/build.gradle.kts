// The GundamHub service BOM (backend-service-practices.md section 1): every service imports this
// platform instead of pinning versions itself. Versions were checked in Phase 0 (2026-11-17);
// see docs/contracts/versions.md in the parent repo for the reasoning behind each pin.
plugins {
    `java-platform`
}

javaPlatform {
    allowDependencies()
}

dependencies {
    api(platform("org.springframework.boot:spring-boot-dependencies:4.1.2"))
    api(platform("org.springframework.ai:spring-ai-bom:2.0.2"))
    api(platform("io.github.resilience4j:resilience4j-bom:2.4.0"))

    constraints {
        // Not in the 2.4.0 resilience4j BOM (resilience4j issue #2423), so pinned here.
        api("io.github.resilience4j:resilience4j-spring-boot4:2.4.0")

        // ShedLock 7.x supports Spring 7 / Boot 4. Lock reactive jobs programmatically, not with
        // @SchedulerLock (see docs/contracts/scheduled-jobs.md).
        api("net.javacrumbs.shedlock:shedlock-spring:7.11.0")
        api("net.javacrumbs.shedlock:shedlock-provider-redis-spring:7.11.0")

        // GraphQL federation: 6.x matches graphql-java 25 (Boot 4.1.2). 7.x needs graphql-java 26.
        api("com.apollographql.federation:federation-graphql-java-support:6.2.1")
        api("com.graphql-java:graphql-java-extended-scalars:24.0")

        // Mapping and API docs.
        api("org.mapstruct:mapstruct:1.6.3")
        api("org.mapstruct:mapstruct-processor:1.6.3")
        api("org.springdoc:springdoc-openapi-starter-webflux-ui:3.2.0")

        // Testing.
        // Lombok, Testcontainers, Jackson and Kotlin versions come from Spring Boot's BOM.
        api("com.squareup.okhttp3:mockwebserver3:5.5.1")
        api("com.squareup.okhttp3:mockwebserver3-junit5:5.5.1")
    }
}
