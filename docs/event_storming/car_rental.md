# Car Rental: Event Storming session

Glossary: [CONTEXT-MAP.md](../../CONTEXT-MAP.md). C4 model: [car-rental.dsl](../architecture/car-rental.dsl).

## North star

A customer finds a free window in the Availability Calendar for a car type at a branch, places a reservation for N days from a start date-time (optionally with a Prepayment), picks the car up and returns it; the customer can change, transfer or cancel the reservation. The number of cars of each type at each branch is limited.

## Out of scope

- Real payment provider and pricing engine adapters (ports with fake adapters only)
- Real adapters for insurance, damage/fuel/mileage charges, notifications, GPS and one-way relocation (ports with fake adapters only)
- Databases other than H2; web UI; SSO/OAuth

## Rules

| Rule | Decision |
|---|---|
| Reservation period | Start in the pickup branch's local time; end at the same local time N days later. Start not in the past, at most 365 days ahead; N from 1 to 30. |
| Availability | At every instant, reservations of a car type at a branch never outnumber its cars in service, except reservations marked At Risk. |
| Concurrency | All writes to one Fleet (branch + car type) run under its lock; two requests for the last car: exactly one is placed. |
| One-way rental | Return branch chosen when placing; OneWayRentalPolicy approves and prices a drop-off fee; the hold lasts until the end plus relocation time. |
| Prepayment | Optional; the reservation is placed under the lock, the charge runs after; a declined charge cancels the reservation. |
| Change / cancel | Only before the start and before pickup. A change is priced again; the difference is charged or refunded. Cancel refunds every successful charge. |
| No-show | Start + grace (2 h) without pickup; the car is free again; the Prepayment is kept. |
| Pickup | Only from the start; staff pick any parked, in-service car of the Fleet. Early arrival: change the start first. |
| Overdue | At the end without return: Rental Overdue; the car counts as busy until now + 24 h; reservations that no longer fit go At Risk. |
| Return | Car Returned carries mileage, fuel, damage and priced extras; the hold ends at the actual return; Payments charges the rental price minus what the ledger holds plus extras. |
| Fleet shrinks / grows | The most recently placed reservations that no longer fit go At Risk; when the fleet grows, they are cleared. Staff resolve At Risk by changing, transferring or cancelling. |
| Insurance cover | Waives the damage part of Return Charges. |

## Model

- **Fleet** (core, concurrency): aggregate **Fleet** per branch + car type, event-sourced, holding Reservation and Car entities. Policies: Home Branch (relocate a car returned elsewhere), Transfer (release a transferred reservation in its source Fleet). Read models: Availability Calendar, My Reservations, Pickups and Returns, At-Risk Reservations, Fleet Monitor, Car History.
- **Payments** (supporting, state change): aggregate **Payment Ledger** per reservation. Payment Policy owns the money rules. Read model: Reservation Payments.
- **Customers** (generic, CRUD): registration and HTTP Basic login; roles CUSTOMER and STAFF.
- **Notifications** (generic, integration): sends messages for events customers care about.

Dependencies run one way: Payments → Fleet Operations; Customers is upstream of both; Notifications is downstream of both.