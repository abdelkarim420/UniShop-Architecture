package tn.unishop.commun;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Base {
    private final String url;
    public Base(String nom) throws IOException {
        Path dossier = Path.of(System.getenv().getOrDefault("UNISHOP_DATA_DIR", "data")).toAbsolutePath().normalize();
        Files.createDirectories(dossier);
        url = "jdbc:h2:file:" + dossier.resolve(nom).toString().replace('\\', '/');
    }
    public Connection ouvrir() throws SQLException { return DriverManager.getConnection(url, "sa", ""); }
}
