package com.smartparking.config;

import com.smartparking.domain.ParkingLot;
import com.smartparking.domain.ParkingSpace;
import com.smartparking.domain.SpaceStatus;
import com.smartparking.domain.VehicleType;
import com.smartparking.repository.ParkingLotRepository;
import com.smartparking.repository.ParkingSpaceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates one demo lot with a small mixed bay layout so the API and the
 * Swagger UI are usable straight after start-up. Disable with
 * app.seed-demo-data=false.
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final ParkingLotRepository lots;
    private final ParkingSpaceRepository spaces;
    private final boolean enabled;

    public DemoDataSeeder(ParkingLotRepository lots, ParkingSpaceRepository spaces,
                          @Value("${app.seed-demo-data:true}") boolean enabled) {
        this.lots = lots;
        this.spaces = spaces;
        this.enabled = enabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled || lots.count() > 0) {
            return;
        }
        ParkingLot lot = new ParkingLot();
        lot.setName("MG Road Public Parking");
        lot.setAddress("12 MG Road");
        lot.setCity("Bengaluru");
        lot = lots.save(lot);

        List<ParkingSpace> bays = new ArrayList<>();
        bays.addAll(bays(lot, "A-", 10, VehicleType.CAR, 0));
        bays.addAll(bays(lot, "B-", 6, VehicleType.BIKE, 0));
        bays.addAll(bays(lot, "E-", 3, VehicleType.EV, 1));
        spaces.saveAll(bays);
        log.info("Seeded demo lot '{}' with {} bays", lot.getName(), bays.size());
    }

    private List<ParkingSpace> bays(ParkingLot lot, String prefix, int count, VehicleType type, int floor) {
        List<ParkingSpace> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            ParkingSpace space = new ParkingSpace();
            space.setLot(lot);
            space.setCode(prefix + String.format("%02d", i));
            space.setFloor(floor);
            space.setType(type);
            space.setStatus(SpaceStatus.AVAILABLE);
            list.add(space);
        }
        return list;
    }
}
