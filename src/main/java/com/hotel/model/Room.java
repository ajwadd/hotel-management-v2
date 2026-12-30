package com.hotel.model;

import com.hotel.model.enums.RoomStatus;
import com.hotel.model.enums.RoomType;
import java.math.BigDecimal;

public class Room {
    private Long id;
    private String roomNumber;
    private RoomType type;
    private BigDecimal basePricePerNight;
    private RoomStatus status;
    private int capacity;

    public Room() {}

    public Room(Long id, String roomNumber, RoomType type, BigDecimal basePricePerNight, RoomStatus status, int capacity) {
        this.id = id;
        this.roomNumber = roomNumber;
        this.type = type;
        this.basePricePerNight = basePricePerNight;
        this.status = status;
        this.capacity = capacity;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public RoomType getType() { return type; }
    public void setType(RoomType type) { this.type = type; }

    public BigDecimal getBasePricePerNight() { return basePricePerNight; }
    public void setBasePricePerNight(BigDecimal basePricePerNight) { this.basePricePerNight = basePricePerNight; }

    public RoomStatus getStatus() { return status; }
    public void setStatus(RoomStatus status) { this.status = status; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
}
