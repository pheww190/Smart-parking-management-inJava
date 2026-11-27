package com.smartparking.domain;

/**
 * Type of vehicle, which is also the type of space it requires.
 * EV vehicles need a charging space; bikes need a two-wheeler bay.
 */
public enum VehicleType {
    CAR,
    BIKE,
    EV
}
