plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val supabaseUrl = providers.gradleProperty("SUPABASE_URL")
    .orElse(providers.environmentVariable("SUPABASE_URL"))
    .orNull.orEmpty()
val supabasePublishableKey = providers.gradleProperty("SUPABASE_PUBLISHABLE_KEY")
    .orElse(providers.environmentVariable("SUPABASE_PUBLISHABLE_KEY"))
    .orNull.orEmpty()

// AUREX release identity: the keystore is injected by CI and never committed.
val aurexKeystoreFile = file("aurex-release-key.p12")
val aurexStorePassword = System.getenv("AUREX_STORE_PASSWORD").orEmpty()
val aurexKeyAlias = System.getenv("AUREX_KEY_ALIAS").orEmpty()
val aurexKeyPassword = System.getenv("AUREX_KEY_PASSWORD").orEmpty()
val aurexSigningConfigured = aurexKeystoreFile.isFile &&
    aurexStorePassword.isNotBlank() && aurexKeyAlias.isNotBlank() && aurexKeyPassword.isNotBlank()

fun buildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Keep transitive Lifecycle artifacts aligned with the stable 2.9.x line.
// Newer 2.11.x artifacts require AGP 9 / API 37, outside this project's toolchain.
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "androidx.lifecycle") {
            useVersion("2.9.4")
            because("AUREX currently builds with AGP 8.10.x and compileSdk 36")
        }
    }
}

android {
    namespace = "com.novapay.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.novapay.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.3.0"

        buildConfigField("String", "SUPABASE_URL", buildConfigString(supabaseUrl))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", buildConfigString(supabasePublishableKey))
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    signingConfigs {
        if (aurexSigningConfigured) {
            create("aurexRelease") {
                storeFile = aurexKeystoreFile
                storeType = "PKCS12"
                storePassword = aurexStorePassword
                keyAlias = aurexKeyAlias
                keyPassword = aurexKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            // CI debug APKs use the same permanent identity as future updates.
            if (aurexSigningConfigured) {
                signingConfig = signingConfigs.getByName("aurexRelease")
            }
        }
        getByName("release") {
            if (aurexSigningConfigured) {
                signingConfig = signingConfigs.getByName("aurexRelease")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Pair Supabase 3.5.0 with Kotlin 2.2.21 as in the official Android quickstart.
    implementation(platform("io.github.jan-tennert.supabase:bom:3.5.0"))
    implementation("io.github.jan-tennert.supabase:auth-kt")
    implementation("io.github.jan-tennert.supabase:postgrest-kt")
    implementation("io.ktor:ktor-client-android:3.0.3")

    testImplementation("junit:junit:4.13.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
