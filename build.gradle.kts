plugins {
    java
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.lombok)
    alias(libs.plugins.git.properties)
}

group = "com.johndobie"
version = "0.0.1-SNAPSHOT"
description = "Spring Boot AI - a minimal Spring Boot service that echoes back a message"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform(libs.spring.boot.dependencies.bom))

    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.actuator)
    implementation(libs.spring.boot.starter.data.jpa)
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.micrometer.registry.prometheus)
    // runtimeOnly (not testImplementation): needed so `./gradlew bootRun` with
    // SPRING_PROFILES_ACTIVE=test can start against H2 without Docker, not just tests.
    runtimeOnly(libs.h2)

    testImplementation(platform(libs.spring.boot.dependencies.bom))
    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.webmvc.test)
    testImplementation(libs.spring.boot.resttestclient)
    testImplementation(libs.spring.boot.starter.restclient)
}

tasks.withType<Test> {
    useJUnitPlatform()
}

gitProperties {
    failOnNoGitDirectory = false
}
