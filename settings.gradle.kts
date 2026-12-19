pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.kikugie.dev/releases/") { name = "KikuGie Releases" }
        maven("https://maven.kikugie.dev/snapshots/") { name = "KikuGie Snapshots" }
    }
}

plugins {
    // Check the latest version on https://stonecutter.kikugie.dev/blog/changes/0.10
    id("dev.kikugie.stonecutter") version "0.10"

    // Used for cross-compat for 26.1+ and older versions (https://codeberg.org/KikuGie/loom-back-compat)
    id("dev.kikugie.loom-back-compat") version "0.4.3"

    // Sometimes it is needed to make Gradle run at all, so it doesn't hurt to have
    // (https://github.com/gradle/foojay-toolchains)
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// See https://stonecutter.kikugie.dev/wiki/v2/reference/fletching-table/
dependencyResolutionManagement {
    repositories {
        maven("https://maven.kikugie.dev/snapshots/") { name = "KikuGie Snapshots" }
    }

    versionCatalogs {
        create("ft") { from("dev.kikugie.fletching-table:fletching-table.catalog:0.2.0-beta.3") }
    }
}

stonecutter {
    create(rootProject) {
        fun match(project: String, vararg loaders: String, version: String = project) {
            for (loader in loaders) version("$project-$loader", version).buildscript("build.$loader.gradle.kts")
        }

        // See https://stonecutter.kikugie.dev/wiki/v2/guides/tools/minecraft-changes
        match("1.21.1", "fabric", "neoforge")
    }
}

gradle.lifecycle.beforeProject {
    repositories {
        /**
         * Restricts dependency search of the given [groups] to the [maven URL][url],
         * improving the setup speed.
         */
        fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
            forRepository { maven(url) { name = alias } }
            filter { groups.forEach(::includeGroup) }
        }
        mavenCentral()
        strictMaven("https://www.cursemaven.com", "CurseForge", "curse.maven")
        strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
        strictMaven("https://repo.nyon.dev/releases", "KotlinLangForge", "dev.nyon")
        strictMaven("https://thedarkcolour.github.io/KotlinForForge/", "KotlinForForge", "thedarkcolour")
        strictMaven("https://maven.kikugie.dev/snapshots", "KikuGie Snapshots", "dev.kikugie.fletching-table")
        // net.to0pa (NPC Assembler) and com.macuguita (mod_assembler, its UI library): the dev's Maven, or mavenLocal after
        // publishToMavenLocal in the NPC Assembler workspace (the new API is not on his Maven yet)
        exclusiveContent {
            forRepositories(
                maven("https://maven.macuguita.com/releases") { name = "macuguita" },
                maven("https://maven.macuguita.com/snapshots") { name = "macuguita snapshots" },
                mavenLocal()
            )
            filter {
                includeGroup("com.macuguita")
            }
        }
        // NPC Assembler: only the local build. The dev's Maven still serves the OLD 0.0.3 (no api.block package).
        exclusiveContent {
            forRepository { mavenLocal() }
            filter { includeGroup("net.to0pa") }
        }
        maven("https://artefacts.cobblemon.com/releases/")
    }
}

rootProject.name = "NPC Assembler Cobblemon"
