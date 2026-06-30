package hr.avrbanac.runtimejava;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties("hr.avrbanac.runtime.java")
public class RuntimeJavaProperties {
    private String foo;
    private String bar;

    /** Consul KV "folder" prefix under which runtime plugin sources live (see {@link RuntimePluginInitializer}). */
    private String pluginPath;
}
