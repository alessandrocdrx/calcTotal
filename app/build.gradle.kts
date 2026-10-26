plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.alessandro.tabuada"
    compileSdk = 35

    defaultConfig {
        // Identificador na Play Store: nunca muda depois da primeira publicação. Segue o padrão do
        // geoTotal (endereço do GitHub do autor). O pacote do código continua com.alessandro.tabuada.
        applicationId = "io.github.alessandrocdrx.calctotal"
        minSdk = 26
        targetSdk = 35
        // Para lançar: aumentar os dois e pôr [release] na mensagem do commit.
        versionCode = 1
        versionName = "1.0"
    }

    // Chave fixa para o APK de teste: assim cada APK novo instala por cima do
    // anterior sem precisar desinstalar (e sem perder as estatísticas).
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Chave de upload da Play Store. Vem das variáveis de ambiente, que o workflow preenche a
        // partir dos Secrets do GitHub. Nunca cai na chave de debug: sem a chave, o release sai sem
        // assinatura e o workflow de lançamento para com erro antes disso.
        val keystore = System.getenv("CALCTOTAL_KEYSTORE")?.let { file(it) }?.takeIf { it.exists() }
        if (keystore != null) {
            create("release") {
                storeFile = keystore
                storePassword = System.getenv("CALCTOTAL_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("CALCTOTAL_KEY_ALIAS")
                keyPassword = System.getenv("CALCTOTAL_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8 encolhe o app (tira código não usado das bibliotecas).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                // grava as screenshots em app/build/outputs/roborazzi
                it.systemProperty("roborazzi.test.record", "true")
                System.getenv("ROBOLECTRIC_REPO")?.let { url -> it.systemProperty("robolectric.dependency.repo.url", url) }
                it.maxHeapSize = "2g"
            }
        }
    }
    buildFeatures {
        compose = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    // Testes de interface no JVM (sem emulador): Robolectric roda o app, Compose testa as telas
    // e Roborazzi grava screenshots de cada tela para conferir o layout.
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit-ktx:1.2.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.40.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.40.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
