package com.hotel.service;

import com.hotel.model.Room;
import com.hotel.policy.PricingStrategy;
import com.hotel.policy.StandardPricingStrategy;

import java.time.LocalDate;

public class PricingService {

    private final PricingStrategy pricingStrategy;

    public PricingService() {
        this.pricingStrategy = new StandardPricingStrategy();
    }

    public PricingService(PricingStrategy pricingStrategy) {
        this.pricingStrategy = pricingStrategy;
    }

    public PricingStrategy.PricingResult calculateStayPrice(Room room, LocalDate checkIn, LocalDate checkOut) {
        return pricingStrategy.calculatePrice(room, checkIn, checkOut, LocalDate.now());
    }

    public PricingStrategy.PricingResult calculateStayPrice(Room room, LocalDate checkIn, LocalDate checkOut, LocalDate bookingDate) {
        return pricingStrategy.calculatePrice(room, checkIn, checkOut, bookingDate);
    }
}
