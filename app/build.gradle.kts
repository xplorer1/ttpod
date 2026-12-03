import java.io.File
import org.gradle.api.tasks.compile.JavaCompile

plugins { alias(libs.plugins.android.application); alias(libs.plugins.ksp) }

val releaseStoreFile = providers.environmentVariable("BOOMTRACK_KEYSTORE").orNull?.let(::File)
val releaseStorePassword = providers.environmentVariable("BOOMTRACK_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("BOOMTRACK_KEY_ALIAS").orElse("boomtrack").get()
val releaseKeyPassword = providers.environmentVariable("BOOMTRACK_KEY_PASSWORD").orNull
val releaseSigningReady = releaseStoreFile?.isFile == true && releaseStorePassword != null && releaseKeyPassword != null
android {
    namespace = "org.ttpod.recreation"
    compileSdk = 37
    defaultConfig {
        applicationId = "org.ttpod.recreation"
        minSdk = 23
        targetSdk = 37
        versionCode = 11
        versionName = "0.6.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["appLabel"] = "boomtrack"
    }
    buildFeatures { viewBinding = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17; isCoreLibraryDesugaringEnabled = true }
    signingConfigs {
        if (releaseSigningReady) create("boomtrackRelease") {
            storeFile = releaseStoreFile
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
        }
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            manifestPlaceholders["appLabel"] = "boomtrack (debug)"
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseSigningReady) signingConfig = signingConfigs.getByName("boomtrackRelease")
        }
    }
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
tasks.withType<JavaCompile>().configureEach {
    // In-process Javac fails while closing dependency ZIPs in this Windows SDK setup.
    if (System.getProperty("os.name").startsWith("Windows")) {
        options.isFork = true
        options.forkOptions.executable = File(System.getProperty("java.home"), "bin/javac.exe").path
    }
}
dependencies {
    implementation(project(":domain")); implementation(project(":playback"))
    implementation(libs.appcompat); implementation(libs.activity); implementation(libs.lifecycle)
    implementation(libs.coroutines.android); implementation(libs.room.runtime)
    implementation(libs.sqlite)
    implementation(libs.newpipe.extractor)
    coreLibraryDesugaring(libs.desugar.jdk.nio)
    ksp(libs.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(libs.test.runner); androidTestImplementation(libs.test.junit)
}

