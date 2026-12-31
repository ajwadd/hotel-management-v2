package com.hotel.repository.jdbc;

import com.hotel.db.DatabaseConnection;
import com.hotel.dto.RoomSearchCriteria;
import com.hotel.model.Room;
import com.hotel.model.enums.RoomStatus;
import com.hotel.model.enums.RoomType;
import com.hotel.repository.RoomRepository;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RoomRepositoryImpl implements RoomRepository {

    @Override
    public Room save(Room room) {
        String sql = "INSERT INTO rooms (room_number, type, base_price_per_night, status, capacity) VALUES (?, ?, ?, ?, ?) RETURNING id";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.getRoomNumber());
            ps.setString(2, room.getType().name());
            ps.setBigDecimal(3, room.getBasePricePerNight());
            ps.setString(4, room.getStatus().name());
            ps.setInt(5, room.getCapacity());

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                room.setId(rs.getLong("id"));
            }
            return room;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la création de la chambre", e);
        }
    }

    @Override
    public Optional<Room> findById(Long id) {
        String sql = "SELECT * FROM rooms WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapResultSetToRoom(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la recherche de la chambre par ID", e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<Room> findByRoomNumber(String roomNumber) {
        String sql = "SELECT * FROM rooms WHERE room_number = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roomNumber);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapResultSetToRoom(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la recherche par numéro de chambre", e);
        }
        return Optional.empty();
    }

    @Override
    public List<Room> findAll() {
        List<Room> rooms = new ArrayList<>();
        String sql = "SELECT * FROM rooms ORDER BY room_number ASC";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                rooms.add(mapResultSetToRoom(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors du chargement des chambres", e);
        }
        return rooms;
    }

    @Override
    public List<Room> findAvailableRooms(RoomSearchCriteria criteria) {
        List<Room> rooms = new ArrayList<>();
        StringBuilder sql = new StringBuilder("""
            SELECT r.* FROM rooms r
            WHERE r.status != 'MAINTENANCE'
        """);

        List<Object> params = new ArrayList<>();

        if (criteria.getRoomType() != null) {
            sql.append(" AND r.type = ?");
            params.add(criteria.getRoomType().name());
        }

        if (criteria.getMaxPricePerNight() != null) {
            sql.append(" AND r.base_price_per_night <= ?");
            params.add(criteria.getMaxPricePerNight());
        }

        if (criteria.getMinCapacity() != null) {
            sql.append(" AND r.capacity >= ?");
            params.add(criteria.getMinCapacity());
        }

        // Anti double booking temporal overlap check
        if (criteria.getCheckInDate() != null && criteria.getCheckOutDate() != null) {
            sql.append("""
                 AND r.id NOT IN (
                     SELECT res.room_id FROM reservations res
                     WHERE res.status != 'CANCELLED'
                       AND res.check_in_date < ?
                       AND res.check_out_date > ?
                 )
            """);
            params.add(Date.valueOf(criteria.getCheckOutDate()));
            params.add(Date.valueOf(criteria.getCheckInDate()));
        }

        sql.append(" ORDER BY r.base_price_per_night ASC");

        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof String) {
                    ps.setString(i + 1, (String) param);
                } else if (param instanceof java.math.BigDecimal) {
                    ps.setBigDecimal(i + 1, (java.math.BigDecimal) param);
                } else if (param instanceof Integer) {
                    ps.setInt(i + 1, (Integer) param);
                } else if (param instanceof Date) {
                    ps.setDate(i + 1, (Date) param);
                }
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                rooms.add(mapResultSetToRoom(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la recherche des chambres disponibles", e);
        }
        return rooms;
    }

    @Override
    public boolean isRoomAvailableForPeriod(Long roomId, LocalDate checkIn, LocalDate checkOut) {
        String sql = """
            SELECT COUNT(*) FROM reservations
            WHERE room_id = ?
              AND status != 'CANCELLED'
              AND check_in_date < ?
              AND check_out_date > ?
        """;
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, roomId);
            ps.setDate(2, Date.valueOf(checkOut));
            ps.setDate(3, Date.valueOf(checkIn));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) == 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors du contrôle de disponibilité de la chambre", e);
        }
        return false;
    }

    @Override
    public boolean update(Room room) {
        String sql = "UPDATE rooms SET room_number = ?, type = ?, base_price_per_night = ?, status = ?, capacity = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, room.getRoomNumber());
            ps.setString(2, room.getType().name());
            ps.setBigDecimal(3, room.getBasePricePerNight());
            ps.setString(4, room.getStatus().name());
            ps.setInt(5, room.getCapacity());
            ps.setLong(6, room.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la mise à jour de la chambre", e);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM rooms WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la suppression de la chambre", e);
        }
    }

    private Room mapResultSetToRoom(ResultSet rs) throws SQLException {
        Room room = new Room();
        room.setId(rs.getLong("id"));
        room.setRoomNumber(rs.getString("room_number"));
        room.setType(RoomType.valueOf(rs.getString("type")));
        room.setBasePricePerNight(rs.getBigDecimal("base_price_per_night"));
        room.setStatus(RoomStatus.valueOf(rs.getString("status")));
        room.setCapacity(rs.getInt("capacity"));
        return room;
    }
}
