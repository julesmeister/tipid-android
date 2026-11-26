plugins {
    kotlin("jvm") version "2.2.10"
}

group = "com.julesmeister.tipid.buildlogic"
version = "1.0.0"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(17)
}