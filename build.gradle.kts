import com.diffplug.spotless.LineEnding

plugins { id("com.diffplug.spotless") version "7.2.1" }

repositories { mavenCentral() }

val eclipseFormatter = file("gradle/eclipse-formatter.xml")
val javaModule = "libBpsQueuedWriter"

spotless {
    lineEndings = LineEnding.UNIX
    val ratchetFromProp = (findProperty("ratchetFrom") as String?)?.trim()
    if (!ratchetFromProp.isNullOrEmpty()) {
        ratchetFrom(ratchetFromProp)
    }
    java {
        target("$javaModule/src/**/*.java")
        targetExclude("**/build/**", "**/bin/**")
        toggleOffOn()
        importOrder("java", "javax", "", "\\#")
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
        eclipse("4.35").configFile(eclipseFormatter)
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**", "**/bin/**")
        trimTrailingWhitespace()
        endWithNewline()
        ktfmt().kotlinlangStyle().configure {
            it.setMaxWidth(120)
            it.setBlockIndent(4)
            it.setContinuationIndent(4)
        }
    }
}

tasks.register("format") {
    group = "formatting"
    description = "Applies Java and Kotlin Gradle script formatting (Spotless)"
    dependsOn("spotlessApply")
}

tasks.register("formatCheck") {
    group = "verification"
    description = "Fails if Java or Kotlin Gradle scripts are not formatted"
    dependsOn("spotlessCheck")
}

tasks.register("verifyLib") {
    group = "verification"
    description = "Compiles and assembles $javaModule"
    dependsOn(":$javaModule:build")
}

tasks.register("ci") {
    group = "verification"
    description = "CI entry point. Runs multiple checks in one Gradle invocation"
    dependsOn("formatCheck", "verifyLib")
}
