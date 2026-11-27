# Smart Parking Management System

A REST backend for a city parking operator: it knows which bays are free, records every
vehicle entry and exit, bills the parking time, holds bays for reservations, and reports
how well each lot is used.

Built for **SDG 11 - Sustainable Cities and Communities**: less time circling for parking
means less congestion and lower emissions, and utilisation data shows operators where
capacity is actually needed.

**Stack:** Java 17 - Spring Boot 3.3 - Spring Data JPA - H2 (default) or MySQL - Bean Validation -
springdoc OpenAPI - JUnit 5 + MockMvc

---

## What it does

- **Lots and bays** - a lot has a tariff per vehicle type (car, bike, EV) and a free grace period;
  bays are labelled (A-01, B-03) and typed.
- **Entry / exit** - a check-in allocates the next free bay of the right type, a check-out computes
  the fee and frees the bay.
- **Reservations** - a bay is held for a time window, turned into a session on arrival, and released
  automatically if the vehicle never shows up.
- **Live availability** - totals and per-type breakdown for any lot, in one call.
- **Reports** - sessions, revenue, average parking time, peak hour and the busiest bays for a date range.
- **Operational control** - take a bay out of service for maintenance and bring it back.

## Quick start

You only need **JDK 17 or newer**. Maven comes with the project through the Maven Wrapper,
so nothing else has to be installed.

```bash
git clone https://github.com/pheww190/Smart-parking-management-inJava.git
cd Smart-parking-management-inJava
```

macOS / Linux:

```bash
./mvnw spring-boot:run
```

Windows (PowerShell or cmd):

```powershell
.\mvnw.cmd spring-boot:run
```

Check Java first with `java -version`. If it is missing, install Temurin 17:
`winget install EclipseAdoptium.Temurin.17.JDK` on Windows, `brew install openjdk@17` on macOS.
An installed Maven works too: `mvn spring-boot:run`.

The app starts on <http://localhost:8080> with an in-memory H2 database and one demo lot
(`MG Road Public Parking`, 19 bays). Nothing to install.

| What | Where |
| --- | --- |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| H2 console | <http://localhost:8080/h2-console> (JDBC URL `jdbc:h2:mem:parkingdb`, user `sa`, empty password) |
| Health | <http://localhost:8080/actuator/health> |

## A complete flow with curl

```bash
# 1. Create a lot: Rs 20/hour for cars, 15 free minutes
curl -s -X POST http://localhost:8080/api/v1/lots \
  -H 'Content-Type: application/json' \
  -d '{"name":"MG Road Public Parking","address":"12 MG Road","city":"Bengaluru",
       "carHourlyRate":20,"bikeHourlyRate":10,"evHourlyRate":30,"graceMinutes":15}'

# 2. Add 10 car bays, 6 bike bays and 3 EV bays
curl -s -X POST http://localhost:8080/api/v1/lots/1/spaces/bulk \
  -H 'Content-Type: application/json' -d '{"type":"CAR","count":10,"floor":0}'
curl -s -X POST http://localhost:8080/api/v1/lots/1/spaces/bulk \
  -H 'Content-Type: application/json' -d '{"type":"BIKE","count":6,"floor":0}'
curl -s -X POST http://localhost:8080/api/v1/lots/1/spaces/bulk \
  -H 'Content-Type: application/json' -d '{"type":"EV","count":3,"floor":1}'

# 3. A car arrives - the next free bay is allocated
curl -s -X POST http://localhost:8080/api/v1/sessions/entry \
  -H 'Content-Type: application/json' \
  -d '{"licensePlate":"KA01AB1234","vehicleType":"CAR","lotId":1}'

# 4. How full is the lot right now?
curl -s http://localhost:8080/api/v1/lots/1/availability

# 5. The car leaves - the fee is calculated and the bay freed
curl -s -X POST http://localhost:8080/api/v1/sessions/1/exit

# 6. Utilisation for today
curl -s 'http://localhost:8080/api/v1/reports/utilization?lotId=1&from=2026-11-20T00:00:00&to=2026-11-21T00:00:00'
```

## API

### Lots
| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/v1/lots` | Create a lot with its tariff |
| GET | `/api/v1/lots` | List lots |
| GET | `/api/v1/lots/{lotId}` | One lot |
| GET | `/api/v1/lots/{lotId}/availability` | Live availability, overall and per type |

### Bays
| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/v1/lots/{lotId}/spaces` | Add one bay |
| POST | `/api/v1/lots/{lotId}/spaces/bulk` | Create n bays with generated codes |
| GET | `/api/v1/lots/{lotId}/spaces?status=&type=` | List bays, filterable |
| PATCH | `/api/v1/spaces/{spaceId}/status` | Take a bay out of service or restore it |

### Sessions
| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/v1/sessions/entry` | Check a vehicle in |
| POST | `/api/v1/sessions/{id}/exit?exitTime=` | Check out, compute the fee |
| GET | `/api/v1/sessions/{id}` | One session |
| GET | `/api/v1/sessions/active?lotId=` | Vehicles currently parked |

### Reservations
| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/v1/reservations` | Hold a bay for a window (max 24 h) |
| POST | `/api/v1/reservations/{id}/check-in` | Arrival: reservation becomes a session |
| POST | `/api/v1/reservations/{id}/cancel` | Cancel and release the bay |
| GET | `/api/v1/reservations?lotId=&status=` | List reservations |

### Reports
| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/v1/reports/utilization?lotId=&from=&to=` | Sessions, revenue, average duration, peak hour, busiest bays |

## Fee rules

1. The first `graceMinutes` of a stay are free (default 15).
2. After that, every **started hour** is billed at the lot rate for that vehicle type.
3. A stay of 2 h 30 min with a 15-minute grace bills 135 minutes = 3 hours.

`exitTime` can be supplied on check-out for back-dated corrections and for tests; it defaults to now.

## Design notes

- **No double allocation.** Bay allocation runs a `PESSIMISTIC_WRITE` query over free bays of the
  requested type, so two simultaneous check-ins can never receive the same bay. Bays also carry a
  `@Version` column as a second guard.
- **One active session per vehicle.** Enforced in the service layer, not just in the UI, so the API
  cannot put the same plate in two bays.
- **State lives in enums.** `SpaceStatus` (AVAILABLE, OCCUPIED, RESERVED, OUT_OF_SERVICE) and
  `SessionStatus` make the lifecycle explicit and testable.
- **Reservations expire.** A scheduled job releases bays held for a vehicle that never arrived
  (30 minutes past the start time, checked every 5 minutes).
- **Errors are typed.** 404 not found, 409 state conflict, 422 broken business rule, 400 validation,
  each with a consistent JSON body (`ErrorResponse`).
- **Money is `BigDecimal`**, scaled to 2 decimals with `HALF_UP` rounding.

## Configuration

`src/main/resources/application.yml`

```yaml
app:
  seed-demo-data: true     # creates a demo lot on first start
  currency: INR
```

MySQL instead of H2:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql
# DB_USERNAME / DB_PASSWORD environment variables, database smart_parking is created if missing
```

## Tests

```bash
./mvnw test          # Windows: .\\mvnw.cmd test
```

- `BillingServiceTest` - grace period, per-started-hour rounding, invalid time windows.
- `ParkingApiIntegrationTest` - end-to-end through the HTTP layer: allocation, fee calculation,
  duplicate check-in, full lot, reservation check-in and cancellation, utilisation report,
  validation errors and taking a bay out of service.

## Project layout

```
src/main/java/com/smartparking
├── domain/        entities and enums (ParkingLot, ParkingSpace, Vehicle, ParkingSession, Reservation)
├── repository/    Spring Data JPA repositories, including the locking allocation query
├── service/       business rules: lots, bays, sessions, reservations, billing, reports
├── web/           REST controllers, DTOs, global exception handler
└── config/        OpenAPI metadata, demo data seeder
```

## Roadmap

- Authentication and role separation (operator vs driver)
- Payments integration for fee settlement
- Sensor/IoT ingestion for automatic occupancy detection
- Monthly passes and dynamic pricing by occupancy
- Dashboard UI on top of the report endpoints

## License

MIT - see [LICENSE](LICENSE).
