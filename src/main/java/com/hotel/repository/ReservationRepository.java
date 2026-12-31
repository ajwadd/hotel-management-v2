package com.hotel.repository;

import com.hotel.dto.ReservationSummaryDTO;
import com.hotel.model.Invoice;
import com.hotel.model.Payment;
import com.hotel.model.Reservation;
import com.hotel.model.enums.ReservationStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository {
    Reservation saveTransactional(Connection conn, Reservation reservation);
    Payment savePaymentTransactional(Connection conn, Payment payment);
    Invoice saveInvoiceTransactional(Connection conn, Invoice invoice);

    Optional<Reservation> findById(Long id);
    Optional<ReservationSummaryDTO> findSummaryById(Long id);
    List<Reservation> findByUserId(Long userId);
    List<ReservationSummaryDTO> findSummariesByUserId(Long userId);
    List<ReservationSummaryDTO> findAllSummaries();

    boolean updateStatus(Long reservationId, ReservationStatus status);

    // KPI Reports queries
    double calculateOccupancyRate();
    BigDecimal calculateTotalRevenue();
    BigDecimal calculateAverageCart();
    List<Object[]> getMostRequestedRooms();
}
