package com.smartparking.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "parking_space",
        uniqueConstraints = @UniqueConstraint(name = "uk_space_lot_code", columnNames = {"lot_id", "code"}),
        indexes = {
                @Index(name = "idx_space_lot_status", columnList = "lot_id,status"),
                @Index(name = "idx_space_lot_type_status", columnList = "lot_id,type,status")
        })
public class ParkingSpace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lot_id", nullable = false)
    private ParkingLot lot;

    /** Human readable bay label, unique inside a lot, e.g. "A-01". */
    @Column(nullable = false, length = 20)
    private String code;

    private Integer floor = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VehicleType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SpaceStatus status = SpaceStatus.AVAILABLE;

    /** Guards against two concurrent allocations of the same bay. */
    @Version
    private Long version;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ParkingLot getLot() {
        return lot;
    }

    public void setLot(ParkingLot lot) {
        this.lot = lot;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getFloor() {
        return floor;
    }

    public void setFloor(Integer floor) {
        this.floor = floor;
    }

    public VehicleType getType() {
        return type;
    }

    public void setType(VehicleType type) {
        this.type = type;
    }

    public SpaceStatus getStatus() {
        return status;
    }

    public void setStatus(SpaceStatus status) {
        this.status = status;
    }

    public Long getVersion() {
        return version;
    }
}
