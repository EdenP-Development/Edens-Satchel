import java.security.MessageDigest
plugins { id("com.android.application"); kotlin("android"); kotlin("plugin.compose") }
android {
    namespace = "com.playereden.edensatchel"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.playereden.edensatchel"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug"; versionNameSuffix = "-debug" }
        release { isMinifyEnabled = false }
        create("qa") {
            initWith(getByName("release"))
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-internal"
            isDebuggable = false
            matchingFallbacks += listOf("release")
            signingConfig = null // unsigned until independent protected signing gate
        }
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(project(":core"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation(platform("androidx.compose:compose-bom:2025.04.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.04.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

val diceAudioDir = layout.buildDirectory.dir("generated/diceAudio")
val diceAudioScript = rootProject.file("../tools/audio/generate_dice_audio.py")
val generateDiceAudio by tasks.registering(Exec::class) {
    inputs.file(diceAudioScript)
    outputs.dir(diceAudioDir)
    commandLine("python3", diceAudioScript.absolutePath, diceAudioDir.get().asFile.absolutePath + "/raw")
    doLast {
        val expected = mapOf(
            "dice_single.wav" to "5fa543cf941fe30af05b0a7de0dd8e6eea6ec3a518a2d54be2beb67a5245f840",
            "dice_small.wav" to "ef112d371568a7ba849b1ecb25c783a4c6718b630b446048cebe557f07fdaef8",
            "dice_large.wav" to "943772ebb05da95a4d872f42d2d0cd51af1683afb11143fc726d930cf910fb3c"
        )
        expected.forEach { (name, hash) ->
            val bytes = diceAudioDir.get().file("raw/" + name).asFile.readBytes()
            val actual = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
            check(actual == hash) { "Unverified dice audio: " + name }
        }
        diceAudioDir.get().file("raw/manifest.json").asFile.delete()
    }
}
android.sourceSets.getByName("main").res.srcDir(diceAudioDir)
tasks.named("preBuild").configure { dependsOn(generateDiceAudio) }

 // Package exact repository authoring resources; no duplicated source documents.
val authoringAssets = layout.buildDirectory.dir("generated/authoringAssets")
val prepareAuthoringAssets by tasks.registering(Sync::class) {
    into(authoringAssets)
    from(rootProject.file("../authoring")) { into("authoring"); include("README.md","GENERATE.md","REPAIR.md","adventure-v1.schema.json") }
    from(rootProject.file("../docs/ADVENTURE_EXCHANGE_V1.md")) { into("docs") }
    from(rootProject.file("../examples/adventures")) { into("examples/adventures"); include("lost-coin.json","bridge-bell.json") }
    doLast {
        check(authoringAssets.get().asFile.walkTopDown().count { it.isFile } == 7)
    }
}
android.sourceSets.getByName("main").assets.srcDir(authoringAssets)
tasks.named("preBuild").configure { dependsOn(prepareAuthoringAssets) }

val qaVersion = providers.gradleProperty("satchelQaVersion").orNull?.let {
    require(it.matches(Regex("[0-9]{6,9}"))) { "Invalid QA version" }
    it.toInt().also { code -> require(code in 100001..999999999) }
}
androidComponents {
    onVariants(selector().withBuildType("qa")) { variant ->
        if (qaVersion != null) variant.outputs.forEach { it.versionCode.set(qaVersion) }
    }
}
