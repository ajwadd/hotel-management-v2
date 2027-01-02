package com.hotel.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Scanner;

public class InputUtils {

    private static final Scanner scanner = new Scanner(System.in);

    public static String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public static int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException ignored) {}
            System.out.println("❌ Saisie invalide. Veuillez entrer un nombre entre " + min + " et " + max + ".");
        }
    }

    public static BigDecimal readBigDecimal(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                BigDecimal val = new BigDecimal(input);
                if (val.compareTo(BigDecimal.ZERO) >= 0) {
                    return val;
                }
            } catch (Exception ignored) {}
            System.out.println("❌ Montant invalide. Entrez un nombre positif (ex: 120.50).");
        }
    }

    public static LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt + " (AAAA-MM-JJ) : ");
            String input = scanner.nextLine().trim();
            try {
                return DateUtils.parseDate(input);
            } catch (Exception e) {
                System.out.println("❌ Format de date invalide. Format attendu : AAAA-MM-JJ (ex: 2026-07-15).");
            }
        }
    }
}
