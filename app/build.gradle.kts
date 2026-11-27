import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization) // génère la conversion JSON des classes @Serializable
}

// Réglages locaux (jamais commités) : adresse de l'API et compte de test. Voir doc/api-locale.md.
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

/** Valeur de local.properties, écrite comme une chaîne Java pour BuildConfig. */
fun localString(key: String, default: String = ""): String {
    val value = localProperties.getProperty(key) ?: default
    return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}

android {
    namespace = "com.example.emploigo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.emploigo"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 10.0.2.2 = le PC vu depuis l'émulateur Android.
        buildConfigField("String", "API_BASE_URL", localString("emploigo.api.url", "http://10.0.2.2:3000/api/"))
        // Compte de test : vide par défaut. Vide => l'app utilise les fausses données.
        buildConfigField("String", "DEV_LOGIN", "\"\"")
        buildConfigField("String", "DEV_PASSWORD", "\"\"")
    }

    buildTypes {
        debug {
            // Le compte de test n'existe que dans les builds debug, jamais en release.
            buildConfigField("String", "DEV_LOGIN", localString("emploigo.dev.login"))
            buildConfigField("String", "DEV_PASSWORD", localString("emploigo.dev.password"))
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true // génère la classe BuildConfig (API_BASE_URL, DEV_LOGIN...)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)   // collectAsStateWithLifecycle
    implementation(libs.androidx.lifecycle.viewmodel.compose) // viewModel(factory = ...)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test) // runTest, setMain : tester les coroutines
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    // Client HTTP Ktor (moteur OkHttp) + lecture du JSON avec kotlinx.serialization.
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
}