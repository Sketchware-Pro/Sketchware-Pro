package mod.pranav.dependency.resolver

import android.os.Environment
import com.android.tools.r8.CompilationMode
import com.android.tools.r8.D8
import com.android.tools.r8.D8Command
import com.android.tools.r8.OutputMode
import com.google.gson.Gson
import com.w3wide.resolver.AndroidResolver
import com.w3wide.resolver.model.Coordinate
import com.w3wide.resolver.model.ResolutionError
import com.w3wide.resolver.model.ResolutionEvent
import com.w3wide.resolver.model.ResolutionListener
import com.w3wide.resolver.repo.MavenRepository
import kotlinx.coroutines.runBlocking
import mod.hey.studios.build.BuildSettings
import mod.hey.studios.util.Helper
import mod.jbk.build.BuiltInLibraries
import pro.sketchware.utility.FileUtil
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.util.regex.Pattern
import java.util.zip.ZipFile
import kotlin.io.path.readText
import kotlin.io.path.writeText

class DependencyResolver(
    private val groupId: String,
    private val artifactId: String,
    private val version: String,
    private val skipDependencies: Boolean,
    private val buildSettings: BuildSettings,
    /** The consuming project's minSdkVersion; drives D8 desugaring of library bytecode. */
    private val minApiLevel: Int = 21
) {
    companion object {
        private const val GOOGLE_MAVEN_URL = "https://dl.google.com/dl/android/maven2"
        private const val MAVEN_CENTRAL_URL = "https://repo.maven.apache.org/maven2"
        private const val JITPACK_URL = "https://jitpack.io"

        private val DEFAULT_REPOS = """
          |[
          |    {"url": "$GOOGLE_MAVEN_URL", "name": "Google Maven"},
          |    {"url": "$MAVEN_CENTRAL_URL", "name": "Maven Central"},
          |    {"url": "$JITPACK_URL", "name": "JitPack"}
          |]
        """.trimMargin()

        @JvmStatic
        fun getCacheDir(): File =
            File(FileUtil.getExternalStorageDir(), ".sketchware/libs/maven_cache")

        @JvmStatic
        fun getCacheSizeBytes(): Long {
            val dir = getCacheDir()
            if (!dir.exists()) return 0L
            return dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
        }

        @JvmStatic
        fun clearCache(): Boolean {
            val dir = getCacheDir()
            return !dir.exists() || dir.deleteRecursively()
        }
    }

    private val downloadPath: String =
        FileUtil.getExternalStorageDir() + "/.sketchware/libs/local_libs"

    private val cacheDir: File = getCacheDir()

    private val repositoriesJson = Paths.get(
        Environment.getExternalStorageDirectory().absolutePath,
        ".sketchware",
        "libs",
        "repositories.json"
    )

    private val configuredRepos: List<MavenRepository>

    init {
        if (Files.notExists(repositoriesJson)) {
            Files.createDirectories(repositoriesJson.parent)
            repositoriesJson.writeText(DEFAULT_REPOS)
        }
        val rawRepos: ArrayList<HashMap<String, Any>> =
            Gson().fromJson(repositoriesJson.readText(), Helper.TYPE_MAP_LIST) ?: arrayListOf()
        val seenUrls = mutableSetOf<String>()
        val repos = mutableListOf<MavenRepository>()
        for (entry in rawRepos) {
            val url = (entry["url"] as? String)?.trimEnd('/') ?: continue
            val name = (entry["name"] as? String)?.takeIf { it.isNotBlank() } ?: url
            if (seenUrls.add(url)) {
                val repoName = when (url) {
                    GOOGLE_MAVEN_URL -> MavenRepository.GOOGLE_MAVEN.name
                    MAVEN_CENTRAL_URL -> MavenRepository.MAVEN_CENTRAL.name
                    JITPACK_URL -> MavenRepository.JITPACK.name
                    else -> name
                }
                repos.add(MavenRepository(repoName, url))
            }
        }
        for (defaultRepo in MavenRepository.DEFAULTS) {
            if (seenUrls.add(defaultRepo.normalizedUrl)) {
                repos.add(defaultRepo)
            }
        }
        configuredRepos = repos
    }

    open class DependencyResolverCallback {
        open fun onResolving(artifact: Coordinate, dependency: Coordinate) {}
        open fun onResolutionComplete(artifact: Coordinate) {}
        open fun onArtifactNotFound(artifact: Coordinate) {}
        open fun onSkippingResolution(artifact: Coordinate) {}
        open fun onVersionNotFound(artifact: Coordinate) {}
        open fun onDependenciesNotFound(artifact: Coordinate) {}
        open fun onDownloadStart(artifact: Coordinate) {}
        open fun onDownloadEnd(artifact: Coordinate) {}
        open fun onDownloadEnd(artifact: Coordinate, fromCache: Boolean) {
            onDownloadEnd(artifact)
        }
        open fun onDownloadError(artifact: Coordinate, error: Throwable) {}
        open fun unzipping(artifact: Coordinate) {}
        open fun dexing(artifact: Coordinate) {}
        open fun onTaskCompleted(artifacts: List<String>) {}
        open fun onWarnings(warnings: List<String>) {}
        open fun dexingFailed(artifact: Coordinate, e: Exception) {}
        open fun invalidPackaging(artifact: Coordinate) {}
        open fun onResolutionError(error: Exception) {}
    }

    fun resolveDependency(callback: DependencyResolverCallback) = runBlocking {
        val rootCoord = Coordinate(groupId.trim(), artifactId.trim(), version.trim())
        val tempOutputDir = Files.createTempDirectory("sw-dep-download").toFile()

        try {
            val resolver = AndroidResolver.create {
                clearDefaultRepositories()
                configuredRepos.forEach { addRepository(it) }
                cacheDir = this@DependencyResolver.cacheDir
                skipTransitive = this@DependencyResolver.skipDependencies
                listener = ResolutionListener { event ->
                    when (event) {
                        is ResolutionEvent.Resolving ->
                            callback.onResolving(rootCoord, event.coordinate)
                        is ResolutionEvent.DownloadStarted ->
                            callback.onDownloadStart(event.artifact.coordinate)
                        is ResolutionEvent.DownloadCompleted ->
                            callback.onDownloadEnd(event.artifact.coordinate, event.fromCache)
                        else -> {}
                    }
                }
            }

            val result = try {
                resolver.resolveAndDownload(rootCoord, tempOutputDir)
            } catch (e: ResolutionError.NotFound) {
                callback.onArtifactNotFound(rootCoord)
                return@runBlocking
            } catch (e: Exception) {
                callback.onResolutionError(e)
                return@runBlocking
            }

            if (result.warnings.isNotEmpty()) {
                callback.onWarnings(result.warnings.map { it.message })
            }

            val rootArtifact = result.artifacts.firstOrNull { it.isRoot }
                ?: result.artifacts.firstOrNull()
            if (rootArtifact == null) {
                callback.onArtifactNotFound(rootCoord)
                return@runBlocking
            }
            if (!rootArtifact.isBinary) {
                callback.invalidPackaging(rootArtifact.coordinate)
                return@runBlocking
            }

            val libraryJars = listOf(
                BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH.toPath()
                    .resolve("core-lambda-stubs.jar"),
                Paths.get(
                    buildSettings.getValue(
                        BuildSettings.SETTING_ANDROID_JAR_PATH,
                        BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH.resolve("android.jar").absolutePath
                    )
                )
            )
            val artifactsToProcess = if (skipDependencies) {
                callback.onSkippingResolution(rootArtifact.coordinate)
                listOf(rootArtifact)
            } else {
                result.binaryArtifacts
            }

            val incomingArtifactIds = artifactsToProcess.map { it.coordinate.artifactId }.toSet()
            val dependencyClasspath = mutableListOf<Path>()
            buildSettings.getValue(BuildSettings.SETTING_CLASSPATH, "")
                .split(":")
                .filter { it.isNotEmpty() }
                .map { Paths.get(it) }
                .filterNot { path ->
                    val parentName = path.parent?.fileName?.toString() ?: return@filterNot false
                    incomingArtifactIds.any { id ->
                        parentName == id || parentName.startsWith("$id-v")
                    }
                }
                .forEach { dependencyClasspath.add(it) }

            val preparedJars = mutableListOf<Pair<Coordinate, Path>>()
            for (artifact in artifactsToProcess) {
                val downloaded = artifact.file
                if (downloaded == null || !downloaded.isFile) {
                    callback.onDependenciesNotFound(artifact.coordinate)
                    return@runBlocking
                }

                val targetDir = Paths.get(downloadPath, dirName(artifact.coordinate))
                val targetFile = targetDir.resolve("classes.${artifact.extension}")
                Files.createDirectories(targetDir)
                Files.copy(downloaded.toPath(), targetFile, StandardCopyOption.REPLACE_EXISTING)

                if (artifact.extension == "aar") {
                    callback.unzipping(artifact.coordinate)
                    unzip(targetFile)
                    Files.deleteIfExists(targetFile)
                    val packageName = findPackageName(targetDir.toAbsolutePath().toString(), artifact.coordinate.groupId)
                    targetDir.resolve("config").writeText(packageName)
                }

                val jar = targetDir.resolve("classes.jar")
                if (Files.notExists(jar)) {
                    callback.onDependenciesNotFound(artifact.coordinate)
                    return@runBlocking
                }

                preparedJars.add(artifact.coordinate to jar)
                dependencyClasspath.add(jar)
            }

            var dexFailed = false
            for ((coord, jar) in preparedJars) {
                callback.dexing(coord)
                try {
                    compileJar(
                        jar,
                        dependencyClasspath.toMutableList().apply { remove(jar) },
                        libraryJars
                    )
                    callback.onResolutionComplete(coord)
                } catch (e: Exception) {
                    dexFailed = true
                    callback.dexingFailed(coord, e)
                }
            }

            if (dexFailed) return@runBlocking

            callback.onTaskCompleted(preparedJars.map { (coord, _) -> dirName(coord) }.distinct())
        } finally {
            tempOutputDir.deleteRecursively()
        }
    }

    private fun findPackageName(path: String, defaultValue: String): String {
        val manifest =
            File(path).walk().firstOrNull { it.isFile && it.name == "AndroidManifest.xml" }
        val content = manifest?.readText() ?: return defaultValue
        val p = Pattern.compile("<manifest.*package=\"(.*?)\"", Pattern.DOTALL)
        val m = p.matcher(content)
        if (m.find()) {
            return m.group(1) ?: defaultValue
        }
        return defaultValue
    }

    private fun dirName(coord: Coordinate) = "${coord.artifactId}-v${coord.version}-api$minApiLevel"

    private fun unzip(path: Path) {
        ZipFile(path.toFile()).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                val entryDestination = path.parent.resolve(entry.name)
                if (entry.isDirectory) {
                    Files.createDirectories(entryDestination)
                } else {
                    Files.createDirectories(entryDestination.parent)
                    zip.getInputStream(entry).use { input ->
                        Files.newOutputStream(entryDestination).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
    }

    private fun compileJar(jarFile: Path, jars: List<Path>, libraryJars: List<Path>) {
        Files.createDirectories(jarFile.parent)
        D8.run(
            D8Command.builder().setIntermediate(true).setMode(CompilationMode.RELEASE)
                .setMinApiLevel(minApiLevel)
                .addProgramFiles(jarFile).addLibraryFiles(libraryJars).addClasspathFiles(jars)
                .setOutput(jarFile.parent, OutputMode.DexIndexed).build()
        )
    }
}
