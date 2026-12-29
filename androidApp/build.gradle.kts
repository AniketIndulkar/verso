import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices) apply false
}

val googleServicesFile = file("google-services.json")
val hasGoogleServices = googleServicesFile.exists() &&
    googleServicesFile.length() > 0 &&
    !googleServicesFile.readText().contains("\"current_key\": \"REPLACE_ME\"")

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.jsoup)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    implementation(libs.firebase.ai.ondevice)
    implementation(libs.firebase.appcheck.debug)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.functions)
    implementation(libs.mlkit.genai.prompt)
    implementation(libs.mlkit.genai.speech)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.mlkit.document.scanner)
    testImplementation(kotlin("test-junit"))
    testImplementation("junit:junit:4.13.2")
}

android {
    namespace = "dev.novanest.verso"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "dev.novanest.verso"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "HAS_FIREBASE", hasGoogleServices.toString())
    }
    buildFeatures {
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

// Apply only when a real google-services.json is present so CI and fresh clones build local-only.
if (hasGoogleServices) {
    apply(plugin = libs.plugins.googleServices.get().pluginId)
}
