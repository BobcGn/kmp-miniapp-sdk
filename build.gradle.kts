plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    // Registers verifyMiniAppBundleSize and updateMiniAppSizeBaseline. Repository-only build logic.
    id("io.github.bobcgn.miniapp.size")
}

val miniAppSdkArtifacts = listOf(
    "kmp-miniapp-sdk-kotlin.js",
    "kmp-miniapp-sdk-kotlin.js.map",
    "kmp-miniapp-sdk-kotlin.d.ts",
    "kotlin-kotlin-stdlib.js",
    "kotlin-kotlin-stdlib.js.map",
    "kotlinx-atomicfu.js",
    "kotlinx-atomicfu.js.map",
    "kotlinx-coroutines-core.js",
    "kotlinx-coroutines-core.js.map",
)

tasks.register<Sync>("buildMiniAppSdk") {
    group = "distribution"
    description = "Builds and copies the Kotlin/JS SDK artifacts into the WeChat integration host."

    dependsOn(":kmp-miniapp-sdk:jsNodeProductionLibraryDistribution")

    val compilerDistribution = project(":kmp-miniapp-sdk").layout.buildDirectory.dir("dist/js/productionLibrary")
    val consumerDistribution = layout.projectDirectory.dir(
        "examples/wechat-miniprogram/miniprogram/libs",
    )

    from(compilerDistribution) {
        include(miniAppSdkArtifacts)
    }
    into(consumerDistribution)

    preserve {
        include("kmp-miniapp-sdk.js", "kmp-miniapp-sdk.d.ts")
    }
}

// The consumer integration fixture is an ordinary Gradle build beside this one, not a module of it:
// it must consume the plugin and the runtime the way an external project does. These tasks run it
// from the repository so the fixture is part of the repository's verification rather than a
// directory somebody remembers to open. They are not wired into `check`, because they compile
// Kotlin/JS and install npm dependencies.
val consumerFixtureDirectory = layout.projectDirectory.dir("fixtures/miniapp-consumer")
val consumerFixtureWrapper = layout.projectDirectory.file("gradlew").asFile.absolutePath

tasks.register<Exec>("verifyMiniAppConsumer") {
    group = "verification"
    description = "Builds the consumer fixture from clean and asserts the default bundle contract."

    workingDir(consumerFixtureDirectory)
    commandLine(
        consumerFixtureWrapper,
        "--no-daemon",
        "--console=plain",
        "clean",
        "miniappTest",
        "assembleMiniAppBundle",
        "verifyConsumerContract",
    )
}

tasks.register<Exec>("verifyMiniAppConsumerSourceHost") {
    group = "verification"
    description = "Asserts the fixture's committed Mini App source host is complete and wired up."

    workingDir(consumerFixtureDirectory)
    commandLine(
        consumerFixtureWrapper,
        "--no-daemon",
        "--console=plain",
        "initMiniApp",
        "verifyConsumerSourceHost",
    )
}

tasks.register<Exec>("verifyMiniAppConsumerSync") {
    group = "verification"
    description = "Runs the fixture's development loop from clean: compile, then sync into the source host."

    workingDir(consumerFixtureDirectory)
    commandLine(
        consumerFixtureWrapper,
        "--no-daemon",
        "--console=plain",
        "clean",
        "syncMiniApp",
    )
}

// The smoke runs the assembled bundle the way the host page does, from inside the source host. It is
// module-wiring evidence on Node, not WeChat host acceptance.
tasks.register<Exec>("verifyMiniAppConsumerSourceHostSmoke") {
    group = "verification"
    description = "Loads the fixture's synced bundle the way the source host's page does."

    dependsOn("verifyMiniAppConsumerSync")
    workingDir(consumerFixtureDirectory.dir("miniApp"))
    commandLine("node", "scripts/host-smoke.cjs")
}

tasks.register<Exec>("verifyMiniAppConsumerDistribution") {
    group = "verification"
    description = "Assembles the fixture's standalone distribution from clean and verifies it."

    workingDir(consumerFixtureDirectory)
    commandLine(
        consumerFixtureWrapper,
        "--no-daemon",
        "--console=plain",
        "clean",
        "assembleMiniApp",
        "verifyMiniApp",
    )
}

// The distribution is loaded through the copy of the smoke script that `assembleMiniApp` placed
// inside it, resolving only relative to that copy. That the script does not reach back into this
// repository is the point of running it from there.
tasks.register<Exec>("verifyMiniAppConsumerDistributionSmoke") {
    group = "verification"
    description = "Loads the fixture's assembled distribution from inside the distribution itself."

    dependsOn("verifyMiniAppConsumerDistribution")
    workingDir(consumerFixtureDirectory.dir("build/miniapp-dist"))
    commandLine("node", "scripts/host-smoke.cjs")
}

tasks.register("verifyMiniAppConsumerFixture") {
    group = "verification"
    description = "Runs every consumer integration fixture check from clean."

    dependsOn(
        "verifyMiniAppConsumer",
        "verifyMiniAppConsumerSourceHost",
        "verifyMiniAppConsumerSourceHostSmoke",
        "verifyMiniAppConsumerDistributionSmoke",
    )
}

// The single entry point CI calls for the Mini App plugin's integration suite: the plugin's own
// contract and TestKit suites, the architecture boundary that keeps the SDK free of a renderer, and
// the consumer fixture above.
//
// It is deliberately not wired into `check`. The fixture drives a nested Gradle build from clean
// that compiles Kotlin/JS and installs npm dependencies, so making `check` depend on it would put
// several minutes and a network dependency in front of every ordinary build, and would make `check`
// re-enter Gradle. `:miniapp-gradle-plugin:test` is already part of `check` through that project's
// own `check` task; this entry adds the fixture, which `check` does not run.
tasks.register("verifyMiniAppGradlePluginIntegration") {
    group = "verification"
    description =
        "Runs the plugin test suite, the SDK architecture boundary check and the consumer fixture."

    dependsOn(
        ":miniapp-gradle-plugin:test",
        ":kmp-miniapp-sdk:checkArchitectureBoundaries",
        "verifyMiniAppConsumerFixture",
    )
}

// Every fixture run is a Gradle build in the same project directory, and the ones that start with
// `clean` would undo each other, so their order is fixed rather than left to the task graph.
val consumerFixtureRuns = listOf(
    "verifyMiniAppConsumer",
    "verifyMiniAppConsumerSourceHost",
    "verifyMiniAppConsumerSync",
    "verifyMiniAppConsumerSourceHostSmoke",
    "verifyMiniAppConsumerDistribution",
    "verifyMiniAppConsumerDistributionSmoke",
)

consumerFixtureRuns.zipWithNext { earlier, later ->
    tasks.named(later) { mustRunAfter(earlier) }
}

// The fixture is a nested build that composite-includes this repository, so it writes to the same
// build directories as the repository's own plugin and SDK tasks. Running them at the same time
// would put two Gradle builds on one project directory; ordering them keeps that impossible.
consumerFixtureRuns.forEach { fixtureRun ->
    tasks.named(fixtureRun) {
        mustRunAfter(":miniapp-gradle-plugin:test", ":kmp-miniapp-sdk:checkArchitectureBoundaries")
    }
}

// The READMEs are the consumer's entry point and the first place to go stale: a renamed fixture
// path, a code block added to one language only, or a documented command that stops existing. This
// checks structure and paths, not prose, and it does not read the snippets' contents — the fixture
// stays the code authority, and `verifyMiniAppConsumerFixture` runs the commands the READMEs
// document. It is cheap and offline, so `check` depends on it.
val consumerReadmes = listOf("README-en.md", "README-ch.md").map { layout.projectDirectory.file(it) }

tasks.register("verifyMiniAppConsumerDocs") {
    group = "verification"
    description = "Checks that both READMEs stay parallel and reference paths that exist."

    val readmes = consumerReadmes
    val projectDirectory = layout.projectDirectory.asFile
    // The commands a consumer runs. `assembleMiniAppBundle` stays on the list because it is still the
    // lower-level contract `syncMiniApp` and `assembleMiniApp` are built on, and a README that stopped
    // mentioning it would hide where the bundle in the middle comes from.
    val documentedCommands = listOf(
        "./gradlew miniappTest",
        "./gradlew assembleMiniAppBundle",
        "./gradlew initMiniApp",
        "./gradlew syncMiniApp",
        "./gradlew assembleMiniApp",
        "./gradlew verifyMiniApp",
    )

    inputs.files(readmes).withPropertyName("readmes")
    inputs.property("documentedCommands", documentedCommands)

    doLast {
        // file, headings, code-block languages — the text is re-read from the file when needed.
        val profiles: List<Triple<File, List<String>, List<String>>> = readmes.map { readme ->
            val file = readme.asFile
            check(file.isFile) { "the README $file does not exist" }
            val lines = file.readLines()
            // Fences come in pairs, so the opening ones are the even indexes.
            val fences = lines.filter { it.trimStart().startsWith("```") }.map { it.trim() }
            check(fences.size % 2 == 0) { "$file has an unclosed code fence" }
            Triple(
                file,
                lines.filter { it.startsWith("#") },
                fences.filterIndexed { index, _ -> index % 2 == 0 }.map { it.drop(3).ifBlank { "(none)" } },
            )
        }

        profiles.forEach { (file, _, _) ->
            val text = file.readText()
            documentedCommands.forEach { command ->
                check(text.contains(command)) {
                    "${file.name} must document '$command'; it is the command a consumer runs."
                }
            }

            Regex("fixtures/miniapp-consumer[^\\s`)\\]\\[|]*")
                .findAll(text)
                .map { it.value.trimEnd('.', ',', ':', ';') }
                .distinct()
                .sorted()
                .forEach { path ->
                    check(File(projectDirectory, path).exists()) {
                        "${file.name} refers to '$path', which does not exist."
                    }
                }
        }

        val (english, chinese) = profiles
        check(english.second.size == chinese.second.size) {
            "the READMEs document a different number of sections: " +
                "${english.first.name} has ${english.second.size}, ${chinese.first.name} has ${chinese.second.size}."
        }
        check(english.third == chinese.third) {
            "the READMEs document a different sequence of code blocks:\n" +
                "  ${english.first.name}: ${english.third}\n" +
                "  ${chinese.first.name}: ${chinese.third}"
        }

        logger.lifecycle(
            "consumerDocs.readmes=${profiles.size} " +
                "consumerDocs.sections=${english.second.size} " +
                "consumerDocs.codeBlocks=${english.third.size} " +
                "consumerDocs.verified=true",
        )
    }
}

tasks.matching { it.name == "check" }.configureEach {
    dependsOn("verifyMiniAppConsumerDocs")
}

// Repository-wide documentation checks: every relative Markdown link resolves, each English document
// has a Chinese counterpart with the same section, code-block and table structure, README.md states
// the catalog's current version, and the ADR indexes list every decision file.
//
// It is deliberately not wired into `check`. `verifyMiniAppConsumerDocs` already guards the consumer
// README contract and the routes a consumer takes; this task covers the rest of the tree and reads
// hundreds of files, so it stays an explicit entry point rather than a cost on every ordinary build.
val repositoryMarkdown = fileTree(layout.projectDirectory) {
    include("**/*.md")
    exclude("build/**", "**/build/**", "**/node_modules/**", "**/.gradle/**", "**/bin/**")
}

tasks.register("verifyDocs") {
    group = "verification"
    description =
        "Checks documentation links, English/Chinese pair structure, the current version and the ADR index."

    // Declared as task inputs rather than captured script variables, so the task stays compatible
    // with the configuration cache.
    val docsRoot = layout.projectDirectory.asFile.absolutePath
    val markdown = repositoryMarkdown
    val versionCatalog = layout.projectDirectory.file("gradle/libs.versions.toml")

    inputs.property("docsRoot", docsRoot)
    inputs.files(markdown).withPropertyName("markdown")
    inputs.file(versionCatalog).withPropertyName("versionCatalog")

    doLast {
        val root = File(inputs.properties["docsRoot"] as String)
        val files = inputs.files.files
            .filter { it.isFile && it.name.endsWith(".md") }
            .sortedBy { it.path }
        val catalog = inputs.files.files.first { it.name == "libs.versions.toml" }.readText()
        fun relative(file: File) = file.relativeTo(root).invariantSeparatorsPath

        fun bodyLines(file: File): List<String> {
            val lines = file.readLines()
            if (lines.firstOrNull()?.trim() != "---") return lines
            val end = (1 until lines.size).firstOrNull { lines[it].trim() == "---" } ?: return lines
            return lines.subList(end + 1, lines.size)
        }

        // Every relative link must resolve. Anchors, external URLs and absolute paths are ignored:
        // a fragment is a scroll target, not a file.
        val linkPattern = Regex("""\]\(([^)\s]+)\)""")
        val brokenLinks = mutableListOf<String>()
        var linkCount = 0
        files.forEach { file ->
            for (match in linkPattern.findAll(file.readText())) {
                val raw = match.groupValues[1]
                val isExternal = raw.startsWith("http://") || raw.startsWith("https://") ||
                    raw.startsWith("#") || raw.startsWith("mailto:") || raw.startsWith("/")
                if (isExternal) continue
                val path = raw.substringBefore('#')
                if (path.isEmpty()) continue
                linkCount += 1
                val target = File(file.parentFile, path.replace("%20", " ")).normalize()
                if (!target.exists()) brokenLinks += "${relative(file)} -> $raw"
            }
        }
        check(brokenLinks.isEmpty()) {
            "unresolved relative documentation links:\n" +
                brokenLinks.joinToString("\n") { "  $it" }
        }

        // English documents are the source of the pair; the Chinese file must exist. The one
        // exception is the synchronized operating-guide pair AGENTS.md names: CLAUDE.md / CLAUDE-ch.md.
        val pairs = files.filter { it.name.endsWith("-en.md") }.map { english ->
            val chinese = File(english.parentFile, english.name.removeSuffix("-en.md") + "-ch.md")
            check(chinese.isFile) {
                "${relative(english)} has no Chinese counterpart ${chinese.name}"
            }
            english to chinese
        }
        files.filter { it.name.endsWith("-ch.md") }.forEach { chinese ->
            val english = File(chinese.parentFile, chinese.name.removeSuffix("-ch.md") + "-en.md")
            if (!english.isFile) {
                check(chinese.name == "CLAUDE-ch.md") {
                    "${relative(chinese)} has no English counterpart ${english.name}"
                }
            }
        }

        // Structure, not prose: a section added to one language and not the other changes this
        // signature. Heading text differs by design, so only heading depth is compared.
        pairs.forEach { (english, chinese) ->
            val englishLines = bodyLines(english)
            val chineseLines = bodyLines(chinese)
            val englishHeadings = englishLines.map { it.takeWhile { char -> char == '#' }.length }
                .filter { it > 0 }
            val chineseHeadings = chineseLines.map { it.takeWhile { char -> char == '#' }.length }
                .filter { it > 0 }
            check(englishHeadings == chineseHeadings) {
                "documentation pair diverges in heading structure: " +
                    "${relative(english)} (${englishHeadings.size} headings) vs " +
                    "${relative(chinese)} (${chineseHeadings.size})"
            }

            fun fenceLanguages(lines: List<String>): List<String> {
                val fences = lines.map { it.trim() }.filter { it.startsWith("```") }
                check(fences.size % 2 == 0) { "unclosed code fence" }
                return fences.filterIndexed { index, _ -> index % 2 == 0 }.map { it.drop(3).trim() }
            }
            val englishFences = fenceLanguages(englishLines)
            val chineseFences = fenceLanguages(chineseLines)
            check(englishFences == chineseFences) {
                "documentation pair diverges in code blocks: " +
                    "${relative(english)} $englishFences vs ${relative(chinese)} $chineseFences"
            }

            val englishRows = englishLines.count { it.trimStart().startsWith("|") }
            val chineseRows = chineseLines.count { it.trimStart().startsWith("|") }
            check(englishRows == chineseRows) {
                "documentation pair diverges in table rows: " +
                    "${relative(english)} $englishRows vs ${relative(chinese)} $chineseRows"
            }
        }

        // README.md is the repository's front door; a stale version there contradicts the catalog.
        val version = Regex("""(?m)^miniapp\s*=\s*"([^"]+)"""")
            .find(catalog)?.groupValues?.get(1)
            ?: error("gradle/libs.versions.toml declares no miniapp version")
        val readme = root.resolve("README.md").readText()
        check("kmp-miniapp-sdk:$version" in readme) {
            "README.md must state the catalog's current version kmp-miniapp-sdk:$version"
        }

        // An accepted decision that the index forgets is unreachable from the documented entry point.
        val decisionDirectory = root.resolve("docs/decisions")
        var decisionCount = 0
        listOf("en", "ch").forEach { language ->
            val index = decisionDirectory.resolve("README-$language.md")
            check(index.isFile) { "missing ${relative(index)}" }
            val indexText = index.readText()
            val decisions = decisionDirectory.listFiles().orEmpty()
                .filter { it.isFile && it.name.matches(Regex("\\d{4}-.*-$language\\.md")) }
            check(decisions.isNotEmpty()) { "docs/decisions contains no $language decision files" }
            decisionCount = decisions.size
            decisions.forEach { decision ->
                check("(${decision.name})" in indexText) {
                    "${relative(index)} does not list ${decision.name}"
                }
            }
        }

        logger.lifecycle(
            "docs.files=${files.size} " +
                "docs.links=$linkCount " +
                "docs.pairs=${pairs.size} " +
                "docs.decisions=$decisionCount " +
                "docs.version=$version " +
                "docs.verified=true",
        )
    }
}
