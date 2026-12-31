package com.hotel.repository;

import com.hotel.dto.RoomSearchCriteria;
import com.hotel.model.Room;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RoomRepository {
    Room save(Room room);
    Optional<Room> findById(Long id);
    Optional<Room> findByRoomNumber(String roomNumber);
    List<Room> findAll();
    List<Room> findAvailableRooms(RoomSearchCriteria criteria);
    boolean isRoomAvailableForPeriod(Long roomId, LocalDate checkIn, LocalDate checkOut);
    boolean update(Room room);
    boolean deleteById(Long id);
}
