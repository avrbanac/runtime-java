package hr.avrbanac.runtimejava;

import com.ecwid.consul.v1.ConsulClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.AnnotatedGenericBeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionRegistry;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.AnnotationBeanNameGenerator;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Loads Java classes authored in Consul and turns them into first-class Spring beans.
 *
 * <p>Runs before context refresh: it reads every source under the configured Consul KV "folder",
 * compiles them together, points the bean factory at the resulting class loader, and registers the
 * stereotype-annotated classes as bean definitions. Because this happens before
 * {@code ConfigurationClassPostProcessor} runs, Spring then processes those classes exactly like
 * component-scanned ones - honouring {@code @Component}/{@code @Service}, {@code @Configuration} +
 * {@code @Bean}, {@code @Autowired}, etc.</p>
 */
public class RuntimePluginInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger log = LoggerFactory.getLogger(RuntimePluginInitializer.class);
    private static final AnnotationBeanNameGenerator NAMING = AnnotationBeanNameGenerator.INSTANCE;

    static final String PLUGIN_PATH_PROPERTY = "hr.avrbanac.runtime.java.plugin-path";

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        Environment env = context.getEnvironment();

        String path = env.getProperty(PLUGIN_PATH_PROPERTY);
        if (path == null || path.isBlank()) {
            log.warn("No plugin path configured ({}); no runtime classes loaded.", PLUGIN_PATH_PROPERTY);
            return;
        }

        String host = env.getProperty("spring.cloud.consul.host", "localhost");
        int port = env.getProperty("spring.cloud.consul.port", Integer.class, 8500);

        ConsulSource source = new ConsulSource(new ConsulClient(host, port));
        Map<String, String> sources = source.readFolder(path);
        if (sources.isEmpty()) {
            log.warn("No plugin sources found under Consul path '{}'.", path);
            return;
        }
        log.info("Compiling {} runtime class(es) from Consul path '{}': {}", sources.size(), path, sources.keySet());

        RuntimeCompiler.CompiledUnit unit = new RuntimeCompiler().compileAll(sources.values());

        // Make the freshly compiled classes visible to the bean factory (CGLIB, name-based resolution, etc.).
        context.getBeanFactory().setBeanClassLoader(unit.getClassLoader());

        BeanDefinitionRegistry registry = (BeanDefinitionRegistry) context;
        int registered = 0;
        for (Class<?> clazz : unit.getClasses()) {
            // Match Spring's component-scan rule: only register classes that are (meta-)annotated @Component
            // (covers @Service/@Repository/@Controller/@Configuration). Plain helper classes are produced via @Bean.
            if (!AnnotatedElementUtils.hasAnnotation(clazz, Component.class)) {
                continue;
            }
            AnnotatedGenericBeanDefinition definition = new AnnotatedGenericBeanDefinition(clazz);
            String name = NAMING.generateBeanName(definition, registry);
            registry.registerBeanDefinition(name, definition);
            registered++;
            log.info("Registered runtime bean '{}' -> {}", name, clazz.getName());
        }
        log.info("Registered {} runtime bean definition(s) from Consul; Spring annotation processing takes it from here.",
                registered);
    }
}
