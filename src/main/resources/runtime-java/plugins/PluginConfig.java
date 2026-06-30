import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import hr.avrbanac.runtimejava.RuntimePlugin;

@Configuration
public class PluginConfig {
    @Bean
    public MessageProvider messageProvider() {
        return new MessageProvider("Hello, ");
    }
    @Bean
    public RuntimePlugin farewell() {
        // Inter-bean call: with full @Configuration this is intercepted by CGLIB and returns the
        // singleton, so this identity hash MUST match the one Greeter sees.
        return input -> "Goodbye, " + input + " (from @Bean farewell)";
    }
}