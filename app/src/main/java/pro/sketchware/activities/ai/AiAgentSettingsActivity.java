package pro.sketchware.activities.ai;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.radiobutton.MaterialRadioButton;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.core.ai.AiAgentSettings;
import pro.sketchware.core.ai.AiChatProvider;
import pro.sketchware.core.ai.AiProviderRegistry;
import pro.sketchware.core.ai.OpenCodePairProvider;
import pro.sketchware.core.ai.TerminalBridge;
import pro.sketchware.databinding.ActivityAiAgentSettingsBinding;
import pro.sketchware.utility.SketchwareUtil;
import pro.sketchware.utility.UI;

public class AiAgentSettingsActivity extends BaseAppCompatActivity {
    public static final String EXTRA_NEW_SESSION_STARTED = "new_session_started";
    public static final String EXTRA_SESSION_ID = "session_id";

    private ActivityAiAgentSettingsBinding binding;
    private AiAgentSettings settings;
    private String scId;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        binding = ActivityAiAgentSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        scId = getIntent().getStringExtra("sc_id");
        if (scId == null) {
            scId = "";
        }
        settings = new AiAgentSettings(this);

        UI.addSystemWindowInsetToPadding(binding.appbar, true, true, true, false);
        UI.addSystemWindowInsetToPadding(binding.scrollSettings, true, false, true, true, true);

        binding.toolbar.setNavigationOnClickListener(Helper.getBackPressedClickListener(this));

        populateProviders();
        loadSettingsIntoViews();
        wireActions();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void populateProviders() {
        List<AiChatProvider> providers = AiProviderRegistry.getInstance().getProviders();
        String selectedId = settings.getProviderId();

        binding.rgProviders.removeAllViews();
        for (AiChatProvider provider : providers) {
            MaterialRadioButton rb = new MaterialRadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(provider.getDisplayName(this));
            rb.setTag(provider.getId());
            rb.setLayoutParams(new RadioGroup.LayoutParams(
                    RadioGroup.LayoutParams.MATCH_PARENT,
                    RadioGroup.LayoutParams.WRAP_CONTENT
            ));
            binding.rgProviders.addView(rb);
            if (provider.getId().equals(selectedId)) {
                binding.rgProviders.check(rb.getId());
            }
        }
    }

    private void selectProviderRadio(String providerId) {
        for (int i = 0; i < binding.rgProviders.getChildCount(); i++) {
            View child = binding.rgProviders.getChildAt(i);
            if (providerId.equals(child.getTag())) {
                binding.rgProviders.check(child.getId());
                break;
            }
        }
    }

    private void loadSettingsIntoViews() {
        String existingLink = !settings.getOpenCodeConnectUrl().isEmpty()
                ? settings.getOpenCodeConnectUrl()
                : settings.getOpenCodeBaseUrl();
        binding.etOpencodeLink.setText(existingLink);

        binding.etArenaApiKey.setText(settings.getArenaApiKey());
        binding.etArenaModel.setText(settings.getArenaModel());

        binding.switchTerminalEnabled.setChecked(settings.isTerminalEnabled());
        String termMode = settings.getTerminalMode();
        if (AiAgentSettings.TERMINAL_MODE_TERMUX.equals(termMode)) {
            binding.rgTerminalMode.check(R.id.rb_terminal_termux);
        } else if (AiAgentSettings.TERMINAL_MODE_OPENCODE_SHELL.equals(termMode)) {
            binding.rgTerminalMode.check(R.id.rb_terminal_opencode);
        } else {
            binding.rgTerminalMode.check(R.id.rb_terminal_local);
        }
        binding.etShellPath.setText(settings.getShellPath());

        if (AiAgentSettings.WORKSPACE_SKETCHWARE.equals(settings.getWorkspaceMode())) {
            binding.rgWorkspaceMode.check(R.id.rb_workspace_sketchware);
        } else {
            binding.rgWorkspaceMode.check(R.id.rb_workspace_gradle);
        }
        binding.switchAutoExecute.setChecked(settings.isAutoExecuteTerminal());
    }

    private void saveViewsToSettings() {
        int checkedProviderViewId = binding.rgProviders.getCheckedRadioButtonId();
        if (checkedProviderViewId != View.NO_ID) {
            View checkedView = binding.rgProviders.findViewById(checkedProviderViewId);
            if (checkedView != null && checkedView.getTag() instanceof String) {
                settings.setProviderId((String) checkedView.getTag());
            }
        }

        String rawLink = Helper.getText(binding.etOpencodeLink).trim();
        if (!rawLink.isEmpty()) {
            String normalized = AiAgentSettings.normalizeBaseUrl(rawLink);
            settings.setOpenCodeConnectUrl(normalized);
            settings.setOpenCodeBaseUrl(AiAgentSettings.extractOrigin(normalized));
        }

        settings.setArenaApiKey(Helper.getText(binding.etArenaApiKey));
        settings.setArenaModel(Helper.getText(binding.etArenaModel));

        settings.setTerminalEnabled(binding.switchTerminalEnabled.isChecked());
        int termModeId = binding.rgTerminalMode.getCheckedRadioButtonId();
        if (termModeId == R.id.rb_terminal_termux) {
            settings.setTerminalMode(AiAgentSettings.TERMINAL_MODE_TERMUX);
        } else if (termModeId == R.id.rb_terminal_opencode) {
            settings.setTerminalMode(AiAgentSettings.TERMINAL_MODE_OPENCODE_SHELL);
        } else {
            settings.setTerminalMode(AiAgentSettings.TERMINAL_MODE_LOCAL_SHELL);
        }
        settings.setShellPath(Helper.getText(binding.etShellPath));

        int wsId = binding.rgWorkspaceMode.getCheckedRadioButtonId();
        settings.setWorkspaceMode(wsId == R.id.rb_workspace_sketchware
                ? AiAgentSettings.WORKSPACE_SKETCHWARE
                : AiAgentSettings.WORKSPACE_GRADLE);
        settings.setAutoExecuteTerminal(binding.switchAutoExecute.isChecked());
    }

    private void wireActions() {
        binding.btnConnectOpencode.setOnClickListener(v -> {
            selectProviderRadio(AiAgentSettings.PROVIDER_OPENCODE_PAIR);
            saveViewsToSettings();

            String link = Helper.getText(binding.etOpencodeLink).trim();
            if (link.isEmpty()) {
                SketchwareUtil.toastError("Please paste the OpenCode link first.");
                return;
            }

            binding.btnConnectOpencode.setEnabled(false);
            showTestOutput(getString(R.string.ai_agent_opencode_connecting));

            OpenCodePairProvider provider = (OpenCodePairProvider) AiProviderRegistry.getInstance()
                    .getProvider(AiAgentSettings.PROVIDER_OPENCODE_PAIR);
            provider.connectAndStartFreshSession(this, scId, settings, link, new OpenCodePairProvider.ConnectCallback() {
                @Override
                public void onConnected(String sessionId, String statusMessage) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        binding.btnConnectOpencode.setEnabled(true);
                        showTestOutput("[OK] " + statusMessage);
                        SketchwareUtil.toast("Connected! Starting new session…");

                        Intent data = new Intent();
                        data.putExtra(EXTRA_NEW_SESSION_STARTED, true);
                        data.putExtra(EXTRA_SESSION_ID, sessionId);
                        setResult(RESULT_OK, data);
                        finish();
                    });
                }

                @Override
                public void onError(String errorMessage) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        binding.btnConnectOpencode.setEnabled(true);
                        showTestOutput("[ERROR] " + errorMessage);
                    });
                }
            });
        });

        binding.btnTestArena.setOnClickListener(v -> {
            selectProviderRadio(AiAgentSettings.PROVIDER_ARENA_API);
            saveViewsToSettings();
            showTestOutput("Testing Arena API (https://api.arena.ai/v1)…");
            AiChatProvider arena = AiProviderRegistry.getInstance()
                    .getProvider(AiAgentSettings.PROVIDER_ARENA_API);
            arena.testConnection(this, scId, settings, (success, statusMessage) ->
                    runOnUiThread(() -> showTestOutput((success ? "[OK] " : "[ERROR] ") + statusMessage)));
        });

        binding.btnTestTerminal.setOnClickListener(v -> {
            saveViewsToSettings();
            showTestOutput("Testing Terminal in project folder…");
            executor.execute(() -> {
                TerminalBridge.TerminalResult result = TerminalBridge.execute(
                        this,
                        scId,
                        settings,
                        "pwd && ls -la | head -n 10"
                );
                runOnUiThread(() -> showTestOutput(
                        (result.isSuccess() ? "[OK] " : "[ERROR exit " + result.exitCode + "] ")
                                + result.output));
            });
        });

        binding.btnSaveSettings.setOnClickListener(v -> {
            saveViewsToSettings();
            SketchwareUtil.toast(getString(R.string.common_word_saved));
            setResult(RESULT_OK);
            finish();
        });
    }

    private void showTestOutput(String text) {
        if (isFinishing() || isDestroyed()) return;
        binding.tvTestResult.setVisibility(View.VISIBLE);
        binding.tvTestResult.setText(text);
    }
}
