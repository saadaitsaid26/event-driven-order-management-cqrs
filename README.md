# Gestion de commandes événementielle — CQRS & Event Sourcing

Projet académique du module **Systèmes Distribués et DevOps** à l'ENSET Mohammedia
(Université Hassan II de Casablanca), encadré par **Pr Mohamed YOUSSFI**.

Le projet met en œuvre un système distribué de gestion de commandes piloté par les
événements, à base de microservices Spring Cloud, Axon Framework / Axon Server, CQRS,
Event Sourcing, Apache Kafka (avec l'analytique Kafka Streams), des modèles de lecture
MySQL, un frontend React et une sécurité Keycloak OAuth2/OIDC.

> Ce README est le seul document versionné dans le dépôt. Le dossier `submission/`
> (analyse, notes d'architecture, sources UML, rapport et captures d'écran) est ignoré
> par Git et conservé localement.

## Vue d'ensemble de l'architecture

Le système est découpé en contextes métier qui possèdent leurs données et communiquent
par commandes, événements de domaine et API publiques. Chaque service métier possède une
partie Commande (agrégats Axon, commandes, état event-sourced) et une partie Requête
(projections MySQL exposées en REST).

```mermaid
flowchart TB
    Browser[SPA React + TypeScript] -->|OIDC / REST| Gateway[Spring Cloud Gateway]
    Gateway --> Customer[Customer-Service]
    Gateway --> Inventory[Inventory-Service]
    Gateway --> Order[Order-Service]
    Gateway --> Analytics[Analytics-Service]

    Customer --> Axon[(Axon Server<br/>event store + bus de commandes)]
    Inventory --> Axon
    Order --> Axon

    Customer --> CustomerDb[(customer_db)]
    Inventory --> InventoryDb[(inventory_db)]
    Order --> OrderDb[(order_db)]

    Order -->|événements d'intégration commande| Kafka[(Kafka - KRaft)]
    Kafka -->|fenêtres Kafka Streams de 5 s| Analytics
    Analytics --> AnalyticsDb[(analytics_db)]
    Kafka -->|sink des fenêtres| AnalyticsDb

    Order -.->|commandes ReserveStock / ReleaseStock| Inventory
    Inventory -.->|événements StockReserved / StockReservationFailed| Order

    Eureka[Eureka Discovery] -.-> Gateway
    Config[Config Server] -.-> Customer
    Config -.-> Inventory
    Config -.-> Order
    Config -.-> Analytics
    Config -.-> Gateway
    Keycloak[Keycloak OIDC] -.->|validation JWT| Gateway
    Keycloak -.-> Customer
    Keycloak -.-> Inventory
    Keycloak -.-> Order
    Keycloak -.-> Analytics

    FrontendApi[Gateway /api/**] --- Browser
```

### Décisions principales

| Sujet | Décision |
|---|---|
| Event store | Axon Server, un flux d'événements par agrégat ; MySQL n'est jamais utilisé comme faux event store. |
| Séparation commande/requête | Packages et modèles séparés ; les agrégats ne sont jamais renvoyés par REST. Les contrôleurs de requête lisent uniquement les projections JPA. |
| Cohérence inter-services | Le service commande valide le client et les produits via les API REST publiques, puis une saga Axon réserve le stock dans le service inventaire. Un refus déclenche la compensation et l'abandon de la commande. |
| Intégration Kafka | Un processor de tracking Axon dédié transforme les événements de domaine en événements d'intégration JSON versionnés. La livraison est at-least-once ; les consommateurs sont idempotents. |
| Analytique | Fenêtres tumbling Kafka Streams de 5 secondes, horodatage event-time et période de grâce de 2 secondes. Seul `order.created.v1` est compté, avec déduplication par identifiant de commande. |
| Montants | `BigDecimal`, échelle 2, `HALF_UP` ; devise **EUR**. |
| Suppression d'un client | Désactivation logique (`CustomerDeactivatedEvent`) afin de préserver l'historique des commandes et l'intégrité référentielle. |
| Remise | Pourcentage dans `[0, 100]` appliqué au sous-total de la ligne. |

### Flux de commande de bout en bout

1. L'utilisateur s'authentifie auprès de Keycloak puis appelle la gateway.
2. `Order-Service` valide le client et chaque produit via les API de requête Customer
   et Inventory (jeton Bearer propagé ; aucun accès direct à une base étrangère).
3. `CreateOrderCommand` crée une commande event-sourced et `OrderCreatedEvent` est
   persisté dans Axon Server ; la projection de requête et le pont Kafka le consomment.
4. `ActivateOrderCommand` enregistre une demande d'activation. La saga d'activation
   envoie un `ReserveStockCommand` par ligne. Les agrégats Inventory réservent le stock
   de façon atomique et émettent des événements de succès ou d'échec.
5. En cas de succès complet, la saga confirme l'activation ; au moindre refus, elle
   libère les réservations réussies puis abandonne la commande (compensation).
6. L'activation, la préparation, l'expédition et la livraison correspondent à des
   événements de domaine distincts et à des transitions d'état valides uniquement.
7. Le pont Kafka publie `order.created.v1` et les événements du cycle de vie ; Kafka
   Streams agrège les commandes créées distinctes dans des fenêtres tumbling de
   5 secondes ; `Analytics-Service` persiste et expose les résultats réels.

## Modèle de domaine et de classes

Le diagramme ci-dessous est volontairement une vue d'ensemble compacte. Les commandes,
événements et projections sont détaillés dans les tableaux qui suivent ; les diagrammes
de classes PlantUML complets sont conservés avec le matériel académique local.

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

    CustomerAggregate --> CustomerProjection : événements
    CustomerProjection --> CustomerView : upserts
    CustomerQueryController --> CustomerView : lectures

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

### Commandes et événements de domaine

| Contexte | Commandes | Événements de domaine |
|---|---|---|
| Customer | `CreateCustomerCommand`, `UpdateCustomerCommand`, `DeactivateCustomerCommand` | `CustomerCreatedEvent`, `CustomerUpdatedEvent`, `CustomerDeactivatedEvent` |
| Inventory | `CreateCategoryCommand`, `UpdateCategoryCommand`, `CreateProductCommand`, `UpdateProductCommand`, `AdjustStockCommand`, `ChangeProductStatusCommand`, `ReserveStockCommand`, `ReleaseStockCommand` | `CategoryCreatedEvent`, `CategoryUpdatedEvent`, `ProductCreatedEvent`, `ProductUpdatedEvent`, `StockAdjustedEvent`, `ProductStatusChangedEvent`, `StockReservedEvent`, `StockReservationFailedEvent`, `StockReleasedEvent` |
| Order | `CreateOrderCommand`, `ActivateOrderCommand`, `ConfirmOrderActivationCommand`, `AbandonOrderCommand`, `StartPreparationCommand`, `ShipOrderCommand`, `DeliverOrderCommand` | `OrderCreatedEvent`, `OrderActivationRequestedEvent`, `OrderActivatedEvent`, `OrderAbandonedEvent`, `OrderInPreparationEvent`, `OrderShippedEvent`, `OrderDeliveredEvent` |

## Infrastructure événementielle (Axon Server et Kafka)

`infrastructure/compose.infra.yaml` déploie le socle événementiel indépendamment des
services métier, ce qui permet de tester l'infrastructure avant même la création du
premier agrégat. Les deux composants utilisent des images figées, des volumes nommés
et des health checks conteneur.

| Composant | Image | Accès hôte | Persistance | Health check |
|---|---|---|---|---|
| Axon Server | `axoniq/axonserver:2026.1.8` | Dashboard HTTP `8024`, gRPC `8124` | `order-management-axon-data`, `order-management-axon-events` | `/actuator/health` sur `8024` |
| Kafka (KRaft) | `apache/kafka:3.9.2` | `127.0.0.1:29092` pour les outils hôtes | `order-management-kafka-data` | `kafka-topics.sh --list` |
| Initialisation des topics | `apache/kafka:3.9.2` | aucun | aucun | se termine après création des topics |

Kafka fonctionne en mode KRaft (un seul broker/contrôleur pour le développement local)
et crée les topics d'intégration de façon idempotente :

| Topic | Partitions | Rôle |
|---|---|---|
| `order.events.v1` | 3 | Événements d'intégration versionnés du cycle de vie des commandes, clé `orderId`. |
| `analytics.order-windows.v1` | 1 | Fenêtres analytiques de cinq secondes terminées. |
| `order.events.v1.dlq` | 1 | Topic dead-letter réservé aux événements d'intégration empoisonnés. |

Démarrer et vérifier l'infrastructure :

```bash
docker compose -f infrastructure/compose.infra.yaml up -d --pull missing
docker compose -f infrastructure/compose.infra.yaml ps
curl -fsS http://localhost:8024/actuator/health
docker exec order-kafka /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 --list
```

Sortie attendue pour les topics :

```text
analytics.order-windows.v1
order.events.v1
order.events.v1.dlq
```

Le contexte `default` d'Axon Server est le magasin d'événements de référence ; le
dashboard est disponible sur <http://localhost:8024>. MySQL sert uniquement aux
projections, à l'état des sagas et aux tokens de tracking, jamais à l'event sourcing.

Remarques pour le développement local : Kafka utilise un facteur de réplication de 1
et des listeners en clair. Un déploiement de production doit utiliser plusieurs brokers,
un facteur de réplication de 3, TLS/SASL, le contrôle d'accès et TLS sur Axon Server,
et ne jamais exposer publiquement le port gRPC.

## Socle technologique

| Domaine | Choix |
|---|---|
| Langage | Java 21 |
| Backend | Spring Boot 3.4.13, Spring Cloud 2024.0.3 |
| Event sourcing | Axon Framework 4.13.2 (LTS) + Axon Server 2026.1.8 |
| Messagerie | Apache Kafka 3.9.2 (KRaft) |
| Bases de données | MySQL 8.4 |
| Frontend | React + TypeScript + Vite |
| Sécurité | Keycloak 26.8 avec OAuth2 / OIDC |
| Packaging | Maven multi-module + Docker Compose |

## Prérequis de build

- JDK 21 (la compilation et l'exécution exigent Java 21)
- Maven 3.9+
- Node.js 22+ et npm 11+
- Docker Desktop / Docker Engine avec Compose v2

Vérifier la version de Java utilisée par Maven :

```bash
java -version
mvn -version
```

Maven doit signaler un runtime Java 21.

## Interface React (`frontend/`)

Application SPA React 19 + TypeScript + Vite + Tailwind CSS v4 + **shadcn/ui** (avec
TanStack Query, React Hook Form + Zod, Recharts, Lucide React et `keycloak-js` PKCE).
Toutes les requêtes métier passent par la gateway (`/api/**`).

Démarrer le frontend en local :

```bash
cd frontend
npm ci
npm test
npm run build
npm run dev
```

Accès par défaut en développement : <http://localhost:3000> (proxy `/api` vers `http://localhost:8080`).
