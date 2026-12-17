import java.util.Properties

plugins {
    id("com.android.application")
}

val keystoreFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

android {
    namespace = "com.parallax.selfcalling"
    compileSdk = 37
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.parallax.selfcalling"
        minSdk = 23
        targetSdk = 37
        versionCode = 10
        versionName = "1.7.1"
    }

    signingConfigs {
        create("release") {
            if (keystoreFile.exists()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystoreFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
    }

    // F-Droid builds with `gradle: [fdroid]`, which selects this flavor by name,
    // so first-party variants need explicit flavors too.
    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
        }
        create("fdroid") {
            dimension = "distribution"
        }
    }

    testOptions {
        unitTests {
            // Framework stubs return defaults instead of throwing, so code paths
            // that construct plain framework objects (e.g. Intents) can be
            // exercised on the JVM. Everything with real behaviour comes from
            // the test doubles in app/src/test.
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    // Test-only dependencies: the app itself stays dependency-free. The real
    // org.json implementation replaces the stubbed android.jar one so JSON
    // persistence code can be exercised on the JVM.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
