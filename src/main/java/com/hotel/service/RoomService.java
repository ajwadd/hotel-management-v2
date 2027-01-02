package com.hotel.service;

import com.hotel.dto.AvailableRoomDTO;
import com.hotel.dto.RoomSearchCriteria;
import com.hotel.model.Room;
import com.hotel.model.enums.RoomStatus;
import com.hotel.model.enums.RoomType;
import com.hotel.policy.PricingStrategy;
import com.hotel.repository.RoomRepository;
import com.hotel.repository.jdbc.RoomRepositoryImpl;
import com.hotel.util.DateUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RoomService {

    private final RoomRepository roomRepository;
    private final PricingService pricingService;

    public RoomService() {
        this.roomRepository = new RoomRepositoryImpl();
        this.pricingService = new PricingService();
    }

    public RoomService(RoomRepository roomRepository, PricingService pricingService) {
        this.roomRepository = roomRepository;
        this.pricingService = pricingService;
    }

    public List<AvailableRoomDTO> searchAvailableRooms(RoomSearchCriteria criteria) {
        List<Room> rooms = roomRepository.findAvailableRooms(criteria);
        List<AvailableRoomDTO> result = new ArrayList<>();

        long nights = DateUtils.calculateNights(criteria.getCheckInDate(), criteria.getCheckOutDate());

        for (Room room : rooms) {
            PricingStrategy.PricingResult pricing = pricingService.calculateStayPrice(room, criteria.getCheckInDate(), criteria.getCheckOutDate());
            String summary = String.join(" | ", pricing.getAppliedRules());
            if (summary.isBlank()) summary = "Tarif Standard";

            result.add(new AvailableRoomDTO(room, nights, pricing.getBasePrice(), pricing.getTotalPrice(), summary));
        }

        return result;
    }

    public List<Room> getAllRooms() {
        return roomRepository.findAll();
    }

    public Optional<Room> getRoomById(Long id) {
        return roomRepository.findById(id);
    }

    public Room createRoom(String roomNumber, RoomType type, BigDecimal basePricePerNight, int capacity) {
        Room room = new Room(null, roomNumber, type, basePricePerNight, RoomStatus.AVAILABLE, capacity);
        return roomRepository.save(room);
    }

    public boolean updateRoomStatus(Long roomId, RoomStatus newStatus) {
        Optional<Room> optRoom = roomRepository.findById(roomId);
        if (optRoom.isPresent()) {
            Room room = optRoom.get();
            room.setStatus(newStatus);
            return roomRepository.update(room);
        }
        return false;
    }

    public boolean deleteRoom(Long roomId) {
        return roomRepository.deleteById(roomId);
    }
}
