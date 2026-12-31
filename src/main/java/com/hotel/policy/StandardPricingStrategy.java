package com.hotel.policy;

import com.hotel.model.Room;
import com.hotel.util.DateUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class StandardPricingStrategy implements PricingStrategy {

    @Override
    public PricingResult calculatePrice(Room room, LocalDate checkIn, LocalDate checkOut, LocalDate bookingDate) {
        if (bookingDate == null) bookingDate = LocalDate.now();

        long totalNights = DateUtils.calculateNights(checkIn, checkOut);
        if (totalNights <= 0) {
            return new PricingResult(BigDecimal.ZERO, BigDecimal.ZERO, List.of("Durée invalide"));
        }

        BigDecimal roomBaseRate = room.getBasePricePerNight();
        BigDecimal unadjustedBaseTotal = roomBaseRate.multiply(BigDecimal.valueOf(totalNights));
        List<String> rulesSummary = new ArrayList<>();

        BigDecimal subtotalNightsSum = BigDecimal.ZERO;
        boolean hasHighSeason = false;
        boolean hasLowSeason = false;
        boolean hasWeekend = false;

        // 1. Calculate per-night adjustments
        LocalDate currentDate = checkIn;
        while (currentDate.isBefore(checkOut)) {
            BigDecimal nightRate = roomBaseRate;

            // Haute saison (+30%)
            if (DateUtils.isHighSeason(currentDate)) {
                nightRate = nightRate.multiply(new BigDecimal("1.30"));
                hasHighSeason = true;
            }
            // Basse saison (-15%)
            else if (DateUtils.isLowSeason(currentDate)) {
                nightRate = nightRate.multiply(new BigDecimal("0.85"));
                hasLowSeason = true;
            }

            // Majoration Week-end (Vendredi soir, Samedi soir) (+15%)
            if (DateUtils.isWeekendNight(currentDate)) {
                nightRate = nightRate.multiply(new BigDecimal("1.15"));
                hasWeekend = true;
            }

            subtotalNightsSum = subtotalNightsSum.add(nightRate);
            currentDate = currentDate.plusDays(1);
        }

        if (hasHighSeason) rulesSummary.add("Haute Saison (+30% sur nuits Juillet/Août)");
        if (hasLowSeason) rulesSummary.add("Basse Saison (-15% sur nuits Nov-Fév)");
        if (hasWeekend) rulesSummary.add("Majoration Week-end (+15% sur nuits Ven/Sam)");

        BigDecimal total = subtotalNightsSum;

        // 2. Duration Discounts
        if (totalNights >= 14) {
            total = total.multiply(new BigDecimal("0.85")); // -15%
            rulesSummary.add("Long Séjour Palier 2 (>= 14 nuits : -15% sur le total)");
        } else if (totalNights >= 7) {
            total = total.multiply(new BigDecimal("0.90")); // -10%
            rulesSummary.add("Long Séjour Palier 1 (>= 7 nuits : -10% sur le total)");
        }

        // 3. Advance / Last-minute booking adjustments
        long advanceDays = ChronoUnit.DAYS.between(bookingDate, checkIn);
        if (advanceDays >= 30) {
            total = total.multiply(new BigDecimal("0.95")); // -5%
            rulesSummary.add("Réservation Anticipée (>= 30 jours : -5% sur le total)");
        } else if (advanceDays <= 3) {
            total = total.multiply(new BigDecimal("1.10")); // +10%
            rulesSummary.add("Réservation Dernière Minute (<= 3 jours : +10% sur le total)");
        }

        BigDecimal finalPrice = total.setScale(2, RoundingMode.HALF_UP);
        return new PricingResult(finalPrice, unadjustedBaseTotal.setScale(2, RoundingMode.HALF_UP), rulesSummary);
    }
}
