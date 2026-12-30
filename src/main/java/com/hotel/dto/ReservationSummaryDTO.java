package com.hotel.dto;

import com.hotel.model.Invoice;
import com.hotel.model.Payment;
import com.hotel.model.Reservation;
import com.hotel.model.Room;
import com.hotel.model.User;

public class ReservationSummaryDTO {
    private Reservation reservation;
    private Room room;
    private User user;
    private Payment payment;
    private Invoice invoice;

    public ReservationSummaryDTO() {}

    public ReservationSummaryDTO(Reservation reservation, Room room, User user, Payment payment, Invoice invoice) {
        this.reservation = reservation;
        this.room = room;
        this.user = user;
        this.payment = payment;
        this.invoice = invoice;
    }

    public Reservation getReservation() { return reservation; }
    public void setReservation(Reservation reservation) { this.reservation = reservation; }

    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Payment getPayment() { return payment; }
    public void setPayment(Payment payment) { this.payment = payment; }

    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice invoice) { this.invoice = invoice; }
}
