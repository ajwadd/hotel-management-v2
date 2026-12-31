package com.hotel.config;

import com.hotel.db.DatabaseConnection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Base64;
import java.util.Properties;

public class DatabaseInitializer {

    public static void initialize() {
        createDatabaseIfNotExists();
        createTables();
        seedInitialData();
    }

    private static void createDatabaseIfNotExists() {
        String dbUrl = DatabaseConfig.getUrl();
        if (dbUrl == null) return;

        try {
            // Extract server URL without target DB name
            // e.g. jdbc:postgresql://localhost:5432/hotel_db -> jdbc:postgresql://localhost:5432/postgres
            int lastSlashIndex = dbUrl.lastIndexOf("/");
            if (lastSlashIndex != -1) {
                String serverUrl = dbUrl.substring(0, lastSlashIndex + 1) + "postgres";
                String targetDbName = dbUrl.substring(lastSlashIndex + 1);
                int queryParamIndex = targetDbName.indexOf("?");
                if (queryParamIndex != -1) {
                    targetDbName = targetDbName.substring(0, queryParamIndex);
                }

                Class.forName("org.postgresql.Driver");
                try (Connection conn = DriverManager.getConnection(serverUrl, DatabaseConfig.getUser(), DatabaseConfig.getPassword());
                     Statement stmt = conn.createStatement()) {

                    ResultSet rs = stmt.executeQuery("SELECT 1 FROM pg_database WHERE datname = '" + targetDbName + "'");
                    if (!rs.next()) {
                        stmt.executeUpdate("CREATE DATABASE " + targetDbName);
                        System.out.println("Base de données '" + targetDbName + "' créée avec succès.");
                    }
                }
            }
        } catch (Exception e) {
            // Server might already exist or connection fails
            // System.err.println("Note initialisation DB : " + e.getMessage());
        }
    }

    private static void createTables() {
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id SERIAL PRIMARY KEY,
                    username VARCHAR(50) UNIQUE NOT NULL,
                    password_hash VARCHAR(128) NOT NULL,
                    salt VARCHAR(64) NOT NULL,
                    role VARCHAR(20) NOT NULL,
                    full_name VARCHAR(100) NOT NULL,
                    email VARCHAR(100) UNIQUE NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS rooms (
                    id SERIAL PRIMARY KEY,
                    room_number VARCHAR(20) UNIQUE NOT NULL,
                    type VARCHAR(20) NOT NULL,
                    base_price_per_night DECIMAL(10,2) NOT NULL,
                    status VARCHAR(20) NOT NULL,
                    capacity INT NOT NULL
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS reservations (
                    id SERIAL PRIMARY KEY,
                    user_id INT REFERENCES users(id) ON DELETE CASCADE,
                    room_id INT REFERENCES rooms(id) ON DELETE CASCADE,
                    check_in_date DATE NOT NULL,
                    check_out_date DATE NOT NULL,
                    total_price DECIMAL(10,2) NOT NULL,
                    status VARCHAR(20) NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS payments (
                    id SERIAL PRIMARY KEY,
                    reservation_id INT REFERENCES reservations(id) ON DELETE CASCADE,
                    amount DECIMAL(10,2) NOT NULL,
                    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    payment_method VARCHAR(30) NOT NULL,
                    status VARCHAR(20) NOT NULL
                );
            """);

            stmt.execute("""
                CREATE TABLE IF NOT EXISTS invoices (
                    id SERIAL PRIMARY KEY,
                    reservation_id INT REFERENCES reservations(id) ON DELETE CASCADE,
                    payment_id INT REFERENCES payments(id) ON DELETE CASCADE,
                    issue_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    amount_ht DECIMAL(10,2) NOT NULL,
                    tva_rate DECIMAL(4,2) NOT NULL,
                    tva_amount DECIMAL(10,2) NOT NULL,
                    amount_ttc DECIMAL(10,2) NOT NULL
                );
            """);

        } catch (Exception e) {
            System.err.println("Erreur lors de la création des tables JDBC : " + e.getMessage());
        }
    }

    private static void seedInitialData() {
        try (Connection conn = DatabaseConnection.getInstance().getConnection()) {
            // Seed Admin User
            try (PreparedStatement checkAdmin = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE username = ?")) {
                checkAdmin.setString(1, "admin");
                ResultSet rs = checkAdmin.executeQuery();
                if (rs.next() && rs.getInt(1) == 0) {
                    String salt = generateSalt();
                    String hash = hashPassword("admin123", salt);
                    try (PreparedStatement insertUser = conn.prepareStatement(
                        "INSERT INTO users (username, password_hash, salt, role, full_name, email) VALUES (?, ?, ?, ?, ?, ?)")) {
                        insertUser.setString(1, "admin");
                        insertUser.setString(2, hash);
                        insertUser.setString(3, salt);
                        insertUser.setString(4, "ADMIN");
                        insertUser.setString(5, "Administrateur Système");
                        insertUser.setString(6, "admin@hotel.com");
                        insertUser.executeUpdate();
                    }
                }
            }

            // Seed Demo Client User
            try (PreparedStatement checkClient = conn.prepareStatement("SELECT COUNT(*) FROM users WHERE username = ?")) {
                checkClient.setString(1, "client1");
                ResultSet rs = checkClient.executeQuery();
                if (rs.next() && rs.getInt(1) == 0) {
                    String salt = generateSalt();
                    String hash = hashPassword("client123", salt);
                    try (PreparedStatement insertUser = conn.prepareStatement(
                        "INSERT INTO users (username, password_hash, salt, role, full_name, email) VALUES (?, ?, ?, ?, ?, ?)")) {
                        insertUser.setString(1, "client1");
                        insertUser.setString(2, hash);
                        insertUser.setString(3, salt);
                        insertUser.setString(4, "CLIENT");
                        insertUser.setString(5, "Jean Dupont");
                        insertUser.setString(6, "jean.dupont@email.com");
                        insertUser.executeUpdate();
                    }
                }
            }

            // Seed Sample Rooms
            try (PreparedStatement checkRooms = conn.prepareStatement("SELECT COUNT(*) FROM rooms")) {
                ResultSet rs = checkRooms.executeQuery();
                if (rs.next() && rs.getInt(1) == 0) {
                    String[][] roomsData = {
                        {"101", "SINGLE", "80.00", "AVAILABLE", "1"},
                        {"102", "DOUBLE", "120.00", "AVAILABLE", "2"},
                        {"201", "SUITE", "250.00", "AVAILABLE", "4"},
                        {"202", "DOUBLE", "130.00", "AVAILABLE", "2"},
                        {"301", "DELUXE", "350.00", "AVAILABLE", "3"}
                    };
                    for (String[] r : roomsData) {
                        try (PreparedStatement insertRoom = conn.prepareStatement(
                            "INSERT INTO rooms (room_number, type, base_price_per_night, status, capacity) VALUES (?, ?, ?, ?, ?)")) {
                            insertRoom.setString(1, r[0]);
                            insertRoom.setString(2, r[1]);
                            insertRoom.setBigDecimal(3, new java.math.BigDecimal(r[2]));
                            insertRoom.setString(4, r[3]);
                            insertRoom.setInt(5, Integer.parseInt(r[4]));
                            insertRoom.executeUpdate();
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Erreur lors de l'initialisation des données : " + e.getMessage());
        }
    }

    private static String generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    private static String hashPassword(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Erreur de hachage du mot de passe", e);
        }
    }
}
