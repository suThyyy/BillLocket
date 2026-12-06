plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.jetbrains.kotlin.plugin.compose)
    id("com.google.devtools.ksp")
    id("androidx.room")
    // id("kotlin-kapt")
    id("com.google.dagger.hilt.android")
    alias(libs.plugins.secrets.gradle.plugin)
    alias(libs.plugins.androidx.baselineprofile)
}

// FCM is plugged in later: without app/google-services.json the build stays green and push reports "not configured".
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.billlocket.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.billlocket.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        buildConfigField("boolean", "PERF_DEFAULTS_ON", "true")
        manifestPlaceholders["perfControlLabel"] = "BillLocket Perf"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

    }

    buildTypes {
        release {
            // -PperfNoMinify=true builds release/benchmark without R8 to measure its contribution.
            val minify = !project.hasProperty("perfNoMinify")
            isMinifyEnabled = minify
            isShrinkResources = minify
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        // Release-like build for Macrobenchmark (docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md).
        // Same applicationId as debug/release: content-provider authorities are hard-coded.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
        // "Before" app for the side-by-side demo: installs next to benchmark, R8 off, every PerfFlags off.
        create("before") {
            initWith(getByName("benchmark"))
            applicationIdSuffix = ".before"
            isMinifyEnabled = false
            isShrinkResources = false
            buildConfigField("boolean", "PERF_DEFAULTS_ON", "false")
            manifestPlaceholders["perfControlLabel"] = "Perf (Trước)"
        }
    }
    sourceSets {
        // Shared perf tooling (dataset generator + seed activity); never part of release.
        getByName("debug").java.srcDir("src/perf/java")
        getByName("benchmark").java.srcDir("src/perf/java")
        // Cleartext config for the dev backend, referenced by src/benchmark/AndroidManifest.xml.
        getByName("benchmark").res.srcDir("src/perf/res")
        getByName("before").apply {
            java.srcDir("src/perf/java")
            res.srcDir("src/perf/res")
            manifest.srcFile("src/benchmark/AndroidManifest.xml")
        }
        // Baseline Profile generation runs on the plugin's non-minified copy of release; it needs the seeder.
        maybeCreate("nonMinifiedRelease").apply {
            java.srcDir("src/perf/java")
            res.srcDir("src/perf/res")
            manifest.srcFile("src/benchmark/AndroidManifest.xml")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// N4: ./gradlew :app:compileDebugKotlin -PcomposeReports=true [-PcomposeStrongSkipping=false]
if (providers.gradleProperty("composeReports").orNull == "true") {
    composeCompiler {
        reportsDestination = layout.buildDirectory.dir("compose_compiler")
        metricsDestination = layout.buildDirectory.dir("compose_compiler")
        if (providers.gradleProperty("composeStrongSkipping").orNull == "false") {
            featureFlags.add(org.jetbrains.kotlin.compose.compiler.gradle.ComposeFeatureFlag.StrongSkipping.disabled())
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    // compose platform
    implementation(platform(libs.androidx.compose.bom))

    // ui, preview & material
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.tracing.ktx)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.exifinterface)

    ksp(libs.hilt.android.compiler)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.androidx.core.splashscreen)
    implementation(libs.coil.compose)

    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.maps.compose)
    implementation(libs.mlkit.image.labeling)
    implementation(libs.okhttp)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.json)
    testImplementation(libs.androidx.paging.testing)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.androidx.navigation.testing)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.paging.testing)

    // debug libraries
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

baselineProfile {
    mergeIntoMain = true
    // Generation needs a device; never run it implicitly from assembleRelease.
    automaticGenerationDuringBuild = false
}

secrets {
    propertiesFileName = "secrets.properties"
    defaultPropertiesFileName = "local.defaults.properties"
}
