package com.hotel.dto;

import com.hotel.model.Room;
import java.math.BigDecimal;

public class AvailableRoomDTO {
    private Room room;
    private long numberOfNights;
    private BigDecimal baseTotalPrice;
    private BigDecimal calculatedTotalPrice;
    private String appliedDiscountsSummary;

    public AvailableRoomDTO() {}

    public AvailableRoomDTO(Room room, long numberOfNights, BigDecimal baseTotalPrice, BigDecimal calculatedTotalPrice, String appliedDiscountsSummary) {
        this.room = room;
        this.numberOfNights = numberOfNights;
        this.baseTotalPrice = baseTotalPrice;
        this.calculatedTotalPrice = calculatedTotalPrice;
        this.appliedDiscountsSummary = appliedDiscountsSummary;
    }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    public long getNumberOfNights() { return numberOfNights; }
    public void setNumberOfNights(long numberOfNights) { this.numberOfNights = numberOfNights; }

    public BigDecimal getBaseTotalPrice() { return baseTotalPrice; }
    public void setBaseTotalPrice(BigDecimal baseTotalPrice) { this.baseTotalPrice = baseTotalPrice; }

    public BigDecimal getCalculatedTotalPrice() { return calculatedTotalPrice; }
    public void setCalculatedTotalPrice(BigDecimal calculatedTotalPrice) { this.calculatedTotalPrice = calculatedTotalPrice; }

    public String getAppliedDiscountsSummary() { return appliedDiscountsSummary; }
    public void setAppliedDiscountsSummary(String appliedDiscountsSummary) { this.appliedDiscountsSummary = appliedDiscountsSummary; }
}
