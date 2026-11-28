plugins { kotlin("jvm") version "2.2.10" }
repositories { mavenCentral() }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
sourceSets {
    main {
        kotlin.srcDir("../../app/src/main/java")
        kotlin.include("in/tapsaath/domain/**", "in/tapsaath/voice/VoiceCommandParser.kt", "in/tapsaath/data/DemoWorkflowRepository.kt")
    }
    test { kotlin.srcDir("../../app/src/test/java") }
}
dependencies { testImplementation("junit:junit:4.13.2") }
tasks.test { testLogging { events("passed", "failed", "skipped") } }
