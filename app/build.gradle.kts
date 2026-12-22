plugins {
    id("com.android.application")
}

android {
    namespace = "br.luan.coletas"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.luan.coletas"
        minSdk = 30
        targetSdk = 34
        versionCode = 14
        versionName = "2.5.0"
    }

    // Chave fixa das versões publicadas, vinda do ambiente (docs/ASSINATURA.md).
    val storeFromEnv = System.getenv("SIGNING_STORE_FILE")
    signingConfigs {
        if (storeFromEnv != null) {
            create("release") {
                storeFile = file(storeFromEnv)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
        }
    }
    // As telas são abertas e fotografadas nos testes (app/build/screenshots).
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        // O alvo é um aparelho com Android 14 e o app não é distribuído pela Play Store.
        disable += "ExpiredTargetSdkVersion"
    }
}

dependencies {

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.15.1")
}
