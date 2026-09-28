plugins {
    java
    application
}

group = "edu.njit.syv4"
version = "1.0.0"

repositories {
    mavenCentral()
}

// Course code lives in top-level folders named after their Java packages
// (Project/Server/Server.java is package Project.Server), so the source sets
// point at those folders instead of the usual src/main/java.
sourceSets {
    main {
        java {
            setSrcDirs(listOf("."))
            include("Project/**")
        }
        resources { setSrcDirs(emptyList<String>()) }
    }
    // Weekly homework and the course reference project: compiled on every build
    // so they can't silently break again, but not packaged into the game jar.
    create("homework") {
        java {
            setSrcDirs(listOf("."))
            include("M2/**", "M3/**", "M4/**", "M5/**", "NDFF/**", "Hello.java")
        }
        resources { setSrcDirs(emptyList<String>()) }
    }
    test {
        java { setSrcDirs(listOf("tests")) }
        resources { setSrcDirs(emptyList<String>()) }
    }
}

dependencies {
    implementation("com.formdev:flatlaf:3.7.2")

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 22
    options.encoding = "UTF-8"
}

application {
    mainClass = "Project.Launcher"
}

tasks.register<JavaExec>("server") {
    group = "application"
    description = "Runs the game server (use -Pport=3000 to pick the port)."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "Project.Server.Server"
    args(project.findProperty("port")?.toString() ?: "3000")
}

tasks.register<JavaExec>("client") {
    group = "application"
    description = "Opens the game client window."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "Project.Client.ClientUI"
}

// Single runnable jar: `java -jar build/libs/rps-arena.jar` (client) or `... server [port]`.
tasks.jar {
    archiveFileName = "rps-arena.jar"
    manifest { attributes("Main-Class" to "Project.Launcher") }
    from(configurations.runtimeClasspath.map { deps -> deps.map { if (it.isDirectory) it else zipTree(it) } })
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/versions/*/module-info.class")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

tasks.check {
    dependsOn(tasks.named("homeworkClasses"))
}
