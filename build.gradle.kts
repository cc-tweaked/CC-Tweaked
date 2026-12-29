// SPDX-FileCopyrightText: 2022 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

import cc.tweaked.gradle.JUnitExt
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import org.gradle.kotlin.dsl.register
import org.jetbrains.gradle.ext.ActionDelegationConfig
import org.jetbrains.gradle.ext.Application
import org.jetbrains.gradle.ext.delegateActions
import org.jetbrains.gradle.ext.runConfigurations
import org.jetbrains.gradle.ext.settings

plugins {
    publishing
    alias(libs.plugins.githubRelease)
    alias(libs.plugins.gradleVersions)
    alias(libs.plugins.ideaExt)
    alias(libs.plugins.versionCatalogUpdate)
    id("cc-tweaked.base-convention")
}

val isUnstable = extra["isUnstable"] == "true"
val mcVersion = project.extensions.getByType<VersionCatalogsExtension>().named("libs")
    .findVersion("minecraft").get().toString()

githubRelease {
    token(findProperty("githubApiKey") as String? ?: "")
    owner = "cc-tweaked"
    repo = "CC-Tweaked"
    targetCommitish = cct.gitBranch

    val modVersion = project.version as String
    tagName = "v$mcVersion-$modVersion"
    releaseName = "[$mcVersion] $modVersion"
    body = provider {
        "## " + project(":core").file("src/main/resources/data/computercraft/lua/rom/help/whatsnew.md")
            .readLines()
            .takeWhile { it != "Type \"help changelog\" to see the full version history." }
            .joinToString("\n").trim()
    }
    prerelease = isUnstable
}

tasks.publish { dependsOn(tasks.githubRelease) }

idea.project.settings.runConfigurations {
    register<JUnitExt>("Core Tests") {
        vmParameters = "-ea"
        moduleName = "${idea.project.name}.core.test"
        packageName = ""
    }

    register<JUnitExt>("CraftOS Tests") {
        vmParameters = "-ea"
        moduleName = "${idea.project.name}.core.test"
        className = "dan200.computercraft.core.ComputerTestDelegate"
    }

    register<JUnitExt>("CraftOS Tests (Fast)") {
        vmParameters = "-ea -Dcc.skip_keywords=slow"
        moduleName = "${idea.project.name}.core.test"
        className = "dan200.computercraft.core.ComputerTestDelegate"
    }

    register<JUnitExt>("Common Tests") {
        vmParameters = "-ea"
        moduleName = "${idea.project.name}.common.test"
        packageName = ""
    }

    register<JUnitExt>("Fabric Tests") {
        val fabricProject = evaluationDependsOn(":fabric")
        val classPathGroup = fabricProject.extensions.getByType<LoomGradleExtensionAPI>().mods
            .joinToString(File.pathSeparator + File.pathSeparator) { modSettings ->
                modSettings.modFiles.joinToString(File.pathSeparator) { it.absolutePath }
            }

        vmParameters = "-ea -Dfabric.classPathGroups=$classPathGroup"
        moduleName = "${idea.project.name}.fabric.test"
        packageName = ""
    }

    register<JUnitExt>("Forge Tests") {
        vmParameters = "-ea"
        moduleName = "${idea.project.name}.forge.test"
        packageName = ""
    }

    register<Application>("Standalone") {
        moduleName = "${idea.project.name}.standalone.main"
        mainClass = "cc.tweaked.standalone.Main"
        programParameters = "--resources=projects/core/src/main/resources --term=80x30 --allow-local-domains"
    }
}

idea.project.settings.delegateActions {
    delegateBuildRunToGradle = true
    testRunner = ActionDelegationConfig.TestRunner.GRADLE
}

repositories {
    mavenCentral()
}

versionCatalogUpdate {
    sortByKey = false
    pin { versions.addAll("fastutil", "guava", "netty", "slf4j") }
    keep { keepUnusedVersions = true }
}
