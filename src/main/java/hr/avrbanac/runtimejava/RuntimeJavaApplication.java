package hr.avrbanac.runtimejava;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RuntimeJavaApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(RuntimeJavaApplication.class);
        app.addInitializers(new RuntimePluginInitializer());
        app.run(args);
    }

}
