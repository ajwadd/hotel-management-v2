package com.hotel.service;

import com.hotel.repository.ReservationRepository;
import com.hotel.repository.jdbc.ReservationRepositoryImpl;
import com.hotel.util.MoneyUtils;

import java.math.BigDecimal;
import java.util.List;

public class ReportService {

    private final ReservationRepository reservationRepository;

    public ReportService() {
        this.reservationRepository = new ReservationRepositoryImpl();
    }

    public ReportService(ReservationRepository reservationRepository) {
        this.reservationRepository = reservationRepository;
    }

    public static class KpiReport {
        private final double occupancyRate;
        private final BigDecimal totalRevenue;
        private final BigDecimal averageCart;
        private final List<Object[]> mostRequestedRooms;

        public KpiReport(double occupancyRate, BigDecimal totalRevenue, BigDecimal averageCart, List<Object[]> mostRequestedRooms) {
            this.occupancyRate = occupancyRate;
            this.totalRevenue = totalRevenue;
            this.averageCart = averageCart;
            this.mostRequestedRooms = mostRequestedRooms;
        }

        public double getOccupancyRate() { return occupancyRate; }
        public BigDecimal getTotalRevenue() { return totalRevenue; }
        public BigDecimal getAverageCart() { return averageCart; }
        public List<Object[]> getMostRequestedRooms() { return mostRequestedRooms; }
    }

    public KpiReport generateKpiReport() {
        double occupancyRate = reservationRepository.calculateOccupancyRate();
        BigDecimal totalRevenue = reservationRepository.calculateTotalRevenue();
        BigDecimal averageCart = reservationRepository.calculateAverageCart();
        List<Object[]> popularRooms = reservationRepository.getMostRequestedRooms();

        return new KpiReport(occupancyRate, totalRevenue, averageCart, popularRooms);
    }
}
