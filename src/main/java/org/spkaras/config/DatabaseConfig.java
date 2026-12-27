package org.spkaras.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConfig {

    private static final String DEV_DB_PATH = "database/aras_spk.db";
    private static final String DB_NAME = "aras_spk.db";
    private static final String BUNDLED_DB_RESOURCE = "/db/aras_spk.db";
    private static final String APP_DIR_NAME = "SPK-ARAS";

    private static Path resolvedDbPath;

    public static synchronized Path getDatabasePath() throws SQLException {
        if (resolvedDbPath != null && Files.exists(resolvedDbPath)) {
            return resolvedDbPath;
        }

        // Mode development: jika database/aras_spk.db sudah ada di folder kerja project, gunakan itu.
        Path devPath = Path.of(DEV_DB_PATH);
        if (Files.exists(devPath)) {
            resolvedDbPath = devPath.toAbsolutePath();
            return resolvedDbPath;
        }

        // Mode aplikasi terpaket (.exe): simpan di %LOCALAPPDATA%\SPK-ARAS\aras_spk.db
        // agar selalu bisa ditulis (tidak terkena read-only Program Files).
        String localAppData = System.getenv("LOCALAPPDATA");
        Path targetDir;
        if (localAppData != null && !localAppData.isBlank()) {
            targetDir = Path.of(localAppData, APP_DIR_NAME);
        } else {
            targetDir = Path.of(System.getProperty("user.home"), "." + APP_DIR_NAME);
        }

        try {
            Files.createDirectories(targetDir);
            Path targetDb = targetDir.resolve(DB_NAME);

            // Salin database awal dari dalam resource JAR saat pertama kali dijalankan
            if (!Files.exists(targetDb)) {
                try (InputStream in = DatabaseConfig.class.getResourceAsStream(BUNDLED_DB_RESOURCE)) {
                    if (in != null) {
                        Files.copy(in, targetDb, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }

            resolvedDbPath = targetDb;
            return resolvedDbPath;
        } catch (IOException e) {
            throw new SQLException("Gagal menyiapkan file database: " + e.getMessage(), e);
        }
    }

    public static Connection getConnection() throws SQLException {
        Path dbPath = getDatabasePath();
        String url = "jdbc:sqlite:" + dbPath.toAbsolutePath();

        Connection connection = DriverManager.getConnection(url);
        try (var stmt = connection.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }
}
