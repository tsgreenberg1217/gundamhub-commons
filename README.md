# gundamhub-commons

Shared build setup and code for the GundamHub Java services, following the house
`backend-service-practices.md` spec. Three pieces:

| Piece | What it is |
|---|---|
| `gundamhub-platform` | The service BOM: imports Spring Boot 4.1.2, Spring AI 2.0.2 and Resilience4j 2.4.0, and pins the libraries those don't manage (ShedLock, federation, MapStruct, springdoc, MockWebServer). |
| `build-logic` | The `gundamhub.java-conventions` Gradle plugin: Java 21, compiler warnings as errors, Checkstyle with zero warnings, SpotBugs (max effort, high threshold), JaCoCo 80% line coverage gate on `check`. |
| `gundamhub-commons` | The library: `ResponseBody<T>` envelope, `ErrorCode` (`DOMAIN-SSEE`), `ServiceException` and subclasses, `BaseServiceExceptionHandler`, structured `EventLog`, Reactor Context `LogContext`, `RequestContextWebFilter` (auto-configured). |

## Using it from a service

The services live next to this repo in the GundamHub parent, so they use a Gradle composite build
instead of a published artifact.

```kotlin
// settings.gradle.kts
pluginManagement {
    includeBuild("../gundamhub-commons/build-logic")
}
includeBuild("../gundamhub-commons")
```

```kotlin
// build.gradle.kts
plugins {
    id("org.springframework.boot") version "4.1.2"
    id("gundamhub.java-conventions")
}

dependencies {
    implementation(platform("com.gundamhub:gundamhub-platform:0.1.0-SNAPSHOT"))
    annotationProcessor(platform("com.gundamhub:gundamhub-platform:0.1.0-SNAPSHOT"))
    implementation("com.gundamhub:gundamhub-commons:0.1.0-SNAPSHOT")
}
```

Then declare the one exception handler the spec requires:

```java
@RestControllerAdvice
public class ServiceExceptionHandler extends BaseServiceExceptionHandler {
}
```

Copy `lombok.config` into the service root.

## Error codes

`DOMAIN-SSEE`: three-letter domain, `SS` = HTTP status class (`04` or `05`), `EE` = sequence. Shared
codes are in `CommonErrorCodes` (`GEN-*`); each service adds its own `ErrorCodes` enum. The full catalog
is in `docs/contracts/errors.md` in the parent repo.

| Exception | Status | Code |
|---|---|---|
| `ServiceException` and subclasses | from the error code | from the error code |
| `ValidationException`, `@Valid` body, parameter constraints | 422 | `GEN-0403` or a domain code |
| Malformed body (`ServerWebInputException`) | 400 | `GEN-0401` |
| Missing header/param (`MissingRequestValueException`) | 400 | `GEN-0402` |
| No route (`ResponseStatusException` 404) | 404 | `GEN-0404` |
| Open circuit (`CallNotPermittedException`) | 503 | `GEN-0502` |
| Timeout (`TimeoutException`) | 503 | `GEN-0503` |
| Anything else | 500, generic message, stack trace logged | `GEN-0501` |

## Build

```bash
./gradlew build   # tests + Checkstyle + SpotBugs + 80% coverage gate
```
