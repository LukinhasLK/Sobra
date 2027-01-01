import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// ---- Endereço da API na versão de produção (release) ----
// Vem da propriedade SOBRA_API_URL, que pode ficar em ~/.gradle/gradle.properties (fora do Git),
// no gradle.properties do projeto ou na linha de comando: ./gradlew bundleRelease -PSOBRA_API_URL=https://...
// `providers.gradleProperty` é "preguiçoso" (parecido com um Supplier do Java): só lê quando alguém pede.
val sobraApiUrl: Provider<String> = providers.gradleProperty("SOBRA_API_URL")

// Sem a propriedade, a release compila com este endereço impossível (.invalid nunca existe),
// mas a tarefa checkReleaseApiUrl (lá embaixo) barra o empacotamento antes de gerar o APK/AAB.
val missingApiUrl = "https://sobra-api-url-nao-definida.invalid/api/v1"

// ---- Assinatura da release ----
// keystore.properties fica na raiz do repositório e NUNCA vai para o Git (está no .gitignore).
// Modelo: keystore.properties.example. Sem o arquivo, a release sai sem assinatura
// (o "Generate Signed Bundle" do Android Studio continua funcionando).
val keystoreFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

android {
    namespace = "com.unasp.sobra"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.unasp.sobra"
        minSdk = 26
        targetSdk = 37
        // Cada envio para o Google Play precisa de um versionCode MAIOR que o anterior (some +1).
        // O versionName é o que a pessoa vê na loja e em Perfil > Sobre.
        versionCode = 2
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // 10.0.2.2 = o computador visto de dentro do emulador; 8084 é a porta do back end local.
            // HTTP sem criptografia só é liberado na debug (src/debug/res/xml/network_security_config.xml).
            val debugApiUrl = "http://10.0.2.2:8084/api/v1"
            buildConfigField("String", "API_BASE_URL", "\"$debugApiUrl\"")
        }
        release {
            // R8 encolhe e ofusca o código; isShrinkResources tira imagens e textos que ninguém usa.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val releaseApiUrl = sobraApiUrl.orElse(missingApiUrl).get().trim()
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiUrl\"")
            if (keystoreFile.exists()) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true // gera a classe BuildConfig (com API_BASE_URL)
    }
    testOptions {
        unitTests {
            // Robolectric precisa dos recursos (strings, fontes, imagens) para desenhar as telas.
            isIncludeAndroidResources = true
            all {
                // Capturas de tela (ScreenshotTest): Roborazzi grava o PNG em vez de comparar.
                it.systemProperty("roborazzi.test.record", "true")
                // Pasta de saída; troque com -Psobra.screenshots.dir=... (ex.: docs/redesign/depois).
                val screenshotsDir = providers.gradleProperty("sobra.screenshots.dir")
                    .map { dir -> rootProject.file(dir).absolutePath }
                    .orElse(layout.buildDirectory.dir("screenshots").map { dir -> dir.asFile.absolutePath })
                it.systemProperty("sobra.screenshots.dir", screenshotsDir.get())
                it.maxHeapSize = "2g"
            }
        }
    }
}

// Confere o SOBRA_API_URL só quando a release vai ser empacotada (assembleRelease/bundleRelease).
// Builds de debug, testes e lint não passam por aqui, então continuam funcionando sem a propriedade.
val checkReleaseApiUrl by tasks.registering {
    description = "Confere se SOBRA_API_URL foi definida (e usa https) antes de gerar a release."
    val url = sobraApiUrl // captura só o Provider (compatível com o configuration cache)
    doFirst {
        val value = url.orNull?.trim()
        if (value.isNullOrEmpty()) {
            throw GradleException(
                "SOBRA_API_URL não definida: a versão release precisa do endereço da API de produção.\n" +
                    "Defina em ~/.gradle/gradle.properties (SOBRA_API_URL=https://seu-servidor/api/v1)\n" +
                    "ou rode: ./gradlew bundleRelease -PSOBRA_API_URL=https://seu-servidor/api/v1",
            )
        }
        if (!value.startsWith("https://")) {
            throw GradleException(
                "SOBRA_API_URL precisa começar com https:// (a release não aceita HTTP sem criptografia). Valor atual: $value",
            )
        }
    }
}
tasks.matching {
    it.name in setOf("assembleRelease", "bundleRelease", "packageRelease", "packageReleaseBundle")
}.configureEach { dependsOn(checkReleaseApiUrl) }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.work.runtime.ktx)
    testImplementation(libs.junit)
    // Capturas de tela das telas (ScreenshotTest): Compose desenhado no JVM via Robolectric + Roborazzi.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}