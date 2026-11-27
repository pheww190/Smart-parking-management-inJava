package com.smartparking.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "parking_lot")
public class ParkingLot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 255)
    private String address;

    @Column(length = 80)
    private String city;

    @Column(name = "car_hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal carHourlyRate = new BigDecimal("20.00");

    @Column(name = "bike_hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal bikeHourlyRate = new BigDecimal("10.00");

    @Column(name = "ev_hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal evHourlyRate = new BigDecimal("30.00");

    @Column(name = "opens_at")
    private LocalTime opensAt = LocalTime.MIDNIGHT;

    @Column(name = "closes_at")
    private LocalTime closesAt = LocalTime.of(23, 59);

    /** Minutes of free parking before billing starts. */
    @Column(name = "grace_minutes", nullable = false)
    private Integer graceMinutes = 15;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public BigDecimal hourlyRateFor(VehicleType type) {
        return switch (type) {
            case CAR -> carHourlyRate;
            case BIKE -> bikeHourlyRate;
            case EV -> evHourlyRate;
        };
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public BigDecimal getCarHourlyRate() {
        return carHourlyRate;
    }

    public void setCarHourlyRate(BigDecimal carHourlyRate) {
        this.carHourlyRate = carHourlyRate;
    }

    public BigDecimal getBikeHourlyRate() {
        return bikeHourlyRate;
    }

    public void setBikeHourlyRate(BigDecimal bikeHourlyRate) {
        this.bikeHourlyRate = bikeHourlyRate;
    }

    public BigDecimal getEvHourlyRate() {
        return evHourlyRate;
    }

    public void setEvHourlyRate(BigDecimal evHourlyRate) {
        this.evHourlyRate = evHourlyRate;
    }

    public LocalTime getOpensAt() {
        return opensAt;
    }

    public void setOpensAt(LocalTime opensAt) {
        this.opensAt = opensAt;
    }

    public LocalTime getClosesAt() {
        return closesAt;
    }

    public void setClosesAt(LocalTime closesAt) {
        this.closesAt = closesAt;
    }

    public Integer getGraceMinutes() {
        return graceMinutes;
    }

    public void setGraceMinutes(Integer graceMinutes) {
        this.graceMinutes = graceMinutes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
