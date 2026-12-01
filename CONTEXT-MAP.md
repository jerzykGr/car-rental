# Context Map

## Contexts

- [Fleet Operations](./fleet/CONTEXT.md) (core)
- [Payments](./payments/CONTEXT.md) (supporting)
- [Customers](./customers/CONTEXT.md) (generic)
- [Notifications](./notifications/CONTEXT.md) (generic)

## Relationships

Each arrow points from the upstream context to the downstream context.

```mermaid
flowchart LR
  classDef core fill:#E8F4E8,stroke:#82b366,stroke-width:2px,color:#14301a
  classDef supporting fill:#FFF4E0,stroke:#d6a243,stroke-width:2px,color:#3d2b06
  classDef generic fill:#EEF1F6,stroke:#7b8ba3,stroke-width:2px,color:#1d2633
  classDef kernel fill:#ffffff,stroke:#999999,stroke-dasharray:4 3,color:#333333

  customers["<b>Customers</b><br/>generic"]:::generic
  fleet["<b>Fleet Operations</b><br/>core · Fleet aggregate"]:::core
  payments["<b>Payments</b><br/>supporting · Payment Ledger aggregate"]:::supporting
  notifications["<b>Notifications</b><br/>generic"]:::generic
  platform["<b>Platform</b><br/>shared kernel, used by every context"]:::kernel

  customers -->|conformist| fleet
  customers -->|conformist| payments
  fleet -->|customer supplier| payments
  customers -->|conformist| notifications
  fleet -->|conformist| notifications
  payments -->|conformist| notifications
```

- **Fleet Operations → Payments**: customer supplier
- **Customers → Fleet Operations**: conformist
- **Customers → Payments**: conformist
- **Fleet Operations → Notifications**: conformist
- **Payments → Notifications**: conformist
- **Customers → Notifications**: conformist

## Modules

Each context is one Gradle module at the repository root, split into `domain` (with `port/inbound` and `port/outbound`), `infrastructure` and `composition`. Commands go through inbound ports; queries read the read models in `infrastructure` directly. Module dependencies follow the relationships above; `checkModuleLayering` (`buildSrc/src/main/groovy/carrental.layering.gradle`) fails the build otherwise.

- **Platform** (`platform`): the shared kernel (Money, CustomerId, ReservationId, RuleViolation, NotFound) and SerialPerKeyExecutor, used by every context.
- **Host** (`application`): the Spring Boot application, its configuration and the end-to-end tests.
