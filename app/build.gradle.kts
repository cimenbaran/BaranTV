import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.math.roundToInt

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
        versionCode = 4
        versionName = "2.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["enableHome"] = homeCandidate.toString()
    }
    if (!releasePassword.isNullOrBlank()) {
        signingConfigs.create("localRelease") {
            storeFile = rootProject.file(providers.gradleProperty("signingFile").getOrElse("private/barantv.p12"))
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
        fun sample(name: String, width: Int, height: Int): BufferedImage {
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
            return image
        }
        fun write(image: BufferedImage, path: String) {
            val file = target.resolve("$path.png")
            file.parentFile.mkdirs()
            check(ImageIO.write(image, "png", file))
        }

        // Precompose the original vertical scrim at pixel centers in sRGB. Every
        // preset uses the same sampled mountains, with an opaque RGB result.
        val mountains = sample("ambient_mountains", 1920, 1080)
        val frame = BufferedImage(mountains.width, mountains.height, BufferedImage.TYPE_INT_RGB)
        val row = IntArray(frame.width)
        val stops = floatArrayOf(0f, .28f, .62f, 1f)
        fun wallpaper(name: String, tone: Int, vararg opacity: Float) {
            // Compose stores each gradient stop's alpha in eight bits.
            val alpha = opacity.map { (it * 255f).roundToInt() / 255f }
            var section = 0
            for (y in 0 until frame.height) {
                val position = (y + .5f) / frame.height
                if (position > stops[section + 1]) section++
                val t = (position - stops[section]) / (stops[section + 1] - stops[section])
                val amount = alpha[section] + t * (alpha[section + 1] - alpha[section])
                fun blend(pixel: Int, shift: Int): Int {
                    val original = (pixel ushr shift) and 255
                    val overlay = (tone ushr shift) and 255
                    return (original + (overlay - original) * amount).roundToInt() shl shift
                }
                mountains.getRGB(0, y, frame.width, 1, row, 0, frame.width)
                for (x in row.indices) {
                    val pixel = row[x]
                    row[x] = blend(pixel, 16) or blend(pixel, 8) or blend(pixel, 0)
                }
                frame.setRGB(0, y, frame.width, 1, row, 0, frame.width)
            }
            write(frame, "drawable-nodpi/$name")
        }
        val ink = 0x050E19
        wallpaper("ambient_mountains", ink, .21f, .06f, .23f, .96f)
        wallpaper("ambient_dense", ink, .21f, .18f, .77f, .96f)
        wallpaper("ambient_pure_dark", 0x000000, .62f, .51f, .77f, .96f)
        write(sample("ambient_mountains", 320, 180), "drawable-nodpi/ambient_preview")
        write(sample("barantv_logo", 432, 144), "drawable-nodpi/barantv_logo")
        val banner = target.resolve("drawable-nodpi/tv_banner.png")
        source.resolve("tv_banner.png").copyTo(banner, overwrite = true)
        mapOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192)
            .forEach { (density, size) -> write(sample("app_icon", size, size), "mipmap-$density/ic_launcher") }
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
