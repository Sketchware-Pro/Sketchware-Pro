package mod.pranav.build

import a.a.a.yq
import android.os.Process
import com.android.tools.r8.CompilationMode
import com.android.tools.r8.OutputMode
import com.android.tools.r8.R8
import com.android.tools.r8.R8Command
import com.android.tools.r8.origin.Origin
import com.google.firebase.crashlytics.FirebaseCrashlytics
import mod.hey.studios.project.proguard.ProguardHandler
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.util.concurrent.Executors

class R8Compiler(
    private val rules: MutableList<String>,
    private val configs: Array<String>,
    val libs: Array<String>,
    private val inputs: Array<String>,
    private val minApi: Int,
    val yq: yq,
    private val emitBuildMetadata: Boolean = false
) {

    fun compile() {
        val outputDir = File(yq.binDirectoryPath, "dex")
        outputDir.deleteRecursively()
        outputDir.mkdirs()
        val r8MetadataFile = File(yq.binDirectoryPath, "r8.json")
        r8MetadataFile.delete()
        val output = outputDir.toPath()
        val commandBuilder = R8Command.builder()
            .addProgramFiles(inputs.map { Paths.get(it) })
            .addProguardConfiguration(rules, Origin.unknown())
            .addProguardConfigurationFiles(configs.map { Paths.get(it) })
            .setProguardMapOutputPath(Paths.get(yq.proguardMappingPath))
            .setMinApiLevel(minApi)
            .addLibraryFiles(libs.map { Paths.get(it) })
            .setOutput(output, OutputMode.DexIndexed)
            .setMode(CompilationMode.RELEASE)
        if (emitBuildMetadata) {
            commandBuilder.setBuildMetadataConsumer { metadata ->
                r8MetadataFile.writeText(metadata.toJson())
            }
        }
        val command = commandBuilder.build()

        /*
         * By default, R8 uses every CPU core, which heats up phones and multiplies peak memory use.
         * Use a few low priority threads instead, it's slower but much cooler and more stable.
         */
        val threads = ProguardHandler(yq.sc_id).getR8Threads()
        fun telemetry(stage: String) {
            try {
                val runtime = Runtime.getRuntime()
                val usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
                val maxMb = runtime.maxMemory() / (1024L * 1024L)
                val active = Thread.activeCount()
                println("R8Compiler $stage: activeThreads=$active workerThreads=$threads heapUsed=${usedMb}MB/${maxMb}MB")
                FirebaseCrashlytics.getInstance().apply {
                    setCustomKey("telemetry_stage", stage)
                    setCustomKey("active_threads", active)
                    setCustomKey("shrinker_worker_threads", threads)
                    setCustomKey("heap_used_mb", usedMb)
                    setCustomKey("heap_max_mb", maxMb)
                }
            } catch (_: Throwable) {
            }
        }
        System.gc()
        telemetry("r8_run_start")
        val executor = Executors.newFixedThreadPool(threads) { runnable ->
            Thread {
                Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT)
                runnable.run()
            }
        }

        try {
            R8.run(command, executor)
            telemetry("r8_run_success")
        } catch (t: Throwable) {
            telemetry("r8_run_failure")
            try {
                val crashlytics = FirebaseCrashlytics.getInstance()
                crashlytics.setCustomKey("compiler_phase", "R8.run")
                crashlytics.setCustomKey("r8_threads", threads)
                crashlytics.setCustomKey("r8_min_api", minApi)
                crashlytics.setCustomKey("r8_inputs_count", inputs.size)
                crashlytics.setCustomKey("r8_libs_count", libs.size)
                crashlytics.log("R8.run failed with ${t.javaClass.simpleName}: ${t.message}")
                crashlytics.recordException(t)
            } catch (_: Throwable) {
            }
            throw t
        } finally {
            executor.shutdown()
        }
    }
}
