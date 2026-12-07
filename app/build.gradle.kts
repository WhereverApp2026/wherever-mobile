import io.gitlab.arturbosch.detekt.Detekt
import java.net.URI
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kover)
    alias(libs.plugins.cyclonedx)
}

// Firebase (specs/nv-46): `google-services.json` va en app/ y no se sube a Git (constitución §6).
// Sin el archivo (CI, equipos sin configurar) la app compila sin Firebase y simplemente no recibe push.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
} else {
    logger.warn("app/google-services.json no existe: la app compila sin notificaciones push (specs/nv-46).")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}
val configuredApiBaseUrl: String? = localProperties.getProperty("API_BASE_URL")
val stagingApiBaseUrl: String = providers.gradleProperty("wherever.stagingApiBaseUrl").get()

// Llave publicable de Stripe (specs/nv-68 §5): `local.properties` o variable de entorno, nunca en el repo.
// Vacía = la app compila y avisa que el pago no está disponible. Solo modo de prueba hasta su propia revisión.
val stripePublishableKey: String = localProperties.getProperty("STRIPE_PUBLISHABLE_KEY")
    ?: System.getenv("WHEREVER_STRIPE_PUBLISHABLE_KEY").orEmpty()

/** Falla al configurar con cualquier llave que no sea `pk_test_`: `pk_live` y las secretas no entran a la app. */
fun checkedStripeKey(key: String): String {
    require(key.isEmpty() || Regex("pk_test_[0-9A-Za-z]+").matches(key)) {
        "STRIPE_PUBLISHABLE_KEY debe ser una llave publicable de prueba (pk_test_…)"
    }
    return key
}

// ID de cliente OAuth **web** de Google (specs/nv-70 §5): el `aud` que valida `POST /auth/google` en el backend.
// `local.properties` o variable de entorno, nunca en el repo. Vacío = la app compila y «Continuar con Google» avisa
// que no está disponible. `GOOGLE_WEB_CLIENT_ID_RELEASE` permite otro proyecto para release; si falta, usa el mismo.
val googleWebClientIdDebug: String = localProperties.getProperty("GOOGLE_WEB_CLIENT_ID")
    ?: System.getenv("WHEREVER_GOOGLE_WEB_CLIENT_ID").orEmpty()
val googleWebClientIdRelease: String = localProperties.getProperty("GOOGLE_WEB_CLIENT_ID_RELEASE")
    ?: System.getenv("WHEREVER_GOOGLE_WEB_CLIENT_ID_RELEASE")
    ?: googleWebClientIdDebug

/** Falla al configurar con algo que no sea un ID de cliente OAuth (`<número>-<id>.apps.googleusercontent.com`). */
fun checkedGoogleClientId(id: String): String {
    require(id.isEmpty() || Regex("""[0-9]+-[0-9a-z]+\.apps\.googleusercontent\.com""").matches(id)) {
        "GOOGLE_WEB_CLIENT_ID debe ser un ID de cliente OAuth web (…apps.googleusercontent.com)"
    }
    return id
}

/** Falla al configurar si la URL rompe la regla de solo HTTPS (constitución §6) o la de Retrofit (barra final). */
fun checkedApiBaseUrl(url: String): String {
    require(url.startsWith("https://") && url.endsWith("/")) {
        "API_BASE_URL debe usar https:// y terminar en /: $url"
    }
    return url
}

android {
    namespace = "com.wherever.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.wherever.mobile"
        minSdk = 26
        targetSdk = 36
        versionCode = 9
        versionName = "0.7.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "TERMS_VERSION", "\"2026-10\"")
        // Zona de respaldo de Inicio sin ubicación: `GET /inicio` exige lat y lng (specs/nv-47 §3).
        // Centro de CDMX, donde está la semilla del backend. No es un dato personal.
        buildConfigField("double", "FALLBACK_LAT", "19.4326")
        buildConfigField("double", "FALLBACK_LNG", "-99.1332")
        // Huella SHA-256 del certificado de firma de release (sin dos puntos). Vacía = no se comprueba la firma
        // (debug y builds sin firmar). Llega por variable de entorno, como la firma (specs/nv-41).
        buildConfigField("String", "RELEASE_CERT_SHA256", "\"${System.getenv("WHEREVER_CERT_SHA256").orEmpty()}\"")
        // Igual en debug y release mientras Stripe siga en modo de prueba (specs/nv-68 §2, no-alcance).
        buildConfigField("String", "STRIPE_PUBLISHABLE_KEY", "\"${checkedStripeKey(stripePublishableKey)}\"")
        // Host de los enlaces de plan (`{APP_LINK_BASE}/plan#codigo=…`): el de la API que usan debug y release
        // (la de local.properties o, si falta, la de staging; specs/nv-75).
        manifestPlaceholders["appLinkHost"] =
            URI(checkedApiBaseUrl(listOfNotNull(configuredApiBaseUrl, stagingApiBaseUrl).first())).host
    }

    // Firma de release solo por variables de entorno; sin ellas el APK sale sin firmar (specs/nv-41).
    // El keystore y sus contraseñas nunca entran al repositorio (constitución §6).
    val releaseKeystore = System.getenv("WHEREVER_KEYSTORE_PATH")
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("WHEREVER_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("WHEREVER_KEY_ALIAS")
                keyPassword = System.getenv("WHEREVER_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${checkedApiBaseUrl(configuredApiBaseUrl ?: stagingApiBaseUrl)}\""
            )
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${checkedGoogleClientId(googleWebClientIdDebug)}\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
            buildConfigField(
                "String",
                "API_BASE_URL",
                // Sin URL de producción todavía: release usa la de staging, igual que debug (specs/nv-40).
                "\"${checkedApiBaseUrl(configuredApiBaseUrl ?: stagingApiBaseUrl)}\""
            )
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${checkedGoogleClientId(googleWebClientIdRelease)}\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        // Robolectric necesita los recursos (fuentes, textos) para dibujar las capturas.
        unitTests.isIncludeAndroidResources = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // MigrationTestHelper lee los esquemas exportados de Room como assets de androidTest (AGENTS.md §7).
    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")

    lint {
        warningsAsErrors = true
        abortOnError = true
        // Avisos de "hay versión nueva": dependen de la fecha, no del código. Las actualiza Dependabot.
        // OldTargetApi: targetSdk 36 es decisión del equipo hasta tener SDK 37 en todos los equipos (AGENTS.md §5).
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom("src/main/java", "src/test/java", "src/androidTest/java")
}

// detekt 1.23 toma por defecto la versión del JDK de Gradle y no acepta las mayores a 22.
// Límite conocido: además, no corre sobre JDK 25; usar JDK 17-22 para esta tarea (ver Memoria.md).
tasks.withType<Detekt>().configureEach {
    jvmTarget = "17"
    // Las reglas propias se prueban antes de usarse.
    dependsOn(":detekt-rules:test")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Cobertura (constitución §7, specs/nv-39 §3.3): `koverVerifyDebug` falla bajo el 45 % de líneas.
kover {
    reports {
        filters {
            excludes {
                // Código generado por Hilt, Room, Compose y AGP: no lo escribimos nosotros.
                classes(
                    "*_Factory",
                    "*_Factory\$*",
                    "*_MembersInjector",
                    "*_HiltModules*",
                    "*_GeneratedInjector",
                    "Hilt_*",
                    "*.Hilt_*",
                    "dagger.hilt.*",
                    "hilt_aggregated_deps.*",
                    "*_Impl",
                    "*_Impl\$*",
                    "*.BuildConfig",
                    "*ComposableSingletons*"
                )
                // Las pantallas Compose se prueban con Compose Testing en `connectedDebugAndroidTest`, no en la JVM.
                annotatedBy("androidx.compose.runtime.Composable", "androidx.compose.ui.tooling.preview.Preview")
            }
        }
        verify {
            rule("Cobertura de líneas (constitución §7)") {
                minBound(45)
            }
        }
    }
}

dependencies {
    // Regla HardcodedDesignValue (docs/diseno.md).
    detektPlugins(project(":detekt-rules"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    ksp(libs.hilt.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.zxing.core)
    implementation(libs.zxing.android.embedded)
    implementation(libs.androidx.biometric)
    implementation(libs.sqlcipher.android)
    implementation(libs.osmdroid.android)
    implementation(libs.stripe.paymentsheet)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.konsist)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.okhttp.tls)
    testImplementation(libs.kotlinx.coroutines.test)
    // Pruebas de captura de pantalla (specs/nv-55): Robolectric dibuja y Roborazzi compara con src/test/screenshots.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.konsist)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.okhttp.tls)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// El agente de ByteBuddy que trae MockK (misma versión que resuelve el classpath de pruebas).
val byteBuddyAgent: Configuration by configurations.creating {
    isCanBeConsumed = false
}
dependencies {
    byteBuddyAgent(libs.mockk)
}

// Capturas (specs/nv-55): por defecto se comparan con src/test/screenshots y la prueba falla si cambian.
// Para grabarlas de nuevo, a propósito: ./gradlew testDebugUnitTest -Proborazzi.record=true
tasks.withType<Test>().configureEach {
    val record = providers.gradleProperty("roborazzi.record").orNull == "true"
    systemProperty(if (record) "roborazzi.test.record" else "roborazzi.test.verify", "true")
    // MockK necesita el agente de ByteBuddy. Cargarlo al vuelo (attach) truena en algunos Windows
    // («Could not self-attach to current VM», o la JVM se cae en VirtualMachineImpl.enqueue): se
    // carga al arrancar con -javaagent, que funciona igual en Linux (CI) y en Windows.
    val agent = byteBuddyAgent.filter { it.name.startsWith("byte-buddy-agent") }
    jvmArgumentProviders.add(CommandLineArgumentProvider { agent.files.map { "-javaagent:${it.absolutePath}" } })
}

// SBOM CycloneDX (specs/nv-39 §2.7): solo lo que viaja en el APK de release, sin pruebas ni herramientas.
tasks.named<org.cyclonedx.gradle.CyclonedxDirectTask>("cyclonedxDirectBom") {
    includeConfigs.set(listOf("releaseRuntimeClasspath"))
    projectType.set(org.cyclonedx.model.Component.Type.APPLICATION)
}
