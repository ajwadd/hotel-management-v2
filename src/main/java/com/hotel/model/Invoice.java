package com.hotel.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class Invoice {
    private Long id;
    private Long reservationId;
    private Long paymentId;
    private LocalDateTime issueDate;
    private BigDecimal amountHt;
    private BigDecimal tvaRate; // e.g. 0.20 for 20%
    private BigDecimal tvaAmount;
    private BigDecimal amountTtc;

    public Invoice() {}

    public Invoice(Long id, Long reservationId, Long paymentId, LocalDateTime issueDate, BigDecimal amountTtc) {
        this.id = id;
        this.reservationId = reservationId;
        this.paymentId = paymentId;
        this.issueDate = issueDate;
        this.amountTtc = amountTtc;
        this.tvaRate = new BigDecimal("0.20");
        calculateTaxes();
    }

    public void calculateTaxes() {
        if (this.amountTtc != null) {
            // HT = TTC / 1.20
            this.amountHt = this.amountTtc.divide(new BigDecimal("1.20"), 2, RoundingMode.HALF_UP);
            this.tvaAmount = this.amountTtc.subtract(this.amountHt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReservationId() { return reservationId; }
    public void setReservationId(Long reservationId) { this.reservationId = reservationId; }

    public Long getPaymentId() { return paymentId; }
    public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }

    public LocalDateTime getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDateTime issueDate) { this.issueDate = issueDate; }

    public BigDecimal getAmountHt() { return amountHt; }
    public void setAmountHt(BigDecimal amountHt) { this.amountHt = amountHt; }

    public BigDecimal getTvaRate() { return tvaRate; }
    public void setTvaRate(BigDecimal tvaRate) { this.tvaRate = tvaRate; }

    public BigDecimal getTvaAmount() { return tvaAmount; }
    public void setTvaAmount(BigDecimal tvaAmount) { this.tvaAmount = tvaAmount; }

    public BigDecimal getAmountTtc() { return amountTtc; }
    public void setAmountTtc(BigDecimal amountTtc) { 
        this.amountTtc = amountTtc;
        calculateTaxes();
    }
}
