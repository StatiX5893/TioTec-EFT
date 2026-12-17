// Configura la compilación de la app, sus bibliotecas y sus pruebas.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Lee de gradle.properties la dirección de la API de consejos.
val consejosUrl = providers.gradleProperty("tiotecConsejosUrl").orElse("")

android {
    // Define el paquete de los archivos generados y la versión de SDK usada al compilar.
    namespace = "com.example.tiotecpreventivo"
    compileSdk {
        version = release(37)
    }

    // Comparte estos datos entre la versión de pruebas y la de entrega.
    defaultConfig {
        applicationId = "com.example.tiotecpreventivo"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        // Las dos variantes consultan los servicios locales desde el emulador.
        buildConfigField("String", "EVALUACIONES_URL", "\"http://10.0.2.2:8081/\"")
        buildConfigField("String", "PLAN_URL", "\"http://10.0.2.2:8082/\"")
        // Prepara la dirección para que Gradle pueda escribirla como texto en BuildConfig.
        val endpoint = consejosUrl.get().trim().replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "CONSEJOS_URL", "\"$endpoint\"")
    }

    buildTypes {
        debug {
            // Activa la medición de cobertura de las pruebas unitarias en debug.
            enableUnitTestCoverage = true
        }
        release {
            // Deja instalar la versión de entrega junto a la de pruebas.
            applicationIdSuffix = ".entrega"
            // Conserva el código del APK de entrega sin optimizar.
            optimization {
                enable = false
            }
        }
    }
    // Usa Java 11 como nivel del código Java y de sus archivos compilados.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    // Genera BuildConfig y permite usar Jetpack Compose en la app.
    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {
    // Bibliotecas para navegar, guardar datos y programar recordatorios.
    implementation("androidx.navigation:navigation-compose:2.9.8")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    // Retrofit consulta las API y Gson convierte el JSON.
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    // Usa versiones de Compose que son compatibles entre sí.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // JUnit ejecuta las pruebas locales. El visor de diseño se usa en debug.
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
