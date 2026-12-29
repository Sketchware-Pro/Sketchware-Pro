package pro.sketchware.activities.libraries

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.besome.sketch.lib.base.BaseAppCompatActivity
import mod.jbk.build.BuildProgressReceiver
import mod.jbk.build.BuiltInLibraries
import mod.jbk.build.BuiltInLibraries.LibraryRelease
import pro.sketchware.R
import pro.sketchware.databinding.ActivityDownloadBuiltInLibrariesBinding
import java.util.concurrent.Executors

class DownloadBuiltInLibrariesActivity : BaseAppCompatActivity() {

    private lateinit var binding: ActivityDownloadBuiltInLibrariesBinding
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val releases = mutableListOf<LibraryRelease>()

    @Volatile
    private var isBusy = false
    private var selectedIndex = 0
    private var isCompleted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdgeNoContrast()
        super.onCreate(savedInstanceState)

        binding = ActivityDownloadBuiltInLibrariesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        ViewCompat.setOnApplyWindowInsetsListener(binding.scrollView) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(
                left = insets.left,
                right = insets.right,
                bottom = insets.bottom
            )
            windowInsets
        }
        updateInstalledVersionLabel()

        binding.versionDropdown.setOnItemClickListener { _, _, position, _ ->
            selectedIndex = position
            isCompleted = false
            binding.actionButton.setText(R.string.download_libraries_action_download)
            binding.statusText.setText(R.string.download_libraries_status_ready)
            binding.progressIndicator.progress = 0
        }

        binding.actionButton.setOnClickListener {
            if (isBusy) return@setOnClickListener
            when {
                isCompleted -> {
                    setResult(RESULT_OK)
                    finish()
                }
                releases.isEmpty() -> loadReleases()
                else -> startDownload(releases[selectedIndex])
            }
        }

        loadReleases()
    }

    private fun updateInstalledVersionLabel() {
        val installed = BuiltInLibraries.getInstalledBuiltInLibrariesVersion()
        if (!installed.isNullOrEmpty()) {
            binding.installedVersionText.text =
                getString(R.string.download_libraries_installed_version, installed)
        } else {
            binding.installedVersionText.setText(R.string.download_libraries_not_installed)
        }
    }

    private fun loadReleases() {
        isBusy = true
        binding.actionButton.isEnabled = false
        binding.versionInputLayout.isEnabled = false
        binding.progressIndicator.isIndeterminate = true
        binding.statusText.setText(R.string.download_libraries_status_fetching)

        executor.execute {
            try {
                val fetched = BuiltInLibraries.fetchAvailableLibraryReleases()
                mainHandler.post {
                    isBusy = false
                    if (isFinishing || isDestroyed) return@post
                    releases.clear()
                    releases.addAll(fetched)
                    binding.progressIndicator.isIndeterminate = false
                    binding.progressIndicator.progress = 0

                    if (releases.isEmpty()) {
                        binding.statusText.text =
                            getString(R.string.download_libraries_status_fetch_failed, "No releases found")
                        binding.actionButton.setText(R.string.download_libraries_action_retry)
                        binding.actionButton.isEnabled = true
                        return@post
                    }

                    val installed = BuiltInLibraries.getInstalledBuiltInLibrariesVersion()
                    val labels = releases.map { release ->
                        val label = release.displayName()
                        if (release.tagName == installed) "$label (Installed)" else label
                    }
                    val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, labels)
                    binding.versionDropdown.setAdapter(adapter)
                    selectedIndex = 0
                    binding.versionDropdown.setText(labels[0], false)
                    binding.versionInputLayout.isEnabled = true
                    binding.statusText.setText(R.string.download_libraries_status_ready)
                    binding.actionButton.setText(R.string.download_libraries_action_download)
                    binding.actionButton.isEnabled = true
                }
            } catch (e: Exception) {
                val error = e.message ?: e.javaClass.simpleName
                mainHandler.post {
                    isBusy = false
                    if (isFinishing || isDestroyed) return@post
                    binding.progressIndicator.isIndeterminate = false
                    binding.progressIndicator.progress = 0
                    binding.statusText.text =
                        getString(R.string.download_libraries_status_fetch_failed, error)
                    binding.actionButton.setText(R.string.download_libraries_action_retry)
                    binding.actionButton.isEnabled = true
                }
            }
        }
    }

    private fun startDownload(release: LibraryRelease) {
        isBusy = true
        isCompleted = false
        binding.actionButton.isEnabled = false
        binding.versionInputLayout.isEnabled = false
        binding.progressIndicator.isIndeterminate = true

        executor.execute {
            try {
                BuiltInLibraries.downloadAndExtractBuiltInLibraries(
                    release,
                    BuildProgressReceiver { message, progress ->
                        mainHandler.post {
                            if (isFinishing || isDestroyed) return@post
                            if (progress < 0) {
                                binding.progressIndicator.isIndeterminate = true
                            } else {
                                binding.progressIndicator.isIndeterminate = false
                                binding.progressIndicator.setProgress(progress, true)
                            }
                            binding.statusText.text = message
                        }
                    }
                )
                mainHandler.post {
                    isBusy = false
                    isCompleted = true
                    if (isFinishing || isDestroyed) return@post
                    updateInstalledVersionLabel()
                    binding.progressIndicator.isIndeterminate = false
                    binding.progressIndicator.progress = 100
                    binding.statusText.setText(R.string.download_libraries_status_completed)
                    binding.versionInputLayout.isEnabled = true
                    binding.actionButton.setText(R.string.download_libraries_action_done)
                    binding.actionButton.isEnabled = true
                }
            } catch (e: Exception) {
                val error = e.message ?: e.javaClass.simpleName
                mainHandler.post {
                    isBusy = false
                    if (isFinishing || isDestroyed) return@post
                    binding.progressIndicator.isIndeterminate = false
                    binding.progressIndicator.progress = 0
                    binding.versionInputLayout.isEnabled = true
                    binding.statusText.text =
                        getString(R.string.download_libraries_status_failed, error)
                    binding.actionButton.setText(R.string.download_libraries_action_retry)
                    binding.actionButton.isEnabled = true
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdownNow()
    }
}
