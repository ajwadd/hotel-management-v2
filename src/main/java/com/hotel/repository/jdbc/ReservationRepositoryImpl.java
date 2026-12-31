package com.hotel.repository.jdbc;

import com.hotel.db.DatabaseConnection;
import com.hotel.dto.ReservationSummaryDTO;
import com.hotel.model.Invoice;
import com.hotel.model.Payment;
import com.hotel.model.Reservation;
import com.hotel.model.Room;
import com.hotel.model.User;
import com.hotel.model.enums.PaymentMethod;
import com.hotel.model.enums.ReservationStatus;
import com.hotel.model.enums.RoomStatus;
import com.hotel.model.enums.RoomType;
import com.hotel.model.enums.UserRole;
import com.hotel.repository.ReservationRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReservationRepositoryImpl implements ReservationRepository {

    @Override
    public Reservation saveTransactional(Connection conn, Reservation reservation) {
        String sql = "INSERT INTO reservations (user_id, room_id, check_in_date, check_out_date, total_price, status) VALUES (?, ?, ?, ?, ?, ?) RETURNING id, created_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, reservation.getUserId());
            ps.setLong(2, reservation.getRoomId());
            ps.setDate(3, Date.valueOf(reservation.getCheckInDate()));
            ps.setDate(4, Date.valueOf(reservation.getCheckOutDate()));
            ps.setBigDecimal(5, reservation.getTotalPrice());
            ps.setString(6, reservation.getStatus().name());

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                reservation.setId(rs.getLong("id"));
                reservation.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
            }
            return reservation;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC transactional lors de la sauvegarde de la réservation", e);
        }
    }

    @Override
    public Payment savePaymentTransactional(Connection conn, Payment payment) {
        String sql = "INSERT INTO payments (reservation_id, amount, payment_method, status) VALUES (?, ?, ?, ?) RETURNING id, payment_date";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, payment.getReservationId());
            ps.setBigDecimal(2, payment.getAmount());
            ps.setString(3, payment.getPaymentMethod().name());
            ps.setString(4, payment.getStatus());

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                payment.setId(rs.getLong("id"));
                payment.setPaymentDate(rs.getTimestamp("payment_date").toLocalDateTime());
            }
            return payment;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC transactional lors de la sauvegarde du paiement", e);
        }
    }

    @Override
    public Invoice saveInvoiceTransactional(Connection conn, Invoice invoice) {
        String sql = "INSERT INTO invoices (reservation_id, payment_id, amount_ht, tva_rate, tva_amount, amount_ttc) VALUES (?, ?, ?, ?, ?, ?) RETURNING id, issue_date";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, invoice.getReservationId());
            ps.setLong(2, invoice.getPaymentId());
            ps.setBigDecimal(3, invoice.getAmountHt());
            ps.setBigDecimal(4, invoice.getTvaRate());
            ps.setBigDecimal(5, invoice.getTvaAmount());
            ps.setBigDecimal(6, invoice.getAmountTtc());

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                invoice.setId(rs.getLong("id"));
                invoice.setIssueDate(rs.getTimestamp("issue_date").toLocalDateTime());
            }
            return invoice;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC transactional lors de la création de la facture", e);
        }
    }

    @Override
    public Optional<Reservation> findById(Long id) {
        String sql = "SELECT * FROM reservations WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapResultSetToReservation(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la recherche de la réservation par ID", e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<ReservationSummaryDTO> findSummaryById(Long id) {
        String sql = """
            SELECT res.id AS res_id, res.user_id, res.room_id, res.check_in_date, res.check_out_date, res.total_price AS res_total, res.status AS res_status, res.created_at AS res_created,
                   u.username, u.full_name, u.email, u.role,
                   r.room_number, r.type AS room_type, r.base_price_per_night, r.status AS room_status, r.capacity,
                   p.id AS pay_id, p.amount AS pay_amount, p.payment_date, p.payment_method, p.status AS pay_status,
                   inv.id AS inv_id, inv.issue_date, inv.amount_ht, inv.tva_rate, inv.tva_amount, inv.amount_ttc
            FROM reservations res
            JOIN users u ON res.user_id = u.id
            JOIN rooms r ON res.room_id = r.id
            LEFT JOIN payments p ON res.id = p.reservation_id
            LEFT JOIN invoices inv ON res.id = inv.reservation_id
            WHERE res.id = ?
        """;
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapResultSetToSummary(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors du chargement du résumé de réservation", e);
        }
        return Optional.empty();
    }

    @Override
    public List<Reservation> findByUserId(Long userId) {
        List<Reservation> list = new ArrayList<>();
        String sql = "SELECT * FROM reservations WHERE user_id = ? ORDER BY id DESC";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapResultSetToReservation(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la récupération des réservations utilisateur", e);
        }
        return list;
    }

    @Override
    public List<ReservationSummaryDTO> findSummariesByUserId(Long userId) {
        List<ReservationSummaryDTO> list = new ArrayList<>();
        String sql = """
            SELECT res.id AS res_id, res.user_id, res.room_id, res.check_in_date, res.check_out_date, res.total_price AS res_total, res.status AS res_status, res.created_at AS res_created,
                   u.username, u.full_name, u.email, u.role,
                   r.room_number, r.type AS room_type, r.base_price_per_night, r.status AS room_status, r.capacity,
                   p.id AS pay_id, p.amount AS pay_amount, p.payment_date, p.payment_method, p.status AS pay_status,
                   inv.id AS inv_id, inv.issue_date, inv.amount_ht, inv.tva_rate, inv.tva_amount, inv.amount_ttc
            FROM reservations res
            JOIN users u ON res.user_id = u.id
            JOIN rooms r ON res.room_id = r.id
            LEFT JOIN payments p ON res.id = p.reservation_id
            LEFT JOIN invoices inv ON res.id = inv.reservation_id
            WHERE res.user_id = ?
            ORDER BY res.id DESC
        """;
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapResultSetToSummary(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la récupération des résumés de réservations", e);
        }
        return list;
    }

    @Override
    public List<ReservationSummaryDTO> findAllSummaries() {
        List<ReservationSummaryDTO> list = new ArrayList<>();
        String sql = """
            SELECT res.id AS res_id, res.user_id, res.room_id, res.check_in_date, res.check_out_date, res.total_price AS res_total, res.status AS res_status, res.created_at AS res_created,
                   u.username, u.full_name, u.email, u.role,
                   r.room_number, r.type AS room_type, r.base_price_per_night, r.status AS room_status, r.capacity,
                   p.id AS pay_id, p.amount AS pay_amount, p.payment_date, p.payment_method, p.status AS pay_status,
                   inv.id AS inv_id, inv.issue_date, inv.amount_ht, inv.tva_rate, inv.tva_amount, inv.amount_ttc
            FROM reservations res
            JOIN users u ON res.user_id = u.id
            JOIN rooms r ON res.room_id = r.id
            LEFT JOIN payments p ON res.id = p.reservation_id
            LEFT JOIN invoices inv ON res.id = inv.reservation_id
            ORDER BY res.id DESC
        """;
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapResultSetToSummary(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors du chargement de l'ensemble des réservations", e);
        }
        return list;
    }

    @Override
    public boolean updateStatus(Long reservationId, ReservationStatus status) {
        String sql = "UPDATE reservations SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setLong(2, reservationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la mise à jour du statut de réservation", e);
        }
    }

    @Override
    public double calculateOccupancyRate() {
        // Taux d'occupation = (Chambres actuellement réservées aujourd'hui / Total chambres) * 100
        String totalRoomsSql = "SELECT COUNT(*) FROM rooms";
        String occupiedRoomsSql = """
            SELECT COUNT(DISTINCT room_id) FROM reservations
            WHERE status = 'CONFIRMED'
              AND check_in_date <= CURRENT_DATE
              AND check_out_date > CURRENT_DATE
        """;
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement()) {

            int totalRooms = 0;
            ResultSet rs1 = stmt.executeQuery(totalRoomsSql);
            if (rs1.next()) totalRooms = rs1.getInt(1);
            if (totalRooms == 0) return 0.0;

            int occupiedRooms = 0;
            ResultSet rs2 = stmt.executeQuery(occupiedRoomsSql);
            if (rs2.next()) occupiedRooms = rs2.getInt(1);

            return ((double) occupiedRooms / totalRooms) * 100.0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors du calcul du taux d'occupation", e);
        }
    }

    @Override
    public BigDecimal calculateTotalRevenue() {
        String sql = "SELECT SUM(amount) FROM payments WHERE status = 'COMPLETED'";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                BigDecimal sum = rs.getBigDecimal(1);
                return sum != null ? sum : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors du calcul du chiffre d'affaires", e);
        }
        return BigDecimal.ZERO;
    }

    @Override
    public BigDecimal calculateAverageCart() {
        String sql = "SELECT AVG(total_price) FROM reservations WHERE status != 'CANCELLED'";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                BigDecimal avg = rs.getBigDecimal(1);
                return avg != null ? avg.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors du calcul du panier moyen", e);
        }
        return BigDecimal.ZERO;
    }

    @Override
    public List<Object[]> getMostRequestedRooms() {
        List<Object[]> result = new ArrayList<>();
        String sql = """
            SELECT r.room_number, r.type, COUNT(res.id) AS reservation_count
            FROM rooms r
            JOIN reservations res ON r.id = res.room_id
            WHERE res.status != 'CANCELLED'
            GROUP BY r.id, r.room_number, r.type
            ORDER BY reservation_count DESC
            LIMIT 5
        """;
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                result.add(new Object[]{
                    rs.getString("room_number"),
                    rs.getString("type"),
                    rs.getLong("reservation_count")
                });
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur JDBC lors de la récupération des chambres les plus sollicitées", e);
        }
        return result;
    }

    private Reservation mapResultSetToReservation(ResultSet rs) throws SQLException {
        Reservation res = new Reservation();
        res.setId(rs.getLong("id"));
        res.setUserId(rs.getLong("user_id"));
        res.setRoomId(rs.getLong("room_id"));
        res.setCheckInDate(rs.getDate("check_in_date").toLocalDate());
        res.setCheckOutDate(rs.getDate("check_out_date").toLocalDate());
        res.setTotalPrice(rs.getBigDecimal("total_price"));
        res.setStatus(ReservationStatus.valueOf(rs.getString("status")));
        res.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return res;
    }

    private ReservationSummaryDTO mapResultSetToSummary(ResultSet rs) throws SQLException {
        Reservation res = mapResultSetToReservation(rs);

        User user = new User();
        user.setId(res.getUserId());
        user.setUsername(rs.getString("username"));
        user.setFullName(rs.getString("full_name"));
        user.setEmail(rs.getString("email"));
        user.setRole(UserRole.valueOf(rs.getString("role")));

        Room room = new Room();
        room.setId(res.getRoomId());
        room.setRoomNumber(rs.getString("room_number"));
        room.setType(RoomType.valueOf(rs.getString("room_type")));
        room.setBasePricePerNight(rs.getBigDecimal("base_price_per_night"));
        room.setStatus(RoomStatus.valueOf(rs.getString("room_status")));
        room.setCapacity(rs.getInt("capacity"));

        Payment payment = null;
        if (rs.getObject("pay_id") != null) {
            payment = new Payment();
            payment.setId(rs.getLong("pay_id"));
            payment.setReservationId(res.getId());
            payment.setAmount(rs.getBigDecimal("pay_amount"));
            payment.setPaymentDate(rs.getTimestamp("payment_date").toLocalDateTime());
            payment.setPaymentMethod(PaymentMethod.valueOf(rs.getString("payment_method")));
            payment.setStatus(rs.getString("pay_status"));
        }

        Invoice invoice = null;
        if (rs.getObject("inv_id") != null) {
            invoice = new Invoice();
            invoice.setId(rs.getLong("inv_id"));
            invoice.setReservationId(res.getId());
            if (payment != null) invoice.setPaymentId(payment.getId());
            invoice.setIssueDate(rs.getTimestamp("issue_date").toLocalDateTime());
            invoice.setAmountHt(rs.getBigDecimal("amount_ht"));
            invoice.setTvaRate(rs.getBigDecimal("tva_rate"));
            invoice.setTvaAmount(rs.getBigDecimal("tva_amount"));
            invoice.setAmountTtc(rs.getBigDecimal("amount_ttc"));
        }

        return new ReservationSummaryDTO(res, room, user, payment, invoice);
    }
}
