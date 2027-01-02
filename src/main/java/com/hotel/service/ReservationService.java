package com.hotel.service;

import com.hotel.db.DatabaseConnection;
import com.hotel.dto.ReservationSummaryDTO;
import com.hotel.exception.InvalidReservationException;
import com.hotel.exception.RoomNotAvailableException;
import com.hotel.model.*;
import com.hotel.model.enums.PaymentMethod;
import com.hotel.model.enums.ReservationStatus;
import com.hotel.policy.PricingStrategy;
import com.hotel.policy.RefundPolicy;
import com.hotel.policy.StandardRefundPolicy;
import com.hotel.repository.ReservationRepository;
import com.hotel.repository.RoomRepository;
import com.hotel.repository.jdbc.ReservationRepositoryImpl;
import com.hotel.repository.jdbc.RoomRepositoryImpl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final RoomRepository roomRepository;
    private final PricingService pricingService;
    private final RefundPolicy refundPolicy;

    public ReservationService() {
        this.reservationRepository = new ReservationRepositoryImpl();
        this.roomRepository = new RoomRepositoryImpl();
        this.pricingService = new PricingService();
        this.refundPolicy = new StandardRefundPolicy();
    }

    public ReservationService(ReservationRepository reservationRepository, RoomRepository roomRepository, PricingService pricingService, RefundPolicy refundPolicy) {
        this.reservationRepository = reservationRepository;
        this.roomRepository = roomRepository;
        this.pricingService = pricingService;
        this.refundPolicy = refundPolicy;
    }

    /**
     * Atomically creates reservation, records payment, and issues invoice inside a single JDBC Transaction.
     * Uses setAutoCommit(false) and rollback() on failure.
     */
    public ReservationSummaryDTO createReservationWithPayment(Long userId, Long roomId, LocalDate checkIn, LocalDate checkOut, PaymentMethod paymentMethod)
            throws RoomNotAvailableException, InvalidReservationException {

        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new InvalidReservationException("Les dates de séjour ne sont pas valides (Check-out doit être postérieur au Check-in).");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new InvalidReservationException("La date d'arrivée ne peut pas être dans le passé.");
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new InvalidReservationException("Chambre introuvable avec l'ID : " + roomId));

        // Anti double booking check
        if (!roomRepository.isRoomAvailableForPeriod(roomId, checkIn, checkOut)) {
            throw new RoomNotAvailableException("La chambre " + room.getRoomNumber() + " n'est plus disponible pour les dates demandées.");
        }

        // Calculate dynamic total price
        PricingStrategy.PricingResult pricing = pricingService.calculateStayPrice(room, checkIn, checkOut);
        BigDecimal totalPrice = pricing.getTotalPrice();

        Connection conn = null;
        try {
            conn = DatabaseConnection.getInstance().getConnection();
            // 1. Disable auto-commit for transaction atomicity
            conn.setAutoCommit(false);

            // 2. Insert Reservation
            Reservation res = new Reservation();
            res.setUserId(userId);
            res.setRoomId(roomId);
            res.setCheckInDate(checkIn);
            res.setCheckOutDate(checkOut);
            res.setTotalPrice(totalPrice);
            res.setStatus(ReservationStatus.CONFIRMED);

            res = reservationRepository.saveTransactional(conn, res);

            // 3. Record Payment
            Payment payment = new Payment();
            payment.setReservationId(res.getId());
            payment.setAmount(totalPrice);
            payment.setPaymentMethod(paymentMethod);
            payment.setStatus("COMPLETED");

            payment = reservationRepository.savePaymentTransactional(conn, payment);

            // 4. Issue Detailed Invoice (TVA 20%)
            Invoice invoice = new Invoice();
            invoice.setReservationId(res.getId());
            invoice.setPaymentId(payment.getId());
            invoice.setAmountTtc(totalPrice);

            invoice = reservationRepository.saveInvoiceTransactional(conn, invoice);

            // 5. Commit Transaction
            conn.commit();

            return reservationRepository.findSummaryById(res.getId())
                    .orElse(new ReservationSummaryDTO(res, room, null, payment, invoice));

        } catch (Exception e) {
            // Rollback on any failure
            if (conn != null) {
                try {
                    conn.rollback();
                    System.err.println("⚠️ Transaction JDBC annulée (Rollback effectué avec succès) due à : " + e.getMessage());
                } catch (Exception ex) {
                    System.err.println("Erreur critique lors du rollback : " + ex.getMessage());
                }
            }
            throw new InvalidReservationException("Échec de la réservation atomique : " + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (Exception ignored) {}
            }
        }
    }

    public RefundPolicy.RefundResult cancelReservation(Long reservationId, Long userId, boolean isAdmin) throws InvalidReservationException {
        Optional<ReservationSummaryDTO> optSummary = reservationRepository.findSummaryById(reservationId);
        if (optSummary.isEmpty()) {
            throw new InvalidReservationException("Réservation introuvable avec l'ID : " + reservationId);
        }

        ReservationSummaryDTO summary = optSummary.get();
        Reservation res = summary.getReservation();

        if (!isAdmin && !res.getUserId().equals(userId)) {
            throw new InvalidReservationException("Vous n'êtes pas autorisé à annuler cette réservation.");
        }

        if (res.getStatus() == ReservationStatus.CANCELLED) {
            throw new InvalidReservationException("Cette réservation a déjà été annulée.");
        }

        RefundPolicy.RefundResult refund = refundPolicy.calculateRefund(res.getTotalPrice(), res.getCheckInDate(), LocalDate.now());

        boolean updated = reservationRepository.updateStatus(reservationId, ReservationStatus.CANCELLED);
        if (!updated) {
            throw new InvalidReservationException("Impossible de mettre à jour le statut de la réservation.");
        }

        return refund;
    }

    public List<ReservationSummaryDTO> getUserReservations(Long userId) {
        return reservationRepository.findSummariesByUserId(userId);
    }

    public List<ReservationSummaryDTO> getAllReservations() {
        return reservationRepository.findAllSummaries();
    }

    public Optional<ReservationSummaryDTO> getReservationSummary(Long reservationId) {
        return reservationRepository.findSummaryById(reservationId);
    }
}
