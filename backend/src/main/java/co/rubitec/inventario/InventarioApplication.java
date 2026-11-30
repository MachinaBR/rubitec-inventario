package co.rubitec.inventario;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import java.net.URI;
import java.util.Map;

@SpringBootApplication
public class InventarioApplication {
    public static void main(String[] args) {
        var application = new SpringApplication(InventarioApplication.class);
        String renderDatabase = System.getenv("RENDER_POSTGRES_URL");
        if (renderDatabase != null && !renderDatabase.isBlank()) {
            URI database = URI.create(renderDatabase);
            int port = database.getPort() == -1 ? 5432 : database.getPort();
            String jdbc = "jdbc:postgresql://" + database.getHost() + ":" + port + database.getRawPath();
            application.setDefaultProperties(Map.of("DB_URL", jdbc));
        }
        application.run(args);
    }
}
