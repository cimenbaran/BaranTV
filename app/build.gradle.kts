import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val homeCandidate = providers.gradleProperty("enableHome").orNull == "true"
val releasePassword = providers.environmentVariable("BARANTV_SIGNING_PASSWORD").orNull
val jvmNavigation = providers.gradleProperty("jvmNavigation").orNull == "true"
android {
    if (jvmNavigation) {
        sourceSets.getByName("testDebug").java.srcDirs("src/androidTest/java", "src/navigationTest/java")
        testOptions.unitTests.isIncludeAndroidResources = true
        testOptions.unitTests.all {
            it.maxParallelForks = 1
            it.maxHeapSize = "1280m"
            it.systemProperty("java.awt.headless", "true")
            it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
        }
    }
    namespace = "dev.barantv"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.barantv"
        minSdk = 28
        targetSdk = 35
        versionCode = 3
        versionName = "2.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["enableHome"] = homeCandidate.toString()
    }
    if (!releasePassword.isNullOrBlank()) {
        signingConfigs.create("localRelease") {
            storeFile = rootProject.file("private/barantv.p12")
            storePassword = releasePassword
            keyAlias = "barantv"
            keyPassword = releasePassword
        }
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("localRelease")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
}

kotlin { jvmToolchain(17) }

abstract class GenerateArtwork : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val masters: DirectoryProperty
    @get:OutputDirectory abstract val output: DirectoryProperty

    @TaskAction fun generate() {
        val source = masters.get().asFile
        val target = output.get().asFile
        fun resize(name: String, path: String, width: Int, height: Int) {
            var image = ImageIO.read(source.resolve("$name.png"))
            require(image.width * height == image.height * width)
            // Halve in stages so the small launcher icons retain their edges.
            do {
                val sampled = BufferedImage(maxOf(width, image.width / 2), maxOf(height, image.height / 2),
                    if (image.colorModel.hasAlpha()) BufferedImage.TYPE_INT_ARGB else BufferedImage.TYPE_INT_RGB)
                with(sampled.createGraphics()) {
                    setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
                    drawImage(image, 0, 0, sampled.width, sampled.height, null)
                    dispose()
                }
                image = sampled
            } while (image.width > width || image.height > height)
            val file = target.resolve("$path.png")
            file.parentFile.mkdirs()
            check(ImageIO.write(image, "png", file))
        }
        resize("ambient_mountains", "drawable-nodpi/ambient_mountains", 1920, 1080)
        resize("ambient_mountains", "drawable-nodpi/ambient_preview", 320, 180)
        resize("barantv_logo", "drawable-nodpi/barantv_logo", 432, 144)
        val banner = target.resolve("drawable-nodpi/tv_banner.png")
        source.resolve("tv_banner.png").copyTo(banner, overwrite = true)
        mapOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192)
            .forEach { (density, size) -> resize("app_icon", "mipmap-$density/ic_launcher", size, size) }
    }
}

val artwork = tasks.register<GenerateArtwork>("generateArtwork") {
    masters.set(rootProject.layout.projectDirectory.dir("assets/branding"))
    output.set(layout.buildDirectory.dir("generated/barantv/res"))
}
androidComponents.onVariants { variant ->
    variant.sources.res?.addGeneratedSourceDirectory(artwork, GenerateArtwork::output)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.05.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.tv:tv-material:1.0.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.0")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    if (jvmNavigation) {
        testImplementation("org.robolectric:robolectric:4.14.1")
        testImplementation(platform("androidx.compose:compose-bom:2025.05.01"))
        testImplementation("androidx.compose.ui:ui-test-junit4")
        testImplementation("androidx.test.ext:junit:1.2.1")
    }
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.05.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
