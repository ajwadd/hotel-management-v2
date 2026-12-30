package com.hotel.model.enums;

public enum PaymentMethod {
    CREDIT_CARD("Carte Bancaire"),
    CASH("Espèces"),
    BANK_TRANSFER("Virement Bancaire");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
