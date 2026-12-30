package com.hotel.dto;

import com.hotel.model.enums.RoomType;
import java.math.BigDecimal;
import java.time.LocalDate;

public class RoomSearchCriteria {
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private RoomType roomType;
    private BigDecimal maxPricePerNight;
    private Integer minCapacity;

    public RoomSearchCriteria() {}

    public RoomSearchCriteria(LocalDate checkInDate, LocalDate checkOutDate, RoomType roomType, BigDecimal maxPricePerNight, Integer minCapacity) {
        this.checkInDate = checkInDate;
        this.checkOutDate = checkOutDate;
        this.roomType = roomType;
        this.maxPricePerNight = maxPricePerNight;
        this.minCapacity = minCapacity;
    }

    public LocalDate getCheckInDate() { return checkInDate; }
    public void setCheckInDate(LocalDate checkInDate) { this.checkInDate = checkInDate; }

    public LocalDate getCheckOutDate() { return checkOutDate; }
    public void setCheckOutDate(LocalDate checkOutDate) { this.checkOutDate = checkOutDate; }

    public RoomType getRoomType() { return roomType; }
    public void setRoomType(RoomType roomType) { this.roomType = roomType; }

    public BigDecimal getMaxPricePerNight() { return maxPricePerNight; }
    public void setMaxPricePerNight(BigDecimal maxPricePerNight) { this.maxPricePerNight = maxPricePerNight; }

    public Integer getMinCapacity() { return minCapacity; }
    public void setMinCapacity(Integer minCapacity) { this.minCapacity = minCapacity; }
}
