package com.smartparking.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "app.seed-demo-data=false")
@AutoConfigureMockMvc
@Transactional
class ParkingApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void entryAllocatesABayAndExitChargesTheTariff() throws Exception {
        long lotId = createLot("Test Lot A", 20);
        addBulk(lotId, "CAR", 2);

        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("licensePlate", "ka01ab1234");
        entry.put("vehicleType", "CAR");
        entry.put("lotId", lotId);

        JsonNode session = post("/api/v1/sessions/entry", entry, 201);
        assertEquals("A-01", session.get("spaceCode").asText());
        assertEquals("ACTIVE", session.get("status").asText());

        JsonNode availability = get("/api/v1/lots/" + lotId + "/availability");
        assertEquals(1, availability.get("available").asLong());
        assertEquals(1, availability.get("occupied").asLong());

        String exitAt = session.get("entryTime").asText();
        LocalDateTime exitTime = LocalDateTime.parse(exitAt).plusMinutes(150);
        JsonNode closed = post("/api/v1/sessions/" + session.get("id").asLong()
                + "/exit?exitTime=" + exitTime, null, 200);

        assertEquals("COMPLETED", closed.get("status").asText());
        assertEquals(0, new BigDecimal("60.00").compareTo(closed.get("fee").decimalValue()));
        assertEquals(135, closed.get("billedMinutes").asInt());

        JsonNode after = get("/api/v1/lots/" + lotId + "/availability");
        assertEquals(2, after.get("available").asLong());
        assertEquals(0, after.get("occupied").asLong());
    }

    @Test
    void aVehicleCannotBeParkedTwice() throws Exception {
        long lotId = createLot("Test Lot B", 20);
        addBulk(lotId, "CAR", 2);

        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("licensePlate", "KA02XY9999");
        entry.put("lotId", lotId);

        post("/api/v1/sessions/entry", entry, 201);
        JsonNode error = post("/api/v1/sessions/entry", entry, 409);

        assertTrue(error.get("message").asText().contains("already parked"));
    }

    @Test
    void fullLotRejectsAnotherCar() throws Exception {
        long lotId = createLot("Test Lot C", 20);
        addBulk(lotId, "CAR", 1);

        Map<String, Object> first = new LinkedHashMap<>();
        first.put("licensePlate", "KA03AA0001");
        first.put("lotId", lotId);
        post("/api/v1/sessions/entry", first, 201);

        Map<String, Object> second = new LinkedHashMap<>();
        second.put("licensePlate", "KA03AA0002");
        second.put("lotId", lotId);
        JsonNode error = post("/api/v1/sessions/entry", second, 409);

        assertTrue(error.get("message").asText().contains("No free CAR space"));
    }

    @Test
    void reservationHoldsABayAndCheckInStartsTheSession() throws Exception {
        long lotId = createLot("Test Lot D", 20);
        addBulk(lotId, "CAR", 1);

        LocalDateTime start = LocalDateTime.now().plusHours(1).withSecond(0).withNano(0);
        Map<String, Object> reservation = new LinkedHashMap<>();
        reservation.put("licensePlate", "KA04RS1111");
        reservation.put("vehicleType", "CAR");
        reservation.put("lotId", lotId);
        reservation.put("startTime", start.toString());
        reservation.put("endTime", start.plusHours(2).toString());

        JsonNode created = post("/api/v1/reservations", reservation, 201);
        assertEquals("ACTIVE", created.get("status").asText());
        assertEquals("A-01", created.get("spaceCode").asText());

        JsonNode availability = get("/api/v1/lots/" + lotId + "/availability");
        assertEquals(1, availability.get("reserved").asLong());
        assertEquals(0, availability.get("available").asLong());

        JsonNode checkedIn = post("/api/v1/reservations/" + created.get("id").asLong() + "/check-in", null, 200);
        assertEquals("CHECKED_IN", checkedIn.get("status").asText());
        assertFalse(checkedIn.get("sessionId").isNull());

        JsonNode active = get("/api/v1/sessions/active?lotId=" + lotId);
        assertEquals(1, active.size());
        assertEquals("KA04RS1111", active.get(0).get("licensePlate").asText());
    }

    @Test
    void cancellingAReservationReleasesTheBay() throws Exception {
        long lotId = createLot("Test Lot E", 20);
        addBulk(lotId, "BIKE", 1);

        LocalDateTime start = LocalDateTime.now().plusHours(2).withSecond(0).withNano(0);
        Map<String, Object> reservation = new LinkedHashMap<>();
        reservation.put("licensePlate", "KA05BK2222");
        reservation.put("vehicleType", "BIKE");
        reservation.put("lotId", lotId);
        reservation.put("startTime", start.toString());
        reservation.put("endTime", start.plusHours(1).toString());

        JsonNode created = post("/api/v1/reservations", reservation, 201);
        JsonNode cancelled = post("/api/v1/reservations/" + created.get("id").asLong() + "/cancel", null, 200);

        assertEquals("CANCELLED", cancelled.get("status").asText());
        JsonNode availability = get("/api/v1/lots/" + lotId + "/availability");
        assertEquals(1, availability.get("available").asLong());
    }

    @Test
    void utilizationReportSummarisesTheDay() throws Exception {
        long lotId = createLot("Test Lot F", 20);
        addBulk(lotId, "CAR", 2);

        LocalDateTime entryTime = LocalDateTime.of(2026, 11, 20, 10, 0);
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("licensePlate", "KA06RP3333");
        entry.put("lotId", lotId);
        entry.put("entryTime", entryTime.toString());

        JsonNode session = post("/api/v1/sessions/entry", entry, 201);
        post("/api/v1/sessions/" + session.get("id").asLong()
                + "/exit?exitTime=" + entryTime.plusMinutes(150), null, 200);

        JsonNode report = get("/api/v1/reports/utilization?lotId=" + lotId
                + "&from=2026-11-20T00:00:00&to=2026-11-21T00:00:00");

        assertEquals(1, report.get("sessions").asLong());
        assertEquals(1, report.get("completedSessions").asLong());
        assertEquals(0, new BigDecimal("60.00").compareTo(report.get("revenue").decimalValue()));
        assertEquals(10, report.get("peakHour").asInt());
        assertEquals(150.0, report.get("averageParkingMinutes").asDouble(), 0.01);
        assertEquals(1, report.get("busiestSpaces").get(0).get("sessions").asLong());
    }

    @Test
    void invalidRequestReturnsFieldErrors() throws Exception {
        Map<String, Object> bad = new LinkedHashMap<>();
        bad.put("name", " ");
        bad.put("carHourlyRate", -5);

        JsonNode error = post("/api/v1/lots", bad, 400);

        assertEquals(400, error.get("status").asInt());
        assertNotNull(error.get("fieldErrors"));
        assertTrue(error.get("fieldErrors").has("name"));
    }

    @Test
    void spaceCanBeTakenOutOfService() throws Exception {
        long lotId = createLot("Test Lot G", 20);
        addBulk(lotId, "EV", 1);

        JsonNode bays = get("/api/v1/lots/" + lotId + "/spaces");
        long spaceId = bays.get(0).get("id").asLong();

        Map<String, Object> patch = new LinkedHashMap<>();
        patch.put("status", "OUT_OF_SERVICE");

        MvcResult result = mvc.perform(MockMvcRequestBuilders.patch("/api/v1/spaces/" + spaceId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(patch))).andReturn();

        assertEquals(200, result.getResponse().getStatus(), result.getResponse().getContentAsString());
        JsonNode body = mapper.readTree(result.getResponse().getContentAsString());
        assertEquals("OUT_OF_SERVICE", body.get("status").asText());
    }

    // ---- helpers ----

    private long createLot(String name, double carRate) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("address", "12 MG Road");
        body.put("city", "Bengaluru");
        body.put("carHourlyRate", carRate);
        body.put("bikeHourlyRate", 10);
        body.put("evHourlyRate", 30);
        body.put("graceMinutes", 15);
        return post("/api/v1/lots", body, 201).get("id").asLong();
    }

    private void addBulk(long lotId, String type, int count) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type);
        body.put("count", count);
        body.put("floor", 0);
        post("/api/v1/lots/" + lotId + "/spaces/bulk", body, 201);
    }

    private JsonNode post(String url, Object body, int expectedStatus) throws Exception {
        var builder = MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            builder = builder.content(mapper.writeValueAsString(body));
        }
        MvcResult result = mvc.perform(builder).andReturn();
        String content = result.getResponse().getContentAsString();
        assertEquals(expectedStatus, result.getResponse().getStatus(), content);
        return content.isBlank() ? mapper.createObjectNode() : mapper.readTree(content);
    }

    private JsonNode get(String url) throws Exception {
        MvcResult result = mvc.perform(MockMvcRequestBuilders.get(url)).andReturn();
        String content = result.getResponse().getContentAsString();
        assertEquals(200, result.getResponse().getStatus(), content);
        return mapper.readTree(content);
    }
}
