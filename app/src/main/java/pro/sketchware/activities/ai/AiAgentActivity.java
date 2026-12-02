package pro.sketchware.activities.ai;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.besome.sketch.lib.base.BaseAppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import a.a.a.lC;
import a.a.a.yB;
import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.core.ai.AiAgentSettings;
import pro.sketchware.core.ai.AiChatMessage;
import pro.sketchware.core.ai.AiChatProvider;
import pro.sketchware.core.ai.AiChatRepository;
import pro.sketchware.core.ai.AiProviderRegistry;
import pro.sketchware.core.ai.OpenCodePairProvider;
import pro.sketchware.core.ai.ProjectContextBuilder;
import pro.sketchware.core.ai.TerminalBridge;
import pro.sketchware.databinding.ActivityAiAgentBinding;
import pro.sketchware.utility.SketchwareUtil;
import pro.sketchware.utility.UI;

public class AiAgentActivity extends BaseAppCompatActivity {
    private static final int MENU_SETTINGS = 1;
    private static final int MENU_CLEAR_CHAT = 2;

    private ActivityAiAgentBinding binding;
    private AiAgentSettings settings;
    private AiChatRepository repository;
    private AiChatAdapter adapter;
    private final List<AiChatMessage> messages = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private String scId;
    private String projectName = "";
    private String lastTerminalOutput = "";
    private boolean isSending = false;

    private final ActivityResultLauncher<Intent> settingsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                refreshStatusBar();
                if (result.getResultCode() == RESULT_OK && result.getData() != null
                        && result.getData().getBooleanExtra(AiAgentSettingsActivity.EXTRA_NEW_SESSION_STARTED, false)) {
                    String sessionId = result.getData().getStringExtra(AiAgentSettingsActivity.EXTRA_SESSION_ID);
                    startFreshUiSession("Connected to OpenCode! Fresh session ready"
                            + (sessionId != null && !sessionId.isEmpty() ? ": `" + sessionId + "`" : "."));
                }
            }
    );

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);
        binding = ActivityAiAgentBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        scId = savedInstanceState != null
                ? savedInstanceState.getString("sc_id")
                : getIntent().getStringExtra("sc_id");
        if (scId == null || scId.isEmpty()) {
            finish();
            return;
        }

        settings = new AiAgentSettings(this);
        repository = new AiChatRepository(this);

        HashMap<String, Object> metadata = lC.b(scId);
        if (metadata != null) {
            projectName = yB.c(metadata, "my_ws_name");
        }
        if (projectName.isEmpty()) {
            projectName = "Project " + scId;
        }

        UI.addSystemWindowInsetToPadding(binding.appbar, true, true, true, false);
        UI.addSystemWindowInsetToPadding(binding.inputBar, true, false, true, true, true);

        setupToolbar();
        setupHeaderControls();
        setupTerminalPanel();
        setupRecycler();
        setupInput();

        loadConversation();
        refreshStatusBar();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString("sc_id", scId);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshStatusBar();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void setupToolbar() {
        binding.toolbar.setNavigationOnClickListener(Helper.getBackPressedClickListener(this));
        binding.toolbar.setSubtitle(projectName + " (" + scId + ")");

        Menu menu = binding.toolbar.getMenu();
        menu.add(Menu.NONE, MENU_SETTINGS, Menu.NONE, R.string.ai_agent_settings)
                .setIcon(R.drawable.ic_mtrl_settings)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        menu.add(Menu.NONE, MENU_CLEAR_CHAT, Menu.NONE, R.string.ai_agent_clear_chat)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);

        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_SETTINGS) {
                openSettings();
                return true;
            } else if (item.getItemId() == MENU_CLEAR_CHAT) {
                clearConversation();
                return true;
            }
            return false;
        });
    }

    private void setupHeaderControls() {
        binding.btnSettings.setOnClickListener(v -> openSettings());
        binding.btnProviderPill.setOnClickListener(v -> showQuickProviderPicker());
        binding.btnTerminalToggle.setOnClickListener(v -> {
            boolean show = binding.terminalPanel.getVisibility() != View.VISIBLE;
            binding.terminalPanel.setVisibility(show ? View.VISIBLE : View.GONE);
        });
    }

    private void setupTerminalPanel() {
        binding.btnTerminalRun.setOnClickListener(v -> {
            String cmd = Helper.getText(binding.etTerminalCmd).trim();
            if (cmd.isEmpty()) return;
            binding.etTerminalCmd.setText("");
            runTerminalCommand(cmd, true);
        });

        binding.etTerminalCmd.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                binding.btnTerminalRun.performClick();
                return true;
            }
            return false;
        });

        binding.btnSendOutputToAi.setOnClickListener(v -> {
            if (lastTerminalOutput.isEmpty()) {
                SketchwareUtil.toast("Run a terminal command first.");
                return;
            }
            String existing = Helper.getText(binding.etMessage).trim();
            String payload = (existing.isEmpty() ? "Here is the terminal output:\n" : existing + "\n\nTerminal output:\n")
                    + "```\n" + lastTerminalOutput + "\n```";
            binding.etMessage.setText(payload);
            binding.etMessage.setSelection(payload.length());
        });
    }

    private void setupRecycler() {
        adapter = new AiChatAdapter(this, new AiChatAdapter.OnMessageActionListener() {
            @Override
            public void onRunCommand(String command) {
                runTerminalCommand(command, true);
            }

            @Override
            public void onApplyFileEdit(TerminalBridge.FileEditPatch patch) {
                applyFilePatch(patch);
            }
        });
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        binding.recyclerChat.setLayoutManager(lm);
        binding.recyclerChat.setAdapter(adapter);
    }

    private void setupInput() {
        binding.btnSend.setOnClickListener(v -> sendCurrentMessage());
    }

    private void loadConversation() {
        messages.clear();
        messages.addAll(repository.loadMessages(scId));
        if (messages.isEmpty()) {
            messages.add(new AiChatMessage(
                    AiChatMessage.Role.SYSTEM,
                    getString(R.string.ai_agent_welcome_message, projectName, scId),
                    "Ai Agent"
            ));
        }
        adapter.setMessages(messages);
        scrollToBottom();
    }

    private void clearConversation() {
        repository.clearMessages(scId);
        settings.setOpenCodeSessionId(scId, "");
        loadConversation();
    }

    private void openSettings() {
        Intent intent = new Intent(getApplicationContext(), AiAgentSettingsActivity.class);
        intent.putExtra("sc_id", scId);
        settingsLauncher.launch(intent);
    }

    private void showQuickProviderPicker() {
        List<AiChatProvider> providers = AiProviderRegistry.getInstance().getProviders();
        String[] labels = new String[providers.size()];
        int checked = 0;
        String currentId = settings.getProviderId();
        for (int i = 0; i < providers.size(); i++) {
            labels[i] = providers.get(i).getDisplayName(this);
            if (providers.get(i).getId().equals(currentId)) {
                checked = i;
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ai_agent_chat_method)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    settings.setProviderId(providers.get(which).getId());
                    refreshStatusBar();
                    dialog.dismiss();
                })
                .setNeutralButton(R.string.ai_agent_settings, (d, w) -> openSettings())
                .setNegativeButton(R.string.common_word_cancel, null)
                .show();
    }

    private void refreshStatusBar() {
        AiChatProvider active = AiProviderRegistry.getInstance().getProvider(settings.getProviderId());
        binding.btnProviderPill.setText(active.getDisplayName(this));

        boolean termReady = settings.isTerminalReady();
        binding.btnTerminalToggle.setText(getString(termReady
                ? R.string.ai_agent_terminal_ready
                : R.string.ai_agent_terminal_not_ready));

        File workingDir = settings.resolveProjectDir(scId);
        binding.tvTerminalCwd.setText("cwd: " + workingDir.getAbsolutePath());
    }

    private void startFreshUiSession(String systemBanner) {
        repository.clearMessages(scId);
        messages.clear();
        messages.add(new AiChatMessage(
                AiChatMessage.Role.SYSTEM,
                systemBanner + "\n\n" + getString(R.string.ai_agent_welcome_message, projectName, scId),
                "Ai Agent"
        ));
        adapter.setMessages(messages);
        repository.saveMessages(scId, messages);
        scrollToBottom();
    }

    private void sendCurrentMessage() {
        if (isSending) return;
        String text = Helper.getText(binding.etMessage).trim();
        if (text.isEmpty()) return;

        // If user pastes an OpenCode /auth/connect/<code > URL directly in chat, connect & start a new session immediately
        if ((text.startsWith("http://") || text.startsWith("https://")) && text.contains("/auth/connect/") && !text.contains("\n") && !text.contains(" ")) {
            binding.etMessage.setText("");
            settings.setProviderId(AiAgentSettings.PROVIDER_OPENCODE_PAIR);
            refreshStatusBar();
            setSendingState(true);
            OpenCodePairProvider oc = (OpenCodePairProvider) AiProviderRegistry.getInstance()
                    .getProvider(AiAgentSettings.PROVIDER_OPENCODE_PAIR);
            oc.connectAndStartFreshSession(this, scId, settings, text, new OpenCodePairProvider.ConnectCallback() {
                @Override
                public void onConnected(String sessionId, String statusMessage) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        setSendingState(false);
                        refreshStatusBar();
                        startFreshUiSession(statusMessage);
                    });
                }

                @Override
                public void onError(String errorMessage) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;
                        setSendingState(false);
                        appendMessage(new AiChatMessage(AiChatMessage.Role.SYSTEM, errorMessage, "OpenCode Link"));
                    });
                }
            });
            return;
        }

        AiChatProvider provider = AiProviderRegistry.getInstance().getProvider(settings.getProviderId());
        if (!provider.isConfigured(settings)) {
            SketchwareUtil.toastError(getString(R.string.ai_agent_not_configured_banner));
            openSettings();
            return;
        }

        binding.etMessage.setText("");
        AiChatMessage userMsg = new AiChatMessage(AiChatMessage.Role.USER, text, "You");
        appendMessage(userMsg);

        setSendingState(true);
        String projectContext = ProjectContextBuilder.buildContextSummary(scId, settings);
        List<AiChatMessage> historySnapshot = new ArrayList<>(messages);

        provider.sendMessage(this, scId, settings, historySnapshot, text, projectContext, new AiChatProvider.ChatCallback() {
            @Override
            public void onSuccess(String replyMarkdown) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setSendingState(false);
                    AiChatMessage assistantMsg = new AiChatMessage(
                            AiChatMessage.Role.ASSISTANT,
                            replyMarkdown,
                            provider.getDisplayName(AiAgentActivity.this)
                    );
                    appendMessage(assistantMsg);

                    if (settings.isAutoExecuteTerminal() && settings.isTerminalReady()) {
                        for (TerminalBridge.FileEditPatch patch : TerminalBridge.extractFileEdits(replyMarkdown)) {
                            applyFilePatch(patch);
                        }
                        for (String cmd : TerminalBridge.extractShellCommands(replyMarkdown)) {
                            runTerminalCommand(cmd, true);
                        }
                    }
                });
            }

            @Override
            public void onError(String errorMessage) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setSendingState(false);
                    AiChatMessage errMsg = new AiChatMessage(
                            AiChatMessage.Role.SYSTEM,
                            errorMessage,
                            provider.getDisplayName(AiAgentActivity.this)
                    );
                    appendMessage(errMsg);
                });
            }
        });
    }

    private void runTerminalCommand(String command, boolean appendToChat) {
        if (!settings.isTerminalReady()) {
            SketchwareUtil.toastError(getString(R.string.ai_agent_terminal_not_ready));
            openSettings();
            return;
        }
        binding.tvTerminalOutput.append("\n$ " + command + "\nRunning…");
        executor.execute(() -> {
            TerminalBridge.TerminalResult result = TerminalBridge.execute(this, scId, settings, command);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                lastTerminalOutput = result.output;
                binding.tvTerminalOutput.setText("$ " + command + "\n" + result.output);
                binding.scrollTerminalOutput.post(() ->
                        binding.scrollTerminalOutput.fullScroll(View.FOCUS_DOWN));

                if (appendToChat) {
                    appendMessage(AiChatMessage.terminal(command, result.output, result.exitCode));
                }
            });
        });
    }

    private void applyFilePatch(TerminalBridge.FileEditPatch patch) {
        executor.execute(() -> {
            TerminalBridge.TerminalResult result = TerminalBridge.applyFileEdit(
                    this,
                    scId,
                    settings,
                    patch.relativePath,
                    patch.content
            );
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (result.isSuccess()) {
                    SketchwareUtil.toast(result.output);
                } else {
                    SketchwareUtil.toastError(result.output);
                }
                appendMessage(AiChatMessage.terminal("apply edit -> " + patch.relativePath, result.output, result.exitCode));
            });
        });
    }

    private void appendMessage(AiChatMessage msg) {
        messages.add(msg);
        adapter.addMessage(msg);
        repository.saveMessages(scId, messages);
        scrollToBottom();
    }

    private void scrollToBottom() {
        if (!messages.isEmpty()) {
            binding.recyclerChat.post(() -> binding.recyclerChat.scrollToPosition(messages.size() - 1));
        }
    }

    private void setSendingState(boolean sending) {
        isSending = sending;
        binding.progressThinking.setVisibility(sending ? View.VISIBLE : View.GONE);
        binding.btnSend.setEnabled(!sending);
    }
}
