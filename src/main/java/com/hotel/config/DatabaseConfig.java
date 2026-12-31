package com.hotel.config;

import java.io.InputStream;
import java.util.Properties;

public class DatabaseConfig {
    private static final Properties props = new Properties();

    static {
        try (InputStream input = DatabaseConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (input != null) {
                props.load(input);
            }
        } catch (Exception e) {
            System.err.println("Unable to load db.properties: " + e.getMessage());
        }
    }

    private static String resolve(String envKey, String propKey) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal;
        }
        return props.getProperty(propKey, "");
    }

    public static String getProperty(String key) {
        return props.getProperty(key);
    }

    public static String getUrl() {
        return resolve("DB_URL", "db.url");
    }

    public static String getUser() {
        return resolve("DB_USER", "db.user");
    }

    public static String getPassword() {
        return resolve("DB_PASSWORD", "db.password");
    }
}
