package pro.sketchware.core.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry of chat providers/methods for the AI Agent.
 * New chat backends can be added by implementing {@link AiChatProvider}
 * and calling {@link #registerProvider(AiChatProvider)}.
 */
public final class AiProviderRegistry {
    private static final AiProviderRegistry INSTANCE = new AiProviderRegistry();

    private final Map<String, AiChatProvider> providers = new LinkedHashMap<>();

    private AiProviderRegistry() {
        registerProvider(new OpenCodePairProvider());
        registerProvider(new TerminalCliProvider());
        registerProvider(new OpenAiCompatibleProvider());
    }

    public static AiProviderRegistry getInstance() {
        return INSTANCE;
    }

    public synchronized void registerProvider(AiChatProvider provider) {
        if (provider != null && provider.getId() != null) {
            providers.put(provider.getId(), provider);
        }
    }

    public synchronized List<AiChatProvider> getProviders() {
        return Collections.unmodifiableList(new ArrayList<>(providers.values()));
    }

    public synchronized AiChatProvider getProvider(String providerId) {
        AiChatProvider provider = providers.get(providerId);
        if (provider != null) {
            return provider;
        }
        return providers.values().iterator().next();
    }
}
