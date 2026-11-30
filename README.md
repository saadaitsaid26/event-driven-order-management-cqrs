# Event-Driven Order Management — CQRS & Event Sourcing

Academic project for the **Systèmes Distribués et DevOps** module at ENSET Mohammedia
(Université Hassan II de Casablanca), supervised by **Pr Mohamed YOUSSFI**.

The project implements an event-driven distributed order-management system using
Spring Cloud microservices, Axon Framework / Axon Server, CQRS, Event Sourcing,
Apache Kafka (including Kafka Streams analytics), MySQL read models, a React
frontend and Keycloak OAuth2/OIDC security.

> This README is the only documentation file versioned in the repository. The
> complete academic material (analysis, architecture notes, UML sources, report,
> screenshots) is generated locally under the Git-ignored `submission/` folder.

## Architecture overview

The system is split into bounded contexts that own their data and communicate
through commands, domain events and public APIs. Every business service has a
command side (Axon aggregates, commands, event-sourced state) and a query side
(MySQL projections exposed as REST APIs).

```mermaid
flowchart TB
    Browser[React + TypeScript SPA] -->|OIDC / REST| Gateway[Spring Cloud Gateway]
    Gateway --> Customer[Customer-Service]
    Gateway --> Inventory[Inventory-Service]
    Gateway --> Order[Order-Service]
    Gateway --> Analytics[Analytics-Service]

    Customer --> Axon[(Axon Server<br/>event store + command bus)]
    Inventory --> Axon
    Order --> Axon

    Customer --> CustomerDb[(customer_db)]
    Inventory --> InventoryDb[(inventory_db)]
    Order --> OrderDb[(order_db)]

    Order -->|order integration events| Kafka[(Kafka - KRaft)]
    Kafka -->|Kafka Streams 5 s windows| Analytics
    Analytics --> AnalyticsDb[(analytics_db)]
    Kafka -->|window sink| AnalyticsDb

    Order -.->|ReserveStock / ReleaseStock<br/>commands| Inventory
    Inventory -.->|StockReserved / StockReservationFailed<br/>events| Order

    Eureka[Eureka Discovery] -.-> Gateway
    Config[Config Server] -.-> Customer
    Config -.-> Inventory
    Config -.-> Order
    Config -.-> Analytics
    Config -.-> Gateway
    Keycloak[Keycloak OIDC] -.->|JWT validation| Gateway
    Keycloak -.-> Customer
    Keycloak -.-> Inventory
    Keycloak -.-> Order
    Keycloak -.-> Analytics

    FrontendApi[Gateway /api/**] --- Browser
```

### Main decisions

| Concern | Decision |
|---|---|
| Event store | Axon Server, one event stream per aggregate; MySQL is never used as a fake event store. |
| Command/query split | Separate packages and models; aggregates are never returned by REST. Query controllers read JPA projections only. |
| Cross-service consistency | The order service validates customer/product references synchronously through public REST APIs, then an Axon saga reserves stock in the inventory service. Rejections trigger compensation and order abandonment. |
| Kafka integration | A dedicated Axon tracking processor maps order domain events to versioned JSON integration events. Delivery is at-least-once; consumers are idempotent. |
| Analytics | Kafka Streams tumbling windows of 5 seconds with event-time timestamps and a 2-second grace period. Only `order.created.v1` is counted, deduplicated by order id. |
| Money | `BigDecimal`, scale 2, `HALF_UP`; currency convention **EUR**. |
| Customer deletion | Logical deactivation (`CustomerDeactivatedEvent`) preserves order history and referential integrity. |
| Discount | Percentage in `[0, 100]` applied to the line subtotal. |

### End-to-end order flow

1. The user authenticates against Keycloak and calls the gateway.
2. `Order-Service` validates the customer and each product through the Customer
   and Inventory query APIs (bearer token propagated; no direct database access).
3. `CreateOrderCommand` creates an event-sourced order and `OrderCreatedEvent`
   is persisted in Axon Server; the query projection and Kafka bridge consume it.
4. `ActivateOrderCommand` records an activation request. The activation saga
   sends one `ReserveStockCommand` per line. Inventory aggregates reserve stock
   atomically and emit success/failure events.
5. On full success the saga confirms activation; on any rejection it releases
   the successful reservations and abandons the order (compensation).
6. Activation, preparation, shipment and delivery are represented by distinct
   domain events and valid state transitions only.
7. The Kafka bridge publishes `order.created.v1` and lifecycle events; Kafka
   Streams aggregates distinct created orders in 5-second tumbling windows;
   `Analytics-Service` persists and serves the real window results.

## Domain and class model

The diagram below is intentionally a compact overview. Commands, events and
projections are detailed in the tables that follow; the full PlantUML class
diagrams are kept with the local academic material.

```mermaid
classDiagram
    direction LR

    class CustomerAggregate {
        +create()
        +update()
        +deactivate()
    }
    class CustomerView
    class CustomerProjection
    class CustomerQueryController

    class CategoryAggregate
    class ProductAggregate {
        +create()
        +adjustStock()
        +changeStatus()
        +reserveStock()
        +releaseStock()
    }
    class ProductStatus {
        <<enumeration>>
        AVAILABLE
        OUT_OF_STOCK
        IN_PRODUCTION
        DISCONTINUED
    }
    class ProductView
    class InventoryProjection
    class InventoryQueryController

    class OrderAggregate {
        +create()
        +requestActivation()
        +activate()
        +abandon()
        +prepare()
        +ship()
        +deliver()
    }
    class OrderLine
    class OrderStatus {
        <<enumeration>>
        CREATED
        ACTIVATED
        ABANDONED
        IN_PREPARATION
        SHIPPED
        DELIVERED
    }
    class OrderActivationSaga
    class OrderSummaryView
    class OrderProjection
    class OrderQueryController

    class OrderKafkaPublisher
    class OrderIntegrationEvent
    class OrderAnalyticsTopology
    class OrderWindowView
    class AnalyticsQueryController

    CustomerAggregate --> CustomerProjection : events
    CustomerProjection --> CustomerView : upserts
    CustomerQueryController --> CustomerView : reads

    CategoryAggregate --> InventoryProjection
    ProductAggregate --> InventoryProjection
    InventoryProjection --> ProductView
    InventoryQueryController --> ProductView
    ProductAggregate --> ProductStatus

    OrderAggregate *-- OrderLine
    OrderAggregate --> OrderStatus
    OrderAggregate --> OrderProjection
    OrderProjection --> OrderSummaryView
    OrderQueryController --> OrderSummaryView
    OrderActivationSaga ..> ProductAggregate : ReserveStock / ReleaseStock
    ProductAggregate ..> OrderActivationSaga : StockReserved / Failed
    OrderAggregate --> OrderKafkaPublisher
    OrderKafkaPublisher --> OrderIntegrationEvent
    OrderIntegrationEvent --> OrderAnalyticsTopology : Kafka
    OrderAnalyticsTopology --> OrderWindowView
    AnalyticsQueryController --> OrderWindowView
```

### Commands and domain events

| Context | Commands | Domain events |
|---|---|---|
| Customer | `CreateCustomerCommand`, `UpdateCustomerCommand`, `DeactivateCustomerCommand` | `CustomerCreatedEvent`, `CustomerUpdatedEvent`, `CustomerDeactivatedEvent` |
| Inventory | `CreateCategoryCommand`, `UpdateCategoryCommand`, `CreateProductCommand`, `UpdateProductCommand`, `AdjustStockCommand`, `ChangeProductStatusCommand`, `ReserveStockCommand`, `ReleaseStockCommand` | `CategoryCreatedEvent`, `CategoryUpdatedEvent`, `ProductCreatedEvent`, `ProductUpdatedEvent`, `StockAdjustedEvent`, `ProductStatusChangedEvent`, `StockReservedEvent`, `StockReservationFailedEvent`, `StockReleasedEvent` |
| Order | `CreateOrderCommand`, `ActivateOrderCommand`, `ConfirmOrderActivationCommand`, `AbandonOrderCommand`, `StartPreparationCommand`, `ShipOrderCommand`, `DeliverOrderCommand` | `OrderCreatedEvent`, `OrderActivationRequestedEvent`, `OrderActivatedEvent`, `OrderAbandonedEvent`, `OrderInPreparationEvent`, `OrderShippedEvent`, `OrderDeliveredEvent` |

## Technology baseline

| Area | Choice |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 3.4.13, Spring Cloud 2024.0.3 |
| Event sourcing | Axon Framework 4.13.2 (LTS) + Axon Server 2026.1.8 |
| Messaging | Apache Kafka 3.9.2 (KRaft) |
| Databases | MySQL 8.4 |
| Frontend | React + TypeScript + Vite |
| Security | Keycloak 26.8 with OAuth2 / OIDC |
| Packaging | Maven multi-module + Docker Compose |

## Build prerequisites

- JDK 21 (the build and runtime require Java 21)
- Maven 3.9+
- Node.js 22+ and npm 11+
- Docker Desktop / Docker Engine with Compose v2

Verify the Java version used by Maven:

```bash
java -version
mvn -version
```

Maven must report a Java 21 runtime.
