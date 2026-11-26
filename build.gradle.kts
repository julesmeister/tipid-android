plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.apollo) apply false
}

val buildLogicRuntimeClasspath = configurations.create(
    "buildLogicRuntimeClasspath"
)

dependencies {
    buildLogicRuntimeClasspath(
        files(
            gradle.includedBuild("build-logic")
                .projectDir
                .resolve("build/libs/build-logic-1.0.0.jar")
        )
    )

    buildLogicRuntimeClasspath(
        "org.jetbrains.kotlin:kotlin-stdlib:2.2.10"
    )
}

val featureNameArgument = providers
    .gradleProperty("featureName")
    .orElse("")

val featureTypeArgument = providers
    .gradleProperty("featureType")
    .orElse("local")

val dryRunArgument = providers
    .gradleProperty("dryRun")
    .orElse("false")

tasks.register<JavaExec>("generateTipidFeature") {
    group = "tipid"
    description = "Generates Tipid Android feature scaffolding."

    notCompatibleWithConfigurationCache(
        "Generator arguments currently come from Gradle project properties."
    )

    dependsOn(
        gradle.includedBuild("build-logic").task(":jar")
    )

    classpath = buildLogicRuntimeClasspath

    mainClass.set("TipidFeatureGeneratorKt")

    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                featureNameArgument.get().trim(),
                featureTypeArgument.get().trim().lowercase(),
                dryRunArgument.get().trim(),
                rootProject.projectDir.absolutePath
            )
        }
    )

    doFirst {
        val resolvedFeatureName = featureNameArgument.get().trim()
        val resolvedFeatureType = featureTypeArgument
            .get()
            .trim()
            .lowercase()
        val resolvedDryRun = dryRunArgument.get().trim()

        if (resolvedFeatureName.isBlank()) {
            throw GradleException(
                "Missing feature name. Use -PfeatureName=grocery."
            )
        }

        logger.lifecycle(
            "Generator input: " +
                    "name=$resolvedFeatureName, " +
                    "type=$resolvedFeatureType, " +
                    "dryRun=$resolvedDryRun"
        )
    }
}