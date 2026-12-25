plugins {
    id("java")
    id("application")
    id("org.openjfx.javafxplugin") version "0.1.0"
    id("org.springframework.boot") version "3.5.7"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

javafx {
    version = "25"
    modules = listOf("javafx.controls")
}

application {
    mainClass.set("app.MainApp")
}

springBoot {
    mainClass.set("app.ServerApp")
}

tasks.register<JavaExec>("runServer") {
    group = "application"
    description = "Запускает REST-сервер бронирований"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("app.ServerApp")
}

tasks.register<JavaExec>("runClient") {
    group = "application"
    description = "Запускает JavaFX REST-клиент"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("app.MainApp")
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<JavaExec>().configureEach {
    systemProperty("file.encoding", "UTF-8")
    systemProperty("api.base-url", System.getProperty("api.base-url", "http://localhost:8080"))
}
