package pro.sketchware.core.ai;

public class AiChatMessage {
    public enum Role {
        USER,
        ASSISTANT,
        TERMINAL,
        SYSTEM
    }

    public Role role;
    public String content;
    public long timestamp;
    public String providerLabel;
    public String command;
    public int exitCode = -1;

    public AiChatMessage() {
    }

    public AiChatMessage(Role role, String content, String providerLabel) {
        this.role = role;
        this.content = content;
        this.providerLabel = providerLabel;
        this.timestamp = System.currentTimeMillis();
    }

    public static AiChatMessage terminal(String command, String output, int exitCode) {
        AiChatMessage msg = new AiChatMessage(Role.TERMINAL, output, "Terminal");
        msg.command = command;
        msg.exitCode = exitCode;
        return msg;
    }
}
