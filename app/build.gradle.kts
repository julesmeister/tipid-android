plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.apollo)
}

android {
    namespace = "com.julesmeister.tipid"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.julesmeister.tipid"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        manifestPlaceholders["appAuthRedirectScheme"] = "tipid"

        buildConfigField(
            "String",
            "GRAPHQL_BASE_URL",
            "\"https://ti-21665fb7d85344e290d51f686dc5d06a.ecs.ap-southeast-1.on.aws/graphql\""
        )
        buildConfigField(
            "String",
            "COGNITO_CLIENT_ID",
            "\"6210034sbojv4bsj5nh3g7lmkq\""
        )
        buildConfigField(
            "String",
            "COGNITO_DOMAIN",
            "\"https://ap-southeast-136e2rlac6.auth.ap-southeast-1.amazoncognito.com\""
        )
        buildConfigField(
            "String",
            "COGNITO_REDIRECT_URI",
            "\"tipid://auth/callback\""
        )
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf(
                    "androidx.**",
                    "kotlin.**",
                    "kotlinx.**"
                )
            }
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    coreLibraryDesugaring(libs.android.desugar.jdk.libs)

    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.apollo.runtime)
    implementation(libs.appauth.library)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.room.testing)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

apollo {
    service("tipid") {
        packageName.set("com.julesmeister.tipid.graphql")
        schemaFiles.from(
            file("src/main/graphql/schema.graphqls")
        )
    }
}