package hr.avrbanac.runtimejava;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@EnableConfigurationProperties(RuntimeJavaProperties.class)
public class RuntimeJavaConfiguration {

    private final RuntimeJavaProperties runtimeJavaProperties;

    public RuntimeJavaConfiguration(RuntimeJavaProperties runtimeJavaProperties) {
        this.runtimeJavaProperties = runtimeJavaProperties;
    }

    @PostConstruct
    public void init() {
        log.info("Runtime Java properties: {}", runtimeJavaProperties);
    }
}
