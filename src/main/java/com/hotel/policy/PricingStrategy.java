package com.hotel.policy;

import com.hotel.model.Room;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PricingStrategy {

    class PricingResult {
        private final BigDecimal totalPrice;
        private final BigDecimal basePrice;
        private final List<String> appliedRules;

        public PricingResult(BigDecimal totalPrice, BigDecimal basePrice, List<String> appliedRules) {
            this.totalPrice = totalPrice;
            this.basePrice = basePrice;
            this.appliedRules = appliedRules;
        }

        public BigDecimal getTotalPrice() { return totalPrice; }
        public BigDecimal getBasePrice() { return basePrice; }
        public List<String> getAppliedRules() { return appliedRules; }
    }

    PricingResult calculatePrice(Room room, LocalDate checkIn, LocalDate checkOut, LocalDate bookingDate);
}
