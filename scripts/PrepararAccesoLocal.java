import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Properties;

/** Prepara credenciales distintas en cada instalacion local; no modifica la base de datos. */
public class PrepararAccesoLocal {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Indica la carpeta backend.");
        Path archivo = Path.of(args[0]).toAbsolutePath().normalize().resolve(".env.local.properties");
        if (!Files.isDirectory(archivo.getParent()))
            throw new IllegalArgumentException("La carpeta backend no existe.");
        if (!Files.exists(archivo)) {
            String contenido = "# Acceso local privado. No compartir ni publicar.\n"
                + "ADMIN_PASSWORD=" + generarClave() + "\n"
                + "TECNICO_PASSWORD=" + generarClave() + "\n";
            Files.writeString(archivo, contenido, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        }
        var valores = new Properties();
        try (Reader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            valores.load(lector);
        }
        String admin = valores.getProperty("ADMIN_PASSWORD", "");
        String tecnico = valores.getProperty("TECNICO_PASSWORD", "");
        if (admin.length() < 12 || admin.length() > 64 || tecnico.length() < 12
                || tecnico.length() > 64 || admin.equals(tecnico))
            throw new IllegalStateException("Revisa las claves privadas del archivo de acceso local.");
        System.out.println("Acceso local: conserva estas claves en tu equipo.");
        System.out.println("Usuario admin / clave: " + admin);
        System.out.println("Usuario tecnico / clave: " + tecnico);
        System.out.println("Si configuraste usuarios o claves en variables de entorno, prevalecen esos valores.");
        System.out.println("Archivo privado: " + archivo);
        System.out.println();
    }

    private static String generarClave() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
