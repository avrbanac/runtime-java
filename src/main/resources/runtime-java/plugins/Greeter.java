import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import hr.avrbanac.runtimejava.RuntimePlugin;

@Component
public class Greeter implements RuntimePlugin {
    private final MessageProvider messages;
    @Autowired
    public Greeter(MessageProvider messages) {
        this.messages = messages;
    }
    public String execute(String input) {
        return messages.prefix() + input + " [greeter sees mp=" + System.identityHashCode(messages) + "]";
    }
}
