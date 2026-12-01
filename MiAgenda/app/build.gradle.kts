plugins { id("com.android.application") }
android {
    namespace = "com.example.miagenda"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.example.miagenda"
        minSdk = 24
        targetSdk = 37
        versionCode = 2
        versionName = "2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
// Modo local: no necesita descargar las bibliotecas de la aplicación.
val modoLocal = providers.gradleProperty("miagenda.offline").map { it.toBoolean() }.getOrElse(true)
dependencies {
    if (modoLocal) {
        implementation(fileTree("libs") { include("*.aar", "*.jar") })
        testImplementation(fileTree("test-libs") { include("*.jar") })
    } else {
        implementation("androidx.core:core-ktx:1.10.1")
        implementation("androidx.appcompat:appcompat:1.6.1")
        implementation("androidx.activity:activity-ktx:1.8.2")
        implementation("androidx.constraintlayout:constraintlayout:2.1.4")
        implementation("androidx.recyclerview:recyclerview:1.2.1")
        implementation("org.jetbrains.kotlin:kotlin-stdlib:2.2.10")
        testImplementation("junit:junit:4.13.2")
    }
}
