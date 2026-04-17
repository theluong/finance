package com.example.finance.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBUtil {
    private static final Path APP_DATA_DIR = Paths.get(System.getProperty("user.home"), ".finance-tracker");
    private static final Path DB_PATH = APP_DATA_DIR.resolve("finance-tracker.db");
    private static final String URL = "jdbc:sqlite:" + DB_PATH;

    static {
        try {
            Files.createDirectories(APP_DATA_DIR);
            Class.forName("org.sqlite.JDBC");
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to initialize SQLite storage at " + DB_PATH, exception);
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL);
    }
}
