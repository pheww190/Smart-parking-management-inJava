package com.smartparking.domain;

public enum SpaceStatus {
    /** Free and bookable right now. */
    AVAILABLE,
    /** A vehicle is currently parked here. */
    OCCUPIED,
    /** Held for a reservation that has not checked in yet. */
    RESERVED,
    /** Temporarily unusable (maintenance, blocked, sensor fault). */
    OUT_OF_SERVICE
}
