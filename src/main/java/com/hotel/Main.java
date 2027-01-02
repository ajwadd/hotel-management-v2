package com.hotel;

import com.hotel.config.DatabaseInitializer;
import com.hotel.ui.ConsoleUI;

public class Main {

    public static void main(String[] args) {
        System.out.println("Initialisation du système et contrôle des tables PostgreSQL...");
        try {
            DatabaseInitializer.initialize();
            System.out.println("✅ Base de données initialisée avec succès.");
        } catch (Exception e) {
            System.err.println("⚠️ Attention lors de l'initialisation DB : " + e.getMessage());
        }

        ConsoleUI ui = new ConsoleUI();
        ui.start();
    }
}
