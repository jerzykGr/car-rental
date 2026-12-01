# Fleet Operations

## Language

**Availability Calendar**:
Read model that lists, for a car type at a branch and a date range, the periods with at least one free car and the start times where an N-day reservation fits.
_Avoid_: calendar, window

**Car History**:
Projection of every Fleet event for one car: its lifecycle, used for vehicle tracking in the Fleet Monitor.
_Avoid_: car log, vehicle tracking stream

**Car Type**:
A category of car a customer reserves, e.g. Sedan, SUV, Van. Stored as data, so a new one needs no code change.
_Avoid_: fleet type, vehicle type

**Fleet**:
The cars of one car type at one branch and the reservations that hold them. Decides whether a reservation fits.
_Avoid_: inventory, schedule, pool

**Fleet Monitor**:
Read model for staff that shows each car's lifecycle status, branch and current position.
_Avoid_: fleet dashboard

**Home Branch**:
The branch a car belongs to and counts toward in the fleet.
_Avoid_: location

**No-Show**:
The customer did not pick up the car by the reservation start plus the grace period (default 2 h). The car is free again; the Prepayment is kept.
_Avoid_: missed pickup

**One-Way Rental**:
A reservation whose return branch differs from the car's home branch. Needs approval and a drop-off fee from the OneWayRentalPolicy port; the CarRelocation port then moves the car back to its home branch.
_Avoid_: drop-off rental

**Rental**:
Starts when the customer picks up a specific car for a reservation; ends when the car is returned.
_Avoid_: hire, rental agreement

**Reservation**:
Holds one car of a car type at a branch from a start date-time (local to the pickup branch) to the same local time N days later, plus relocation time for a one-way rental. No specific car is assigned yet.
_Avoid_: booking

**Transfer**:
Moving a reservation to another Fleet (other branch or car type) when it is changed: the target Fleet accepts it first, then the source Fleet releases it.
_Avoid_: move, rebooking
