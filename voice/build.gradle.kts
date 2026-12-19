plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ro.aurasj.luma.voice"
    compileSdk = 35
    defaultConfig {
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    flavorDimensions += "command"
    productFlavors {
        for (command in listOf("ON", "OFF")) {
            create(command.lowercase()) {
                dimension = "command"
                applicationId = "ro.aurasj.luma.${command.lowercase()}"
                manifestPlaceholders["label"] = "Luma $command"
                resValue("color", "lamp", if (command == "ON") "#FFD587" else "#98A0AF")
                buildConfigField("String", "COMMAND", "\"$command\"")
            }
        }
    }
}
