package com.travelmate.flight_service.event;

public enum TypeEvenement {
    RESERVATION_CREEE, RESERVATION_CONFIRMEE, RESERVATION_ANNULEE, RESERVATION_EXPIREE,
    VOL_ANNULE, VOL_RETARDE, COMPAGNIE_SUSPENDUE;

    /** L'étiquette collée sur le message : RESERVATION_CONFIRMEE devient reservation.confirmee */
    public String cleRoutage() {
        return name().toLowerCase().replace('_', '.');
    }
}