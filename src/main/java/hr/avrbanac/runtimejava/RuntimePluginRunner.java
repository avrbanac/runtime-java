package hr.avrbanac.runtimejava;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Demonstrates that the classes loaded from Consul became real Spring beans: it autowires every
 * {@link RuntimePlugin} in the context - whether contributed via {@code @Component} or a
 * {@code @Bean} method on a dynamically-loaded {@code @Configuration} - and executes each one.
 */
@Slf4j
@Component
public class RuntimePluginRunner implements ApplicationRunner {

    private final ObjectProvider<RuntimePlugin> plugins;

    public RuntimePluginRunner(ObjectProvider<RuntimePlugin> plugins) {
        this.plugins = plugins;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<RuntimePlugin> all = plugins.stream().toList();
        if (all.isEmpty()) {
            log.warn("No RuntimePlugin beans in the context (nothing loaded from Consul).");
            return;
        }
        log.info("Found {} RuntimePlugin bean(s) loaded from Consul:", all.size());
        all.forEach(plugin -> log.info("  {} -> {}", plugin.getClass().getName(), plugin.execute("runtime-java")));
    }
}
