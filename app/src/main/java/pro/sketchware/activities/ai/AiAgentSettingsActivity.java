package pro.sketchware.activities.ai;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.radiobutton.MaterialRadioButton;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.core.ai.AiAgentSettings;
import pro.sketchware.core.ai.AiChatProvider;
import pro.sketchware.core.ai.AiProviderRegistry;
import pro.sketchware.core.ai.TerminalBridge;
import pro.sketchware.databinding.ActivityAiAgentSettingsBinding;
import pro.sketchware.utility.SketchwareUtil;
import pro.sketchware.utility.UI;

public class AiAgentSettingsActivity extends BaseAppCompatActivity {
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

    private void loadSettingsIntoViews() {
        binding.etOpencodeUrl.setText(settings.getOpenCodeUrl());
        binding.etOpencodePairCode.setText(settings.getOpenCodePairCode());
        binding.etOpencodeModel.setText(settings.getOpenCodeModel());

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

        binding.etCustomApiUrl.setText(settings.getCustomApiUrl());
        binding.etCustomApiKey.setText(settings.getCustomApiKey());
        binding.etCustomApiModel.setText(settings.getCustomApiModel());
    }

    private void saveViewsToSettings() {
        int checkedProviderViewId = binding.rgProviders.getCheckedRadioButtonId();
        if (checkedProviderViewId != View.NO_ID) {
            View checkedView = binding.rgProviders.findViewById(checkedProviderViewId);
            if (checkedView != null && checkedView.getTag() instanceof String) {
                settings.setProviderId((String) checkedView.getTag());
            }
        }

        settings.setOpenCodeUrl(Helper.getText(binding.etOpencodeUrl));
        settings.setOpenCodePairCode(Helper.getText(binding.etOpencodePairCode));
        settings.setOpenCodeModel(Helper.getText(binding.etOpencodeModel));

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

        settings.setCustomApiUrl(Helper.getText(binding.etCustomApiUrl));
        settings.setCustomApiKey(Helper.getText(binding.etCustomApiKey));
        settings.setCustomApiModel(Helper.getText(binding.etCustomApiModel));
    }

    private void wireActions() {
        binding.btnTestOpencode.setOnClickListener(v -> {
            saveViewsToSettings();
            showTestOutput("Testing OpenCode Pair connection…");
            AiChatProvider openCode = AiProviderRegistry.getInstance()
                    .getProvider(AiAgentSettings.PROVIDER_OPENCODE_PAIR);
            openCode.testConnection(this, scId, settings, (success, statusMessage) ->
                    runOnUiThread(() -> showTestOutput((success ? "[OK] " : "[ERROR] ") + statusMessage)));
        });

        binding.btnStartOpencodeTermux.setOnClickListener(v -> {
            saveViewsToSettings();
            File workingDir = settings.resolveProjectDir(scId);
            int port = extractPort(settings.getOpenCodeUrl());
            executor.execute(() -> {
                TerminalBridge.TerminalResult result = TerminalBridge.launchOpenCodePairInTermux(
                        this,
                        workingDir,
                        port
                );
                runOnUiThread(() -> showTestOutput(result.output));
            });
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

        binding.btnTestCustomApi.setOnClickListener(v -> {
            saveViewsToSettings();
            showTestOutput("Testing OpenAI-compatible endpoint…");
            AiChatProvider custom = AiProviderRegistry.getInstance()
                    .getProvider(AiAgentSettings.PROVIDER_OPENAI_COMPATIBLE);
            custom.testConnection(this, scId, settings, (success, statusMessage) ->
                    runOnUiThread(() -> showTestOutput((success ? "[OK] " : "[ERROR] ") + statusMessage)));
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

    private int extractPort(String url) {
        try {
            int p = Uri.parse(url).getPort();
            return p > 0 ? p : 4096;
        } catch (Exception ignored) {
            return 4096;
        }
    }
}
