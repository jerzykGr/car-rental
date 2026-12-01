# Car Rental

A simulated car rental system. A customer reserves a car of a given car type (Sedan, SUV or Van) at a branch, at a
local date and time, for a given number of days. Each branch has a limited number of cars of each car type.

The bounded contexts and their glossaries are in
[CONTEXT-MAP.md](CONTEXT-MAP.md)

## Modules

Each bounded context is one Gradle module. Each module has `domain` (with `port/inbound` and `port/outbound`),
`infrastructure` (REST controllers, persistence, read models, fake adapters) and `composition` (Spring wiring).

| Module | Contents |
|---|---|
| `platform` | Shared kernel: Money, CustomerId, ReservationId, RuleViolation, NotFound, SerialPerKeyExecutor |
| `fleet` | Fleet Operations: the Fleet aggregate, reservations, rentals, cars, branches and car types |
| `payments` | Payments: the Payment Ledger, Prepayment, Return Charges, refunds |
| `customers` | Customers: registration and login |
| `notifications` | Notifications: messages to customers (fake sender) |
| `application` | The Spring Boot host: configuration and end-to-end tests |

The REST controllers are in `<module>/src/main/java/.../infrastructure/rest`. Each context owns its own API.

`./gradlew check` fails when a module depends on a module that the context map does not allow
(`buildSrc/src/main/groovy/carrental.layering.gradle`). ArchUnit tests check the package rules in each module.

## Run the application

### In IntelliJ

1. Open the project folder and reload the Gradle project. Gradle downloads Java 25 if your computer does not have it.
2. Run `CarRentalApplication` in the `application` module.

### From the command line

```shell
./gradlew :application:bootRun
```

The application listens on port 8181 (`server.port` in `application/src/main/resources/application.yml`).
At startup it opens two branches with cars (Gdańsk: 3 Sedans, 2 SUVs, 2 Vans; Sopot: 2, 1, 1).
The staff login is `staff` / `staff`. Customers register with `POST /customers`.

### Tests

| Test | What it proves |
|---|---|
| `FleetTest` | A reservation for a car type at a date and time for N days; rejection when every car is held; three car types with separate limits; cancel, early return and No-Show free the car; At Risk when a car leaves service or a rental is overdue; replaying the events rebuilds the Fleet |
| `RentalRulesTest` | A day across a daylight-saving change; limits on the start and the number of days |
| `PaymentLedgerTest` | Refunds match the charges; a declined Prepayment cancels the reservation; an event delivered twice is recognised |
| `ConcurrentReservationsTest` | 200 parallel requests on virtual threads place exactly as many reservations as there are cars |
| `ReservationApiTest` | The REST flow end to end, including a declined Prepayment |
| `*ModuleBoundaryTest` | The domain does not depend on infrastructure or composition; no package cycles; ports are interfaces |

Run them with `./gradlew test`.

## Demo scenarios

The `http/` folder has demo scenarios for the IntelliJ HTTP Client. Each request has a test, so IntelliJ shows a green
mark when the step is correct. Each scenario opens a new branch, so you can run it again without a restart.

1. Start the application.
2. Open a `.http` file and select the `local` environment.
3. Click "Run all requests in file", or click the run icon at one request.

| File | What it shows |
|---|---|
| `01-catalog-and-availability.http` | The three car types. The Fleet Monitor shows the limited cars at each branch. The Availability Calendar shows when an SUV is free. |
| `02-reserve-pick-up-and-return.http` | A reservation that starts in the current minute. Payments charges the Prepayment (282.00). Staff hand the car over and take it back with 10 % less fuel. Payments charges the Return Charges (297.00 in total). The Car History shows each step. |
| `03-limited-fleet.http` | A branch with one SUV. A second customer asks for the same days and gets 409. The same customer can reserve the SUV from the time it comes back. The Van stays free, because each car type has its own limit. |
| `04-change-and-cancel.http` | A prepaid 2-day reservation (98.00) changes to 4 days (196.00) and is then cancelled. Payments refunds 196.00. |
| `05-car-out-of-service.http` | Two SUVs and two reservations for the same days. One car goes out of service, so the reservation placed last goes At Risk. When the car is back in service, the risk is cleared. |

Notes:

- Scenario 02 starts the reservation in the current minute, so staff can hand the car over at once. If you send the
  request exactly when the minute changes, the start is in the past and the request fails. Send it again.
- No-Show and overdue rentals need real time to pass (the grace period is 2 hours). The unit tests show them.

You can also run all scenarios from the command line with the HTTP Client CLI in Docker:

```shell
docker run --rm -e TZ=Europe/Warsaw -v "$PWD/http":/workdir jetbrains/intellij-http-client \
  --env-file http-client.env.json --env local -D \
  01-catalog-and-availability.http 02-reserve-pick-up-and-return.http 03-limited-fleet.http \
  04-change-and-cancel.http 05-car-out-of-service.http
```

`-D` sends `localhost` requests to the host computer. `TZ` must be the branch time zone: the scripts compute local
start times from the clock of the computer that sends the requests.