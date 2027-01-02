package com.hotel.ui;

import com.hotel.dto.AvailableRoomDTO;
import com.hotel.dto.ReservationSummaryDTO;
import com.hotel.dto.RoomSearchCriteria;
import com.hotel.exception.AuthenticationException;
import com.hotel.exception.InvalidReservationException;
import com.hotel.exception.RoomNotAvailableException;
import com.hotel.model.Invoice;
import com.hotel.model.Payment;
import com.hotel.model.Reservation;
import com.hotel.model.Room;
import com.hotel.model.User;
import com.hotel.model.enums.PaymentMethod;
import com.hotel.model.enums.RoomStatus;
import com.hotel.model.enums.RoomType;
import com.hotel.model.enums.UserRole;
import com.hotel.policy.RefundPolicy;
import com.hotel.service.*;
import com.hotel.util.DateUtils;
import com.hotel.util.InputUtils;
import com.hotel.util.MoneyUtils;
import com.hotel.util.ValidationUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class ConsoleUI {

    private final AuthService authService;
    private final RoomService roomService;
    private final ReservationService reservationService;
    private final ReportService reportService;

    public ConsoleUI() {
        this.authService = new AuthService();
        this.roomService = new RoomService();
        this.reservationService = new ReservationService();
        this.reportService = new ReportService();
    }

    public void start() {
        System.out.println("==================================================================");
        System.out.println("   🏨  SYSTÈME DE GESTION HÔTELIÈRE - VERSION 2.0 (PostgreSQL)  ");
        System.out.println("==================================================================");

        boolean running = true;
        while (running) {
            if (!authService.isLoggedIn()) {
                running = showMainMenu();
            } else if (authService.isAdmin()) {
                showAdminMenu();
            } else {
                showClientMenu();
            }
        }

        System.out.println("\nMerci d'avoir utilisé le Système de Gestion Hôtelière. À bientôt ! 👋");
    }

    private boolean showMainMenu() {
        System.out.println("\n--- MENU PRINCIPAL ---");
        System.out.println("1. Connexion");
        System.out.println("2. Inscription NOUVEAU CLIENT");
        System.out.println("0. Quitter l'application");

        int choice = InputUtils.readInt("Votre choix : ", 0, 2);
        switch (choice) {
            case 1 -> handleLogin();
            case 2 -> handleRegister();
            case 0 -> { return false; }
        }
        return true;
    }

    private void handleLogin() {
        System.out.println("\n--- CONNEXION ---");
        String username = InputUtils.readString("Nom d'utilisateur : ");
        String password = InputUtils.readString("Mot de passe : ");

        try {
            User user = authService.login(username, password);
            System.out.println("\n✅ Bienvenue " + user.getFullName() + " (" + user.getRole() + ") !");
        } catch (AuthenticationException e) {
            System.out.println("❌ " + e.getMessage());
        }
    }

    private void handleRegister() {
        System.out.println("\n--- INSCRIPTION CLIENT ---");
        String username = InputUtils.readString("Choisissez un nom d'utilisateur : ");
        String password = InputUtils.readString("Choisissez un mot de passe : ");
        String fullName = InputUtils.readString("Nom et Prénom complets : ");

        String email;
        while (true) {
            email = InputUtils.readString("Adresse Email : ");
            if (ValidationUtils.isValidEmail(email)) break;
            System.out.println("❌ Adresse email invalide.");
        }

        try {
            User user = authService.register(username, password, fullName, email, UserRole.CLIENT);
            System.out.println("✅ Inscription réussie pour " + user.getFullName() + " ! Vous pouvez maintenant vous connecter.");
        } catch (AuthenticationException e) {
            System.out.println("❌ " + e.getMessage());
        }
    }

    // ================= CLIENT MENU =================
    private void showClientMenu() {
        System.out.println("\n--- ESPACE CLIENT (" + authService.getCurrentUser().getFullName() + ") ---");
        System.out.println("1. Rechercher des chambres disponibles & Calculer un devis");
        System.out.println("2. Effectuer une réservation (Paiement atomique & Facture TVA)");
        System.out.println("3. Voir mes réservations & Mes factures");
        System.out.println("4. Annuler une réservation (Calcul du remboursement / pénalité)");
        System.out.println("0. Se déconnecter");

        int choice = InputUtils.readInt("Votre choix : ", 0, 4);
        switch (choice) {
            case 1 -> handleSearchAvailableRooms();
            case 2 -> handleCreateReservation();
            case 3 -> handleViewClientReservations();
            case 4 -> handleCancelReservation();
            case 0 -> authService.logout();
        }
    }

    private void handleSearchAvailableRooms() {
        System.out.println("\n--- RECHERCHE DE CHAMBRES DISPONIBLES & TARIFICATION DYNAMIQUE ---");
        LocalDate checkIn = InputUtils.readDate("Date d'arrivée (Check-in)");
        LocalDate checkOut = InputUtils.readDate("Date de départ (Check-out)");

        if (!ValidationUtils.isValidDateRange(checkIn, checkOut)) {
            System.out.println("❌ Dates invalides ! Le check-in doit être au minimum aujourd'hui et le check-out après le check-in.");
            return;
        }

        System.out.println("Type de chambre souhaité (1: Tous, 2: SINGLE, 3: DOUBLE, 4: SUITE, 5: DELUXE)");
        int typeChoice = InputUtils.readInt("Choix : ", 1, 5);
        RoomType selectedType = switch (typeChoice) {
            case 2 -> RoomType.SINGLE;
            case 3 -> RoomType.DOUBLE;
            case 4 -> RoomType.SUITE;
            case 5 -> RoomType.DELUXE;
            default -> null;
        };

        RoomSearchCriteria criteria = new RoomSearchCriteria();
        criteria.setCheckInDate(checkIn);
        criteria.setCheckOutDate(checkOut);
        criteria.setRoomType(selectedType);

        List<AvailableRoomDTO> results = roomService.searchAvailableRooms(criteria);
        if (results.isEmpty()) {
            System.out.println("⚠️ Aucune chambre disponible pour les critères selectionnés.");
            return;
        }

        System.out.println("\n---------------------------------------------------------------------------------------------------------");
        System.out.printf("%-6s | %-8s | %-8s | %-8s | %-12s | %-15s | %-30s\n",
                "ID", "N° CH.", "TYPE", "CAPACITÉ", "PRIX DE BASE", "TOTAL DEVIS TTC", "RÈGLES TARIF/MAJORATION APPLIQUÉES");
        System.out.println("---------------------------------------------------------------------------------------------------------");

        for (AvailableRoomDTO dto : results) {
            Room r = dto.getRoom();
            System.out.printf("%-6d | %-8s | %-8s | %-8d | %-12s | %-15s | %-30s\n",
                    r.getId(),
                    r.getRoomNumber(),
                    r.getType(),
                    r.getCapacity(),
                    MoneyUtils.formatCurrency(r.getBasePricePerNight()) + "/nuit",
                    MoneyUtils.formatCurrency(dto.getCalculatedTotalPrice()),
                    dto.getAppliedDiscountsSummary());
        }
        System.out.println("---------------------------------------------------------------------------------------------------------");
    }

    private void handleCreateReservation() {
        System.out.println("\n--- RÉSERVATION DE CHAMBRE & PAIEMENT ATOMIQUE ---");
        Long roomId = (long) InputUtils.readInt("Entrez l'ID de la chambre à réserver : ", 1, 100000);
        LocalDate checkIn = InputUtils.readDate("Date d'arrivée (Check-in)");
        LocalDate checkOut = InputUtils.readDate("Date de départ (Check-out)");

        System.out.println("\nMode de Paiement :");
        System.out.println("1. Carte Bancaire");
        System.out.println("2. Espèces");
        System.out.println("3. Virement Bancaire");
        int payChoice = InputUtils.readInt("Choix : ", 1, 3);
        PaymentMethod method = switch (payChoice) {
            case 2 -> PaymentMethod.CASH;
            case 3 -> PaymentMethod.BANK_TRANSFER;
            default -> PaymentMethod.CREDIT_CARD;
        };

        try {
            System.out.println("\n⚙️ Traitement de la transaction JDBC atomique en cours...");
            ReservationSummaryDTO summary = reservationService.createReservationWithPayment(
                    authService.getCurrentUser().getId(),
                    roomId,
                    checkIn,
                    checkOut,
                    method
            );

            System.out.println("\n✅ RÉSERVATION CONFIRMÉE AVEC SUCCÈS !");
            displayDetailedInvoice(summary);

        } catch (RoomNotAvailableException | InvalidReservationException e) {
            System.out.println("❌ ÉCHEC DE LA RÉSERVATION : " + e.getMessage());
        }
    }

    private void handleViewClientReservations() {
        System.out.println("\n--- MES RÉSERVATIONS ET FACTURES ---");
        List<ReservationSummaryDTO> list = reservationService.getUserReservations(authService.getCurrentUser().getId());

        if (list.isEmpty()) {
            System.out.println("Vous n'avez aucune réservation enregistrée.");
            return;
        }

        for (ReservationSummaryDTO summary : list) {
            displayDetailedInvoice(summary);
            System.out.println("-----------------------------------------------------------------");
        }
    }

    private void handleCancelReservation() {
        System.out.println("\n--- ANNULATION DE RÉSERVATION ---");
        Long resId = (long) InputUtils.readInt("Entrez l'ID de la réservation à annuler : ", 1, 100000);

        try {
            RefundPolicy.RefundResult refund = reservationService.cancelReservation(resId, authService.getCurrentUser().getId(), authService.isAdmin());

            System.out.println("\n✅ RÉSERVATION ANNULÉE.");
            System.out.println("📜 Politique appliquée : " + refund.getPolicyDescription());
            System.out.println("💵 Montant Remboursable : " + MoneyUtils.formatCurrency(refund.getRefundAmount()) + " (" + refund.getRefundPercentage() + "%)");
            System.out.println("⚠️ Pénalité retenue      : " + MoneyUtils.formatCurrency(refund.getPenaltyAmount()));

        } catch (InvalidReservationException e) {
            System.out.println("❌ " + e.getMessage());
        }
    }

    // ================= ADMIN MENU =================
    private void showAdminMenu() {
        System.out.println("\n--- ESPACE ADMINISTRATEUR (" + authService.getCurrentUser().getFullName() + ") ---");
        System.out.println("1. Afficher l'état du parc de chambres");
        System.out.println("2. Ajouter une nouvelle chambre");
        System.out.println("3. Modifier le statut d'une chambre (MAINTENANCE/AVAILABLE)");
        System.out.println("4. Consulter l'ensemble des réservations & factures clients");
        System.out.println("5. Tableau de Bord KPI Analytiques (CA, Taux d'occupation, Panier moyen)");
        System.out.println("0. Se déconnecter");

        int choice = InputUtils.readInt("Votre choix : ", 0, 5);
        switch (choice) {
            case 1 -> handleAdminViewRooms();
            case 2 -> handleAdminAddRoom();
            case 3 -> handleAdminUpdateRoomStatus();
            case 4 -> handleAdminViewAllReservations();
            case 5 -> handleAdminViewKpis();
            case 0 -> authService.logout();
        }
    }

    private void handleAdminViewRooms() {
        System.out.println("\n--- LISTE DE TOUTES LES CHAMBRES ---");
        List<Room> rooms = roomService.getAllRooms();

        System.out.printf("%-5s | %-10s | %-10s | %-10s | %-15s | %-10s\n", "ID", "NUMÉRO", "TYPE", "CAPACITÉ", "PRIX BASE/NUIT", "STATUT");
        System.out.println("-------------------------------------------------------------------");
        for (Room r : rooms) {
            System.out.printf("%-5d | %-10s | %-10s | %-10d | %-15s | %-10s\n",
                    r.getId(), r.getRoomNumber(), r.getType(), r.getCapacity(),
                    MoneyUtils.formatCurrency(r.getBasePricePerNight()), r.getStatus());
        }
    }

    private void handleAdminAddRoom() {
        System.out.println("\n--- AJOUT D'UNE NOUVELLE CHAMBRE ---");
        String number = InputUtils.readString("Numéro de la chambre (ex: 401) : ");

        System.out.println("Type : 1: SINGLE, 2: DOUBLE, 3: SUITE, 4: DELUXE");
        int typeChoice = InputUtils.readInt("Choix : ", 1, 4);
        RoomType type = switch (typeChoice) {
            case 2 -> RoomType.DOUBLE;
            case 3 -> RoomType.SUITE;
            case 4 -> RoomType.DELUXE;
            default -> RoomType.SINGLE;
        };

        BigDecimal price = InputUtils.readBigDecimal("Prix de base par nuit (€) : ");
        int capacity = InputUtils.readInt("Capacité de personnes : ", 1, 10);

        Room room = roomService.createRoom(number, type, price, capacity);
        System.out.println("✅ Chambre N° " + room.getRoomNumber() + " créée avec succès (ID: " + room.getId() + ") !");
    }

    private void handleAdminUpdateRoomStatus() {
        System.out.println("\n--- CHANGER STATUT CHAMBRE ---");
        Long id = (long) InputUtils.readInt("ID de la chambre : ", 1, 100000);

        System.out.println("Nouveau Statut : 1: AVAILABLE, 2: MAINTENANCE, 3: OCCUPIED");
        int statChoice = InputUtils.readInt("Choix : ", 1, 3);
        RoomStatus status = switch (statChoice) {
            case 2 -> RoomStatus.MAINTENANCE;
            case 3 -> RoomStatus.OCCUPIED;
            default -> RoomStatus.AVAILABLE;
        };

        boolean updated = roomService.updateRoomStatus(id, status);
        if (updated) {
            System.out.println("✅ Statut de la chambre mis à jour vers " + status + ".");
        } else {
            System.out.println("❌ Chambre introuvable.");
        }
    }

    private void handleAdminViewAllReservations() {
        System.out.println("\n--- RÉSULTATS DE TOUTES LES RÉSERVATIONS DU SYSTÈME ---");
        List<ReservationSummaryDTO> list = reservationService.getAllReservations();
        if (list.isEmpty()) {
            System.out.println("Aucune réservation enregistrée.");
            return;
        }

        for (ReservationSummaryDTO summary : list) {
            displayDetailedInvoice(summary);
            System.out.println("-----------------------------------------------------------------");
        }
    }

    private void handleAdminViewKpis() {
        System.out.println("\n--- TABLEAU DE BORD & KPIS ANALYTIQUES DE L'HÔTEL ---");
        ReportService.KpiReport report = reportService.generateKpiReport();

        System.out.println("📊 Taux d'occupation actuel   : " + String.format("%.2f", report.getOccupancyRate()) + " %");
        System.out.println("💰 Chiffre d'Affaires Total   : " + MoneyUtils.formatCurrency(report.getTotalRevenue()));
        System.out.println("🛒 Panier Moyen / Séjour      : " + MoneyUtils.formatCurrency(report.getAverageCart()));

        System.out.println("\n🏆 TOP CHAMBRES LES PLUS SOLLICITÉES :");
        List<Object[]> popular = report.getMostRequestedRooms();
        if (popular.isEmpty()) {
            System.out.println("   (Aucune donnée de réservation disponible)");
        } else {
            int rank = 1;
            for (Object[] row : popular) {
                System.out.printf("   %d. Chambre N° %s (%s) - %d réservation(s)\n",
                        rank++, row[0], row[1], row[2]);
            }
        }
    }

    private void displayDetailedInvoice(ReservationSummaryDTO summary) {
        Reservation res = summary.getReservation();
        Room room = summary.getRoom();
        User user = summary.getUser();
        Invoice inv = summary.getInvoice();
        Payment pay = summary.getPayment();

        System.out.println("\n============================================================");
        System.out.println("                 🧾 FACTURE & RÉCAPITULATIF                  ");
        System.out.println("============================================================");
        System.out.println("Réservation ID : #" + res.getId() + " | Statut : " + res.getStatus());
        if (user != null) {
            System.out.println("Client         : " + user.getFullName() + " (" + user.getEmail() + ")");
        }
        if (room != null) {
            System.out.println("Chambre        : N° " + room.getRoomNumber() + " [" + room.getType() + "]");
        }
        System.out.println("Dates Séjour   : Du " + DateUtils.formatDate(res.getCheckInDate()) + " au " + DateUtils.formatDate(res.getCheckOutDate()) + " (" + DateUtils.calculateNights(res.getCheckInDate(), res.getCheckOutDate()) + " nuits)");

        if (pay != null) {
            System.out.println("Paiement       : " + pay.getPaymentMethod().getLabel() + " (" + pay.getStatus() + ")");
        }

        if (inv != null) {
            System.out.println("\n--- DÉTAIL FISCAL (TVA 20%) ---");
            System.out.println("Montant Hors Taxes (HT)  : " + MoneyUtils.formatCurrency(inv.getAmountHt()));
            System.out.println("Montant TVA (20.0%)      : " + MoneyUtils.formatCurrency(inv.getTvaAmount()));
            System.out.println("MONTANT TOTAL TTC        : " + MoneyUtils.formatCurrency(inv.getAmountTtc()));
        } else {
            System.out.println("Montant Total TTC        : " + MoneyUtils.formatCurrency(res.getTotalPrice()));
        }
        System.out.println("============================================================\n");
    }
}
