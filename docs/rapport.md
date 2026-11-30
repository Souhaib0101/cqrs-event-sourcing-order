# Rapport — Gestion distribuée des commandes

**Sohaib Montaki — ENSET, Université Hassan II de Casablanca**

**Examen de systèmes distribués**

## 1. Présentation

L’application permet de gérer les clients, le catalogue et les commandes. Elle utilise **CQRS** pour séparer les écritures des lectures et **Event Sourcing** pour conserver les changements sous forme d’événements dans Axon Server. Les vues de lecture sont stockées dans MySQL.

| Service | Rôle |
|---|---|
| Clients | Créer, modifier et consulter les coordonnées des clients. |
| Catalogue | Créer des catégories, gérer les produits, leurs prix et leur stock. |
| Commandes | Créer des commandes, consulter leurs lignes et changer leur statut. |
| `analytics-service` | Calculer le nombre et le total des commandes créées par fenêtre de 5 secondes. |

## 2. Architecture

```mermaid
flowchart LR
    UI[React] <-->|Connexion OIDC| KC[Keycloak]
    UI -->|JWT| GW[Spring Cloud Gateway]
    GW --> CMD[Services Command]
    GW --> QUERY[Services Query]
    GW -.-> E[Eureka]
    C[Config Server] -.-> CMD
    C -.-> QUERY
    CMD --> AX[(Axon Server)]
    AX --> QUERY
    QUERY --> DB[(MySQL)]
    AX -->|OrderCreatedEvent| K[(Kafka)]
    K --> S[Kafka Streams]
    GW --> S
```

Le module `domain-service` contient les trois domaines métier. Docker Compose lance six instances de ce module : une instance **Command** et une instance **Query** par domaine. Une commande valide génère un événement dans Axon Server. Un gestionnaire lit ensuite cet événement et met à jour la projection MySQL via `JdbcTemplate`. L’écriture renvoie `202 Accepted` ; la lecture peut prendre un court instant à refléter la modification.

Eureka permet de localiser les services, et Config Server fournit leur configuration commune. Keycloak délivre le JWT utilisé par React et vérifié par la Gateway et les API.

## 3. Diagramme de classes

```mermaid
classDiagram
    class Customer {
        id
        name
        address
        email
        phone
    }
    class Category {
        id
        name
        description
    }
    class Product {
        id
        name
        price
        stock
        status
    }
    class Order {
        id
        orderedAt
        deliveryDate
        deliveryAddress
        status
        total
    }
    class OrderLine {
        id
        quantity
        unitPrice
        discount
        total
    }
    Customer "1" <-- "0..*" Order : customerId
    Category "1" <-- "0..*" Product
    Order "1" *-- "1..20" OrderLine
    Product "1" <-- "0..*" OrderLine : productId
```

## 4. Scénario de commande

1. L’utilisateur crée un client, une catégorie et un produit disponible.
2. À la création de la commande, le service vérifie les références et le stock, puis conserve le prix du catalogue sur chaque ligne. Par exemple, trois unités à `19,99 MAD` avec `10 %` de remise donnent `53,97 MAD`.
3. La commande passe de **Créée** à **Activée**, puis **En préparation**, **Expédiée** et **Livrée**. Elle peut être abandonnée avant la préparation.
4. L’événement de création alimente Kafka. Kafka Streams calcule le nombre et le montant des commandes par fenêtre de cinq secondes, affichés dans l’interface React.

**Limite :** le stock est vérifié, mais la création d’une commande ne le réserve pas et ne le décrémente pas automatiquement.

## 5. Lancement et vérification

Après avoir créé `.env` depuis `.env.example` et renseigné les mots de passe :

```bash
mvn verify
docker compose up -d --build --wait --wait-timeout 300
```

Créer un utilisateur dans le realm `orders` de [Keycloak](http://localhost:8280/admin/), puis ouvrir le [tableau de bord](http://localhost:8088/). Les instructions détaillées sont dans le [README](../README.md).

**Vérification :** 10 tests Maven couvrent les règles métier, la projection des clients et les fenêtres Kafka Streams.
