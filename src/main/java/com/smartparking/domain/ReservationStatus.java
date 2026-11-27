package com.smartparking.domain;

public enum ReservationStatus {
    /** Space is held, vehicle has not arrived yet. */
    ACTIVE,
    /** Vehicle arrived and the reservation became a parking session. */
    CHECKED_IN,
    CANCELLED,
    /** Session finished for a checked-in reservation. */
    COMPLETED,
    /** Start time passed without a check-in. */
    EXPIRED
}
