# Payments

## Language

**Payment Ledger**:
All charges and refunds of one reservation: Prepayment, change differences, refunds and Return Charges.
_Avoid_: payment, billing

**Prepayment**:
Optional amount the customer pays when placing a reservation; priced by the PricingPolicy port and charged through the PaymentGateway port.
_Avoid_: pre-paid fee, deposit

**Reservation Payments**:
Read model per reservation: charges, refunds and the amount still due. Customers see their own; staff see what to collect at pickup.
_Avoid_: outstanding charges, payment history

**Return Charges**:
The amount charged at return. Payments computes it: the rental price minus what the Payment Ledger already holds, plus the extras (late return, fuel, mileage, damage unless covered, drop-off fee) priced through the ReturnChargesPolicy port and carried on Car Returned.
_Avoid_: extra fees, penalty, final bill
