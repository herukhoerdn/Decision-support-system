package org.spkaras.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.nio.file.Files;
import java.nio.file.Path;

public class DatabaseConfig {

    private static final String DB_DIRECTORY = "database";
    private static final String DB_NAME = "aras_spk.db";

    public static Connection getConnection() throws SQLException {

        try {
            Files.createDirectories(Path.of(DB_DIRECTORY));
        } catch (Exception e) {
            throw new SQLException(
                    "Gagal membuat folder database", e
            );
        }

        String url = "jdbc:sqlite:"
                + DB_DIRECTORY + "/" + DB_NAME;

        return DriverManager.getConnection(url);
    }
}
