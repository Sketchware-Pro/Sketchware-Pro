package dev.aldi.sayuti.editor.manage;


import static android.net.ConnectivityManager.NetworkCallback;

import android.app.Activity;
import android.content.Context;
import android.net.ConnectivityManager;
import static dev.aldi.sayuti.editor.manage.LocalLibrariesUtil.createLibraryMap;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.Gson;

import com.w3wide.resolver.model.Coordinate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import mod.hey.studios.build.BuildSettings;
import mod.hey.studios.util.Helper;
import mod.jbk.build.BuiltInLibraries;
import mod.pranav.dependency.resolver.DependencyResolver;
import pro.sketchware.R;
import pro.sketchware.databinding.LibraryDownloaderDialogBinding;
import pro.sketchware.utility.FileUtil;
import pro.sketchware.utility.SketchwareUtil;

public class LibraryDownloaderDialogFragment extends BottomSheetDialogFragment {
    private LibraryDownloaderDialogBinding binding;

    private DependencyDownloadAdapter dependencyAdapter;
    private final List<DependencyDownloadItem> downloadItems = new ArrayList<>();
    private final List<String> resolutionWarnings = new ArrayList<>();
    private ExecutorService downloadExecutor;

    private final Gson gson = new Gson();
    private BuildSettings buildSettings;
    private int minSdk = 21;

    private boolean notAssociatedWithProject;
    private String dependencyName;
    private String localLibFile;
    private OnLibraryDownloadedTask onLibraryDownloadedTask;

    private ConnectivityManager connectivityManager;
    private NetworkCallback networkCallback;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = LibraryDownloaderDialogBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (downloadExecutor != null && !downloadExecutor.isShutdown()) {
            downloadExecutor.shutdownNow();
        }
        unregisterNetworkCallback();
        binding = null;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() == null) return;

        dependencyAdapter = new DependencyDownloadAdapter();
        binding.dependenciesRecyclerView.setAdapter(dependencyAdapter);
        binding.dependenciesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        downloadExecutor = Executors.newSingleThreadExecutor();

        notAssociatedWithProject = getArguments().getBoolean("notAssociatedWithProject", false);
        buildSettings = (BuildSettings) getArguments().getSerializable("buildSettings");
        localLibFile = getArguments().getString("localLibFile");
        minSdk = getArguments().getInt("minSdk", 21);

        binding.btnDownload.setOnClickListener(v -> initDownloadFlow());
        binding.btnClearCache.setOnClickListener(v -> clearMavenCache());
        refreshCacheSize();

        connectivityManager = (ConnectivityManager) requireContext().getSystemService(Context.CONNECTIVITY_SERVICE);
        registerNetworkCallback();
    }

    private void registerNetworkCallback() {
        networkCallback = new NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                super.onAvailable(network);
                Activity activity = getActivity();
                if (isAdded() && activity != null && binding != null) {
                    activity.runOnUiThread(() -> {
                        if (isAdded() && binding != null) {
                            binding.btnDownload.setEnabled(true);
                        }
                    });
                }
            }

            @Override
            public void onLost(@NonNull Network network) {
                super.onLost(network);
                Activity activity = getActivity();
                if (isAdded() && activity != null && binding != null) {
                    activity.runOnUiThread(() -> {
                        if (isAdded() && binding != null) {
                            binding.btnDownload.setEnabled(false);
                        }
                    });
                }
            }
        };
        connectivityManager.registerDefaultNetworkCallback(networkCallback);
        // Initial check
        binding.btnDownload.setEnabled(isNetworkAvailable());
    }

    private void unregisterNetworkCallback() {
        if (connectivityManager != null && networkCallback != null) {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        }
    }

    public void setOnLibraryDownloadedTask(OnLibraryDownloadedTask onLibraryDownloadedTask) {
        this.onLibraryDownloadedTask = onLibraryDownloadedTask;
    }

    private void initDownloadFlow() {
        dependencyName = Helper.getText(binding.dependencyInput);
        if (dependencyName.isEmpty()) {
            binding.dependencyInputLayout.setError(Helper.getResString(R.string.library_downloader_enter_dependency));
            binding.dependencyInputLayout.setErrorEnabled(true);
            return;
        }

        var parts = dependencyName.split(":");
        if (parts.length != 3) {
            binding.dependencyInputLayout.setError(Helper.getResString(R.string.library_downloader_invalid_dependency_format));
            binding.dependencyInputLayout.setErrorEnabled(true);
            return;
        }

        showDownloadConfirmationDialog(parts[0], parts[1], parts[2]);
    }

    private void showDownloadConfirmationDialog(String group, String artifact, String version) {
        boolean skipSubdependencies = binding.cbSkipSubdependencies.isChecked();

        String message;
        if (skipSubdependencies) {
            message = Helper.getResString(R.string.library_downloader_confirm_download_dependency, dependencyName);
        } else {
            message = Helper.getResString(R.string.library_downloader_confirm_download_dependency_with_subs, dependencyName);
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.common_word_confirm_download)
                .setMessage(message)
                .setPositiveButton(R.string.common_word_download, (dialog, which) -> startDownloadProcess(group, artifact, version))
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    private void startDownloadProcess(String group, String artifact, String version) {
        binding.dependencyInputLayout.setErrorEnabled(false);

        binding.dependencyInfo.setVisibility(View.GONE);
        binding.overallProgress.setVisibility(View.VISIBLE);
        binding.dependenciesRecyclerView.setVisibility(View.VISIBLE);

        resolutionWarnings.clear();
        setDownloadState(true);

        var resolver = new DependencyResolver(group, artifact, version,
                binding.cbSkipSubdependencies.isChecked(), buildSettings, minSdk);
        var handler = new Handler(Looper.getMainLooper());

        downloadExecutor.execute(() -> {
            BuiltInLibraries.maybeExtractAndroidJar((message, progress) ->
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        binding.overallProgress.setIndeterminate(true);
                    }));
            BuiltInLibraries.maybeExtractCoreLambdaStubsJar();

            resolver.resolveDependency(new DependencyResolver.DependencyResolverCallback() {
                @Override
                public void onResolving(@NonNull Coordinate artifact, @NonNull Coordinate dependency) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        DependencyDownloadItem item = findOrCreateDependencyItem(dependency);
                        item.setState(DependencyDownloadItem.DownloadState.RESOLVING);
                        dependencyAdapter.updateDependency(item);
                    });
                }

                @Override
                public void onResolutionComplete(@NonNull Coordinate dep) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        updateDependencyState(dep, DependencyDownloadItem.DownloadState.COMPLETED);
                    });
                }

                @Override
                public void onArtifactNotFound(@NonNull Coordinate dep) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        setDownloadState(false);
                        SketchwareUtil.showAnErrorOccurredDialog(getActivity(), Helper.getResString(R.string.library_downloader_dependency_not_found, dep));
                    });
                }

                @Override
                public void onSkippingResolution(@NonNull Coordinate dep) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        DependencyDownloadItem item = findOrCreateDependencyItem(dep);
                        item.setState(DependencyDownloadItem.DownloadState.COMPLETED);
                        dependencyAdapter.updateDependency(item);
                    });
                }

                @Override
                public void onVersionNotFound(@NonNull Coordinate dep) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        DependencyDownloadItem item = findOrCreateDependencyItem(dep);
                        String message = Helper.getResString(R.string.library_downloader_version_not_available);
                        item.setError(message);
                        dependencyAdapter.updateDependency(item);
                        setDownloadState(false);
                        SketchwareUtil.showAnErrorOccurredDialog(getActivity(), dep + ": " + message);
                    });
                }

                @Override
                public void onResolutionError(@NonNull Exception error) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        setDownloadState(false);
                        SketchwareUtil.showAnErrorOccurredDialog(getActivity(),
                                Helper.getResString(R.string.library_downloader_failed_to_resolve_dependency, dependencyName, Log.getStackTraceString(error)));
                    });
                }

                @Override
                public void onDependenciesNotFound(@NonNull Coordinate dep) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        DependencyDownloadItem item = findOrCreateDependencyItem(dep);
                        String message = Helper.getResString(R.string.library_downloader_dependencies_not_found);
                        item.setError(message);
                        dependencyAdapter.updateDependency(item);
                        setDownloadState(false);
                        SketchwareUtil.showAnErrorOccurredDialog(getActivity(), dep + ": " + message);
                    });
                }

                @Override
                public void invalidPackaging(@NonNull Coordinate dep) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        DependencyDownloadItem item = findOrCreateDependencyItem(dep);
                        String message = Helper.getResString(R.string.library_downloader_invalid_packaging);
                        item.setError(message);
                        dependencyAdapter.updateDependency(item);
                        setDownloadState(false);
                        SketchwareUtil.showAnErrorOccurredDialog(getActivity(), dep + ": " + message);
                    });
                }

                @Override
                public void onDownloadStart(@NonNull Coordinate dep) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        setDownloadState(true);
                        DependencyDownloadItem item = findOrCreateDependencyItem(dep);
                        item.setState(DependencyDownloadItem.DownloadState.DOWNLOADING);
                        dependencyAdapter.updateDependency(item);
                        updateOverallProgress();
                    });
                }

                @Override
                public void onDownloadEnd(@NonNull Coordinate dep, boolean fromCache) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        DependencyDownloadItem item = findOrCreateDependencyItem(dep);
                        item.setFromCache(fromCache);
                        item.setState(DependencyDownloadItem.DownloadState.COMPLETED);
                        dependencyAdapter.updateDependency(item);
                        updateOverallProgress();
                    });
                }

                @Override
                public void onDownloadError(@NonNull Coordinate dep, @NonNull Throwable e) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        DependencyDownloadItem item = findOrCreateDependencyItem(dep);
                        item.setError(e.getMessage());
                        dependencyAdapter.updateDependency(item);
                        setDownloadState(false);
                        SketchwareUtil.showAnErrorOccurredDialog(getActivity(),
                                "Downloading dependency '" + dep + "' failed: " + Log.getStackTraceString(e));
                    });
                }

                @Override
                public void unzipping(@NonNull Coordinate artifact) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        updateDependencyState(artifact, DependencyDownloadItem.DownloadState.UNZIPPING);
                    });
                }

                @Override
                public void dexing(@NonNull Coordinate dep) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        updateDependencyState(dep, DependencyDownloadItem.DownloadState.DEXING);
                    });
                }

                @Override
                public void dexingFailed(@NonNull Coordinate dependency, @NonNull Exception e) {
                    handler.post(() -> {
                        if (!isAdded() || binding == null) return;
                        DependencyDownloadItem item = findOrCreateDependencyItem(dependency);
                        item.setError(Helper.getResString(R.string.library_downloader_dexing_failed, e.getMessage()));
                        dependencyAdapter.updateDependency(item);
                        setDownloadState(false);
                        SketchwareUtil.showAnErrorOccurredDialog(getActivity(),
                                Helper.getResString(R.string.library_downloader_dexing_dependency_failed, dependency, Log.getStackTraceString(e)));
                    });
                }

                @Override
                public void onWarnings(@NonNull List<String> warnings) {
                    handler.post(() -> {
                        resolutionWarnings.clear();
                        resolutionWarnings.addAll(warnings);
                    });
                }

                @Override
                public void onTaskCompleted(@NonNull List<String> dependencies) {
                    handler.post(() -> {
                        SketchwareUtil.toast(Helper.getResString(R.string.library_downloader_library_downloaded));
                        if (!notAssociatedWithProject) {
                            var fileContent = FileUtil.readFile(localLibFile);
                            ArrayList<HashMap<String, Object>> enabledLibs = gson.fromJson(fileContent, Helper.TYPE_MAP_LIST);
                            if (enabledLibs == null) {
                                enabledLibs = new ArrayList<>();
                            }
                            Set<String> existingNames = new HashSet<>();
                            for (HashMap<String, Object> lib : enabledLibs) {
                                Object name = lib.get("name");
                                if (name != null) {
                                    existingNames.add(name.toString());
                                }
                            }
                            for (String name : dependencies) {
                                if (existingNames.add(name)) {
                                    enabledLibs.add(createLibraryMap(name, dependencyName));
                                }
                            }
                            FileUtil.writeFile(localLibFile, gson.toJson(enabledLibs));
                        }
                        if (!isAdded() || getActivity() == null) return;
                        if (!resolutionWarnings.isEmpty()) {
                            StringBuilder sb = new StringBuilder();
                            for (String warning : resolutionWarnings) {
                                if (sb.length() > 0) sb.append("\n\n");
                                sb.append("• ").append(warning);
                            }
                            new MaterialAlertDialogBuilder(requireContext())
                                    .setTitle(R.string.local_library_manager_warnings_title)
                                    .setMessage(sb.toString())
                                    .setPositiveButton(android.R.string.ok, (d, w) -> finishDownload())
                                    .setOnDismissListener(d -> finishDownload())
                                    .show();
                        } else {
                            finishDownload();
                        }
                    });
                }
            });
        });
    }

    private DependencyDownloadItem findOrCreateDependencyItem(Coordinate artifact) {
        for (DependencyDownloadItem item : downloadItems) {
            if (item.getArtifact().equals(artifact)) {
                return item;
            }
        }
        DependencyDownloadItem newItem = new DependencyDownloadItem(artifact);
        downloadItems.add(newItem);
        dependencyAdapter.addDependency(newItem);
        return newItem;
    }

    private void updateDependencyState(Coordinate artifact, DependencyDownloadItem.DownloadState state) {
        for (DependencyDownloadItem item : downloadItems) {
            if (item.getArtifact().equals(artifact)) {
                item.setState(state);
                dependencyAdapter.updateDependency(item);
                break;
            }
        }
    }

    private void updateOverallProgress() {
        int completed = 0;
        for (DependencyDownloadItem item : downloadItems) {
            if (item.isCompleted()) completed++;
        }

        if (!downloadItems.isEmpty()) {
            binding.overallProgress.setIndeterminate(false);
            binding.overallProgress.setProgress((completed * 100) / downloadItems.size());
        }
    }

    private void setDownloadState(boolean downloading) {
        if (downloading) {
            binding.btnDownload.setVisibility(View.GONE);
        } else {
            binding.btnDownload.setVisibility(View.VISIBLE);
            binding.btnDownload.setEnabled(true);
        }

        binding.dependencyInput.setEnabled(!downloading);
        binding.cbSkipSubdependencies.setEnabled(!downloading);
        binding.btnClearCache.setEnabled(!downloading);
        setCancelable(!downloading);

        if (!downloading) {
            binding.dependencyInfo.setVisibility(View.VISIBLE);
            binding.overallProgress.setVisibility(View.GONE);
            binding.dependenciesRecyclerView.setVisibility(View.GONE);
            binding.dependencyInfo.setText(R.string.local_library_manager_dependency_info);

            downloadItems.clear();
            dependencyAdapter.setDependencies(new ArrayList<>());
            refreshCacheSize();
        }
    }

    private boolean finishedDownload = false;

    private void finishDownload() {
        if (finishedDownload || !isAdded() || getActivity() == null) return;
        finishedDownload = true;
        dismiss();
        if (onLibraryDownloadedTask != null) onLibraryDownloadedTask.invoke();
    }

    private void refreshCacheSize() {
        Handler handler = new Handler(Looper.getMainLooper());
        downloadExecutor.execute(() -> {
            long bytes = DependencyResolver.getCacheSizeBytes();
            handler.post(() -> {
                if (!isAdded() || binding == null) return;
                String formatted = Formatter.formatShortFileSize(requireContext(), bytes);
                binding.tvMavenCacheSize.setText(Helper.getResString(R.string.local_library_manager_maven_cache_size, formatted));
                binding.btnClearCache.setEnabled(bytes > 0);
            });
        });
    }

    private void clearMavenCache() {
        binding.btnClearCache.setEnabled(false);
        Handler handler = new Handler(Looper.getMainLooper());
        downloadExecutor.execute(() -> {
            DependencyResolver.clearCache();
            handler.post(() -> {
                if (!isAdded() || binding == null) return;
                SketchwareUtil.toast(Helper.getResString(R.string.local_library_manager_cache_cleared));
                refreshCacheSize();
            });
        });
    }

    private boolean isNetworkAvailable() {
        NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(connectivityManager.getActiveNetwork());
        return capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    public interface OnLibraryDownloadedTask {
        void invoke();
    }
}
