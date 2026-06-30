public class MessageProvider {
    private final String prefix;
    public MessageProvider(String prefix) {
        this.prefix = prefix;
    }
    public String prefix() {
        return prefix;
    }
}
