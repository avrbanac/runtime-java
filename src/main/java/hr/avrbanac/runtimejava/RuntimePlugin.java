package hr.avrbanac.runtimejava;

/**
 * Contract implemented by Java code that is authored in Consul and compiled/loaded at runtime.
 * The application holds only this interface; concrete implementations arrive as source from Consul.
 */
public interface RuntimePlugin {

    /**
     * @param input arbitrary input passed by the host application
     * @return the plugin's result
     */
    String execute(String input);
}
