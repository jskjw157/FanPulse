import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp")
    id("dagger.hilt.android.plugin")
    id("com.google.gms.google-services")
}

val basePackage = "com.aos.fanpulse"
val stagingConfig = providers.fileContents(
    layout.projectDirectory.file("src/staging/google-services.json")
).asText.orNull?.let { JsonSlurper().parseText(it) as Map<*, *> }

// A separate OAuth project cannot register the same Android package and signing key twice.
val hasStagingPackage = (stagingConfig?.get("client") as? List<*>)?.any { client ->
    val info = (client as? Map<*, *>)?.get("client_info") as? Map<*, *>
    val androidInfo = info?.get("android_client_info") as? Map<*, *>
    androidInfo?.get("package_name") == "$basePackage.staging"
} == true

// Some projects have several Web clients. Only override the generated ID when explicitly configured.
val stagingWebClientId = providers.gradleProperty("STAGING_GOOGLE_WEB_CLIENT_ID").orNull?.trim().orEmpty()
if (stagingWebClientId.isNotEmpty()) {
    val config = stagingConfig ?: JsonSlurper().parseText(
        providers.fileContents(layout.projectDirectory.file("google-services.json")).asText.get()
    ) as Map<*, *>
    val projectNumber = (config["project_info"] as? Map<*, *>)?.get("project_number")
    require(stagingWebClientId.matches(Regex("[0-9]+-[A-Za-z0-9_-]+[.]apps[.]googleusercontent[.]com")) &&
        stagingWebClientId.substringBefore('-') == projectNumber) {
        "STAGING_GOOGLE_WEB_CLIENT_ID must be a Web client ID for the selected Staging Google project."
    }
}

android {
    namespace = "com.aos.fanpulse"
    compileSdk = 36

    defaultConfig {
        applicationId = basePackage
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "GOOGLE_SERVER_CLIENT_ID", "\"\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        create("staging") {
            initWith(getByName("debug"))
            if (hasStagingPackage) applicationIdSuffix = ".staging"
            buildConfigField("String", "GOOGLE_SERVER_CLIENT_ID", "\"$stagingWebClientId\"")
            versionNameSuffix = "-staging"
            resValue("string", "app_name", "FanPulse Staging")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlin.compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Opt in per checkout with sh connect-local.sh --enable-debug. No device IDs in source or APKs.
val debugDevice = rootProject.layout.projectDirectory.file(".gradle/fanpulse-debug-device")
val connectLocalDevice = tasks.register<Exec>("connectLocalDevice") {
    group = "development"
    description = "Restore port 8080 for the registered local FanPulse debug device."
    onlyIf { debugDevice.asFile.length() > 0 }
    workingDir(rootProject.layout.projectDirectory)
    commandLine("sh", "connect-local.sh", "--debug")
    // Docker or the phone can be offline while compiling an APK.
    isIgnoreExitValue = true
}

tasks.matching { it.name == "preDebugBuild" }.configureEach {
    dependsOn(connectLocalDevice)
}

dependencies {
    coreLibraryDesugaring(libs.android.desugar.jdk.libs)

    implementation(project(":domain"))
    implementation(project(":data"))
    implementation(project(":presentation"))

    //  모든 모듈 (:domain, :data, :presentation) 공통 이동
    testImplementation(kotlin("test"))

    //  hilt -  공통 사항
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    //  일반적인 단위 테스트용 (도메인, 데이터, 프레젠테이션 모두 사용 가능) -   필요한 경우 사용
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)

    //  안드로이드 환경/UI 테스트용 (주로 :presentation, :app 모듈에서 사용)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    implementation(libs.androidx.activity.compose)

    //  FCM
    implementation(libs.google.firebase.messaging)
}
