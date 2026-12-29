package mod.pranav.dependency.resolver

import android.os.Environment
import com.android.tools.r8.CompilationMode
import com.android.tools.r8.D8
import com.android.tools.r8.D8Command
import com.android.tools.r8.OutputMode
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import mod.hey.studios.build.BuildSettings
import mod.hey.studios.util.Helper
import mod.jbk.build.BuiltInLibraries
import org.cosmic.ide.dependency.resolver.api.Artifact
import org.cosmic.ide.dependency.resolver.api.EventReciever
import org.cosmic.ide.dependency.resolver.api.Repository
import org.cosmic.ide.dependency.resolver.eventReciever
import org.cosmic.ide.dependency.resolver.getArtifact
import org.cosmic.ide.dependency.resolver.repositories
import pro.sketchware.utility.FileUtil
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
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

        private val DEFAULT_REPOS = """
          |[
          |    {"url": "$GOOGLE_MAVEN_URL", "name": "Google Maven"},
          |    {"url": "https://repo.maven.apache.org/maven2", "name": "Apache Maven"},
          |    {"url": "https://maven.atlassian.com/content/repositories/atlassian-public", "name": "Atlassian"},
          |    {"url": "https://oss.sonatype.org/content/repositories/releases", "name": "Sonatype"},
          |    {"url": "https://repo.spring.io/plugins-release", "name": "Spring Plugins"},
          |    {"url": "https://repo.spring.io/libs-milestone", "name": "Spring Milestone"}
          |]
        """.trimMargin()
    }

    private val downloadPath: String =
        FileUtil.getExternalStorageDir() + "/.sketchware/libs/local_libs"

    private val repositoriesJson = Paths.get(
        Environment.getExternalStorageDirectory().absolutePath,
        ".sketchware",
        "libs",
        "repositories.json"
    )

    init {
        if (Files.notExists(repositoriesJson)) {
            Files.createDirectories(repositoriesJson.parent)
            repositoriesJson.writeText(DEFAULT_REPOS)
        }
        val configuredRepositories: ArrayList<HashMap<String, Any>> =
            Gson().fromJson(repositoriesJson.readText(), Helper.TYPE_MAP_LIST)
        val googleMavenIndex = configuredRepositories.indexOfFirst {
            (it["url"] as? String)?.trimEnd('/') == GOOGLE_MAVEN_URL
        }
        if (googleMavenIndex < 0) {
            configuredRepositories.add(
                0,
                hashMapOf("url" to GOOGLE_MAVEN_URL, "name" to "Google Maven")
            )
            repositoriesJson.writeText(Gson().toJson(configuredRepositories))
        } else if (googleMavenIndex > 0) {
            val googleMaven = configuredRepositories.removeAt(googleMavenIndex)
            configuredRepositories.add(0, googleMaven)
            repositoriesJson.writeText(Gson().toJson(configuredRepositories))
        }
        repositories.clear()
        val seenUrls = mutableSetOf<String>()
        configuredRepositories.forEach {
            val url: String? = (it["url"] as? String)?.trimEnd('/')
            if (url != null && seenUrls.add(url)) {
                repositories.add(object : Repository {
                    override fun getName(): String {
                        return it["name"] as String
                    }

                    override fun getURL(): String {
                        return url
                    }
                })
            }
        }
    }

    open class DependencyResolverCallback : EventReciever() {
        override fun artifactFound(artifact: Artifact) {}
        override fun onArtifactNotFound(artifact: Artifact) {}
        override fun onFetchingLatestVersion(artifact: Artifact) {}
        override fun onFetchedLatestVersion(artifact: Artifact, version: String) {}
        override fun onResolving(artifact: Artifact, dependency: Artifact) {}
        override fun onResolutionComplete(artifact: Artifact) {}
        override fun onSkippingResolution(artifact: Artifact) {}
        override fun onVersionNotFound(artifact: Artifact) {}
        override fun onDependenciesNotFound(artifact: Artifact) {}
        override fun onInvalidScope(artifact: Artifact, scope: String) {}
        override fun onInvalidPOM(artifact: Artifact) {}
        override fun onDownloadStart(artifact: Artifact) {}
        override fun onDownloadEnd(artifact: Artifact) {}
        override fun onDownloadError(artifact: Artifact, error: Throwable) {}
        open fun unzipping(artifact: Artifact) {}
        open fun dexing(artifact: Artifact) {}
        open fun onTaskCompleted(artifacts: List<String>) {}
        open fun dexingFailed(artifact: Artifact, e: Exception) {}
        open fun invalidPackaging(artifact: Artifact) {}
        open fun onResolutionError(error: Exception) {}
    }

    fun resolveDependency(callback: DependencyResolverCallback) = runBlocking {
        var downloadFailed = false
        eventReciever = object : EventReciever() {
            override fun artifactFound(artifact: Artifact) = callback.artifactFound(artifact)
            override fun onArtifactNotFound(artifact: Artifact) = callback.onArtifactNotFound(artifact)
            override fun onFetchingLatestVersion(artifact: Artifact) = callback.onFetchingLatestVersion(artifact)
            override fun onFetchedLatestVersion(artifact: Artifact, version: String) = callback.onFetchedLatestVersion(artifact, version)
            override fun onResolving(artifact: Artifact, dependency: Artifact) = callback.onResolving(artifact, dependency)
            override fun onResolutionComplete(artifact: Artifact) = callback.onResolutionComplete(artifact)
            override fun onSkippingResolution(artifact: Artifact) = callback.onSkippingResolution(artifact)
            override fun onVersionNotFound(artifact: Artifact) = callback.onVersionNotFound(artifact)
            override fun onDependenciesNotFound(artifact: Artifact) = callback.onDependenciesNotFound(artifact)
            override fun onInvalidScope(artifact: Artifact, scope: String) = callback.onInvalidScope(artifact, scope)
            override fun onInvalidPOM(artifact: Artifact) = callback.onInvalidPOM(artifact)
            override fun onDownloadStart(artifact: Artifact) = callback.onDownloadStart(artifact)
            override fun onDownloadEnd(artifact: Artifact) = callback.onDownloadEnd(artifact)
            override fun onDownloadError(artifact: Artifact, error: Throwable) {
                downloadFailed = true
                callback.onDownloadError(artifact, error)
            }
        }
        val dependency = try {
            getArtifact(groupId, artifactId, version)
        } catch (error: Exception) {
            callback.onResolutionError(error)
            return@runBlocking
        } ?: return@runBlocking

        if (dependency.extension != "jar" && dependency.extension != "aar") {
            callback.invalidPackaging(dependency)
            return@runBlocking
        }

        val libraryJars = listOf(
            BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH.toPath()
                .resolve("core-lambda-stubs.jar"), Paths.get(
                buildSettings.getValue(
                    BuildSettings.SETTING_ANDROID_JAR_PATH,
                    BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH.resolve("android.jar").absolutePath
                )
            )
        )
        val dependencyClasspath = mutableListOf<Path>()

        val classpath = buildSettings.getValue(BuildSettings.SETTING_CLASSPATH, "")

        classpath.split(":").forEach {
            if (it.isEmpty()) return@forEach
            dependencyClasspath.add(Paths.get(it))
        }

        try {
            val targetFile = File(downloadPath + "/${dirName(dependency)}/classes.${dependency.extension}")
            targetFile.parentFile?.mkdirs()
            dependency.downloadTo(targetFile)
        } catch (e: Exception) {
            callback.onDownloadError(dependency, e)
            return@runBlocking
        }
        if (downloadFailed) return@runBlocking

        if (dependency.extension == "aar") {
            callback.unzipping(dependency)
            unzip(
                Paths.get(
                    downloadPath,
                    "${dirName(dependency)}",
                    "classes.aar"
                )
            )
            Files.delete(
                Paths.get(
                    downloadPath,
                    "${dirName(dependency)}",
                    "classes.aar"
                )
            )
            val packageName = findPackageName(
                Paths.get(downloadPath, "${dirName(dependency)}")
                    .toAbsolutePath().toString(),
                dependency.groupId
            )
            Paths.get(downloadPath, "${dirName(dependency)}", "config")
                .writeText(packageName)
        }

        val jar = Paths.get(
            downloadPath,
            "${dirName(dependency)}",
            "classes.jar"
        )

        callback.dexing(dependency)
        try {
            compileJar(jar, dependencyClasspath, libraryJars)
            callback.onResolutionComplete(dependency)
        } catch (e: Exception) {
            downloadFailed = true
            callback.dexingFailed(dependency, e)
            return@runBlocking
        }

        if (skipDependencies) {
            callback.onSkippingResolution(dependency)
            callback.onTaskCompleted(listOf("${dirName(dependency)}"))
            return@runBlocking
        }
        dependency.resolveDependencyTree()

        dependency.getAllDependencies().forEach { dep ->
            println("Resolving dependency: ${dep.artifactId} v${dep.version}")
            if (dep.extension != "jar" && dep.extension != "aar") {
                downloadFailed = true
                callback.invalidPackaging(dep)
                return@runBlocking
            }

            if (dep.version.isEmpty()) {
                downloadFailed = true
                callback.onVersionNotFound(dep)
                return@runBlocking
            }

            val path = Paths.get(
                downloadPath,
                "${dirName(dep)}",
                "classes.${dep.extension}"
            )

            try {
                Files.createDirectories(path.parent)
                dep.downloadTo(File(path.toString()))
            } catch (e: Exception) {
                callback.onDownloadError(dep, e)
                return@runBlocking
            }
            if (downloadFailed) return@runBlocking

            if (dep.extension == "aar") {
                callback.unzipping(dep)
                unzip(path)
                Files.delete(path)
                val packageName =
                    findPackageName(path.parent.toAbsolutePath().toString(), dep.groupId)
                path.parent.resolve("config").writeText(packageName)
            }

            val jar = if (dep.extension == "jar") path else Paths.get(
                downloadPath, "${dirName(dep)}", "classes.jar"
            )
            if (Files.notExists(jar)) {
                downloadFailed = true
                callback.onDependenciesNotFound(dep)
                return@runBlocking
            }

            dependencyClasspath.add(jar)
        }

        dependency.getAllDependencies().forEach { dep ->
            val jar = Paths.get(downloadPath, "${dirName(dep)}", "classes.jar")

            callback.dexing(dep)
            try {
                compileJar(
                    jar, dependencyClasspath.toMutableList().apply { remove(jar) }, libraryJars
                )
                callback.onResolutionComplete(dep)
            } catch (e: Exception) {
                downloadFailed = true
                callback.dexingFailed(dep, e)
                return@forEach
            }
        }

        if (downloadFailed) return@runBlocking

        callback.onTaskCompleted(
            // dirName, not the bare name: downloads/compilation write into -api<min> dirs
            // since the DEX cache split; the completion callback must name the same dirs.
            (listOf(dirName(dependency)) + dependency.getAllDependencies().map { dirName(it) }).distinct())
    }

    private fun findPackageName(path: String, defaultValue: String): String {
        val manifest =
            File(path).walk().filter { it.isFile && it.name == "AndroidManifest.xml" }.firstOrNull()
        val content = manifest?.readText() ?: return defaultValue
        val p = Pattern.compile("<manifest.*package=\"(.*?)\"", Pattern.DOTALL)
        val m = p.matcher(content)
        if (m.find()) {
            return m.group(1)!!
        }

        return defaultValue
    }

    /**
     * Per-project directory name for a resolved artifact. The compiled classes.dex is
     * desugared for [minApiLevel] (the consuming project's minSdk), so the level must be
     * part of the cache path: otherwise a project with a higher minSdk overwrites the
     * DEX a lower-minSdk project still builds against (stale output = runtime crashes
     * on old devices).
     */
    private fun dirName(dep: Artifact) = "${dep.artifactId}-v${dep.version}-api$minApiLevel"

    private fun unzip(path: Path) {
        val zipFile = ZipFile(path.toFile())
        zipFile.use { zip ->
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
