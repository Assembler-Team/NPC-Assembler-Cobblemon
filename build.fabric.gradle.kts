import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService
import me.modmuss50.mpp.ReleaseType

plugins {
    // This plugin applies the correct loom variant based on the Minecraft version
    id("dev.kikugie.loom-back-compat")
    id("me.modmuss50.mod-publish-plugin")
    `maven-publish`
    kotlin("jvm")
    id("com.google.devtools.ksp")
    alias(ft.plugins.default)
    alias(ft.plugins.fabric)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-fabric"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    sc.current.parsed >= "1.18" -> JavaVersion.VERSION_17
    sc.current.parsed >= "1.17" -> JavaVersion.VERSION_16
    else -> JavaVersion.VERSION_1_8
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

loom {
    // Separates client-only code into a dedicated `client` source set
    splitEnvironmentSourceSets()
    mods {
        register(sc.properties["mod.id"]) {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets.getByName("client"))
        }
    }
    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json") // Useful for interface injection
    accessWidenerPath = sc.process(
        rootProject.file("src/main/resources/npc_assembler_cobblemon.ct"),
        "build/processed.ct"
    )

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1") // Adds names to lambdas - useful for mixins
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run") // Shares the run directory between versions
        jvmArguments.add("-Dmixin.debug.export=true") // Exports transformed classes for debugging
    }
}

fabricApi.configureDataGeneration {
    client = false
    modId = sc.properties["mod.id"]
}

tasks.named("runDatagen") {
    usesService(StonecutterTaskMutexService.create(gradle, name))
}


fletchingTable {
    // Registers classes annotated with `@Mixin` in the mixin config
    mixins.configure(sourceSets.main) {
        mixin("npc_assembler_cobblemon.mixins.json")
    }
    mixins.configure("client") {
        mixin("npc_assembler_cobblemon.client.mixins.json") { env("CLIENT") }
    }

    // Adds elements annotated with `@Entrypoint` to fabric.mod.json
    fabric.configure(sourceSets.main) {
        sourceSet("client")
        entrypoint("fabric-datagen", "net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint")
    }

    // Converts language files in `assets/*/lang/` to Json
    lang.configure(sourceSets.main) {}
}

dependencies {
    /**
     * Fetches only the required Fabric API modules to not waste time downloading all of them for each version.
     * @see <a href="https://github.com/FabricMC/fabric">List of Fabric API modules</a>
     */
    fun fapi(vararg modules: String) {
        for (it in modules) modImplementation(fabricApi.module(it, sc.properties["deps.fabric_api"]))
    }

    minecraft("com.mojang:minecraft:${sc.current.version}")
    // Applies Mojang Mappings on obfuscated versions
    loomx.applyMojangMappings()

    // Use `mod{dependency type}` even on 26.1+ - loom-back-compat converts them
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    fapi(
        "fabric-lifecycle-events-v1",
        "fabric-resource-loader-v0",
        "fabric-content-registries-v0",
        "fabric-registry-sync-v0",
        "fabric-command-api-v2"
    )
    fapi("fabric-data-generation-api-v1")
    // Bundles the Kotlin runtime and standard library
    modImplementation("net.fabricmc:fabric-language-kotlin:${sc.properties["deps.fabric_kotlin"]}")

    modImplementation("net.to0pa:npc_assembler-fabric:${sc.properties["deps.npc_assembler_version"]}") { isTransitive = false }
    modImplementation("com.macuguita:mod_assembler-fabric:${sc.properties["deps.mod_assembler"]}")

    modRuntimeOnly("org.graalvm.js:js:${sc.properties["deps.graal_vm_version"]}")
    modRuntimeOnly("org.graalvm.sdk:graal-sdk:${sc.properties["deps.graal_vm_version"]}")
    modRuntimeOnly("org.graalvm.regex:regex:${sc.properties["deps.graal_vm_version"]}")
    modRuntimeOnly("org.graalvm.truffle:truffle-api:${sc.properties["deps.graal_vm_version"]}")
    modRuntimeOnly("com.ibm.icu:icu4j:${sc.properties["deps.icu4j_version"]}")

    modLocalRuntime("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
    modImplementation("com.cobblemon:fabric:${sc.properties["deps.cobblemon_version"]}") { isTransitive = false }

    testImplementation("org.junit.jupiter:junit-jupiter-api:${sc.properties["deps.junit_version"]}")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:${sc.properties["deps.junit_version"]}")
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

tasks {
    withType<ProcessResources>().configureEach {
        val mixinJava = "JAVA_${requiredJava.majorVersion}"
        filesMatching("*.mixins.json") { expand("java" to mixinJava) }
    }

    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_compat")
        }

        filesMatching("fabric.mod.json") { expand(props) }

        exclude("META-INF/neoforge.mods.toml", "META-INF/mods.toml", "META-INF/accesstransformer.cfg", "pack.mcmeta")
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        // loomx.mod(Sources)Jar returns the jar task for the applied loom variant
        from(loomx.modJar.flatMap { it.archiveFile }, loomx.modSourcesJar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }

    withType<AbstractPublishToMaven>().configureEach {
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }
}

publishMods {
    val modrinthToken: String? = env.fetchOrNull("MODRINTH_TOKEN")
    val publishMr: Boolean = sc.properties.getAs("publish.modrinth")
    val curseforgeToken: String? = env.fetchOrNull("CURSEFORGE_TOKEN")
    val publishCf: Boolean = sc.properties.getAs("publish.curseforge")
    val releaseToken: String? = env.fetchOrNull("GITHUB_TOKEN")
    val publishRelease: Boolean = sc.properties.getAs("publish.github")

    dryRun = sc.properties.getAs<Boolean>("publish.dry_run")
            || (publishMr && modrinthToken == null)
            || (publishCf && curseforgeToken == null)
            || (publishRelease && releaseToken == null)
    type = ReleaseType.of(sc.properties["publish.status"])
    file = loomx.modJar.flatMap { it.archiveFile }
    additionalFiles.from(loomx.modSourcesJar.flatMap { it.archiveFile })
    displayName = "${sc.properties["mod.name"]} Fabric ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("fabric")

    if (publishMr) modrinth {
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = modrinthToken
        minecraftVersions.addAll(compatibleVersions)
        requires("fabric-api", "fabric-language-kotlin")
    }

    if (publishCf) curseforge {
        projectId = sc.properties["publish.curseforge_id"]
        accessToken = curseforgeToken
        minecraftVersions.addAll(compatibleVersions)
        client = true
        server = true
        requires("fabric-api", "fabric-language-kotlin")
    }

    if (publishRelease) github {
        accessToken = releaseToken
        parent(rootProject.tasks.named("publishGithub"))
    }
}

publishing {
    repositories {
        val mavenUsername: String? = env.fetchOrNull("MAVEN_USERNAME")
        val mavenPassword: String? = env.fetchOrNull("MAVEN_PASSWORD")
        if (sc.properties.getAs<Boolean>("publish.maven") && mavenUsername != null && mavenPassword != null) maven(sc.properties["publish.maven_url"]) {
            name = "Maven"
            credentials {
                username = mavenUsername
                password = mavenPassword
            }
        }
    }

    publications {
        register<MavenPublication>("maven") {
            groupId = "com.macuguita"
            artifactId = "${sc.properties["mod.id"]}-fabric"
            from(components["java"])
        }
    }
}
