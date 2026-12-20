import com.android.tools.r8.CompilationMode
import com.android.tools.r8.D8
import com.android.tools.r8.D8Command
import com.android.tools.r8.OutputMode
import com.android.tools.r8.utils.ArchiveResourceProvider
import ru.vyarus.gradle.plugin.animalsniffer.AnimalSniffer

plugins {
    // Fails the build if the patches file uses JDK APIs that do not exist on Android.
    alias(libs.plugins.animalsniffer)
}

group = "local.rumbletv"

patches {
    about {
        name = "Rumble TV patches (experimental)"
        description = "Privacy and playback patches for Rumble on Android TV"
        source = "git@github.com:thyaguster/rumble-tv-patches.git"
        author = "thyaguster"
        contact = "https://github.com/thyaguster/rumble-tv-patches/issues"
        website = "https://github.com/thyaguster/rumble-tv-patches"
        license = "GPLv3"
    }
}

// Separate configuration so gson is available at runtime for the
// generatePatchesList task but never bundled into the APK.
val patchListGeneratorClasspath = configurations.create("patchListGeneratorClasspath")

dependencies {
    compileOnly(libs.gson)
    patchListGeneratorClasspath(libs.gson)

    // Android API level 26 is the minimum API the patches are compiled for (see buildAndroid).
    signature(libs.android.api.signature) { artifact { type = "signature" } }
}

animalsniffer {
    // Checking only the compiled sources would miss bundled dependencies,
    // so the whole patches file is checked by checkAndroidApi below.
    sourceSets = emptyList()
}

tasks {
    val androidJar = providers.environmentVariable("ANDROID_HOME").map {
        file("$it/platforms/android-36/android.jar")
    }
    val compileExtension = register<JavaCompile>("compileExtension") {
        source(rootProject.file("extension/src/main/java"))
        classpath = files(androidJar)
        destinationDirectory.set(layout.buildDirectory.dir("extension/classes"))
        options.release.set(8)
    }
    val extensionResources = layout.buildDirectory.dir("generated/extensionResources")
    val buildExtension = register("buildExtension") {
        dependsOn(compileExtension)
        inputs.files(compileExtension.map { it.outputs.files })
        outputs.dir(extensionResources)
        doLast {
            val dexDir = layout.buildDirectory.dir("extension/dex").get().asFile.apply { mkdirs() }
            D8.run(D8Command.builder()
                .addProgramFiles(fileTree(compileExtension.get().destinationDirectory).matching {
                    include("**/*.class")
                }.files.map { it.toPath() })
                .addLibraryFiles(androidJar.get().toPath())
                .setMinApiLevel(24)
                .setOutput(dexDir.toPath(), OutputMode.DexIndexed)
                .build())
            val target = extensionResources.get().file("extensions/rumble-tv.dex").asFile
            target.parentFile.mkdirs()
            dexDir.resolve("classes.dex").copyTo(target, overwrite = true)
        }
    }
    sourceSets["main"].resources.srcDir(extensionResources)
    processResources { dependsOn(buildExtension) }
    named("sourcesJar") { dependsOn(buildExtension) }

    val patchesFile = jar.flatMap { it.archiveFile }

    register<JavaExec>("generatePatchesList") {
        description = "Build patch with patch list"

        dependsOn(build)

        classpath = sourceSets["main"].runtimeClasspath + patchListGeneratorClasspath
        mainClass.set("util.PatchListGeneratorKt")
        argumentProviders.add(CommandLineArgumentProvider {
            listOf(patchesFile.get().asFile.absolutePath)
        })
    }

    // Runs D8 on every class in the patches file (the patches and all bundled dependencies)
    // but outputs class files instead of dex, so the check sees the code as it runs on Android,
    // after D8 has replaced methods it backports such as List.of() and Optional.isEmpty().
    val desugarPatchesClasses = register("desugarPatchesClasses") {
        val classpath = sourceSets["main"].compileClasspath
        val output = layout.buildDirectory.file("animalsniffer/patches-desugared.jar")

        inputs.file(patchesFile)
        inputs.files(classpath)
        outputs.file(output)

        doLast {
            val patchesPath = patchesFile.get().asFile.toPath()
            val outputPath = output.get().asFile.toPath()

            D8.run(
                D8Command.builder()
                    .addProgramResourceProvider(ArchiveResourceProvider.fromArchive(patchesPath, true))
                    .addClasspathFiles(classpath.files.filter { it.exists() }.map { it.toPath() })
                    .setMode(CompilationMode.DEBUG)
                    .setMinApiLevel(26)
                    .setOutput(outputPath, OutputMode.ClassFile)
                    .build()
            )
        }
    }

    val extractPatchesClasses = register<Sync>("extractPatchesClasses") {
        from(desugarPatchesClasses.map { zipTree(it.outputs.files.singleFile) }) {
            include("**/*.class")
        }
        into(layout.buildDirectory.dir("animalsniffer/patches-classes"))
    }

    val checkAndroidApi = register<AnimalSniffer>("checkAndroidApi") {
        description = "Checks that the patches file only uses APIs available on Android."
        group = "verification"

        source(extractPatchesClasses)
        classpath = sourceSets["main"].compileClasspath
        animalsnifferSignatures = configurations["signature"]
        animalsnifferClasspath = configurations["animalsniffer"]
        // Only used to show source lines in the report.
        sourcesDirs = sourceSets["main"].allSource.sourceDirectories
        reports.text.outputLocation = layout.buildDirectory.file("reports/animalsniffer/patches.text")
        reports.csv.outputLocation = layout.buildDirectory.file("reports/animalsniffer/patches.csv")
    }

    check {
        dependsOn(checkAndroidApi)
    }

    // buildAndroid does not depend on check.
    named("buildAndroid") {
        dependsOn(checkAndroidApi)
    }

    // Used by gradle-semantic-release-plugin.
    publish {
        dependsOn("generatePatchesList")
    }
}
