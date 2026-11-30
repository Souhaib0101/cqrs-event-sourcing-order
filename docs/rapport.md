# Rapport — Système distribué de gestion des commandes

**ENSET — Université Hassan II de Casablanca**

**Examen de systèmes distribués — Sohaib Montaki**

## 1. Architecture technique

Trois domaines sont séparés : **Customer** gère les coordonnées des clients, **Inventory** le catalogue et les niveaux de stock, et **Order** les commandes, leurs lignes et leurs statuts. Chaque domaine a un processus **Command** et un processus **Query** distincts, chacun enregistré séparément dans Eureka. Les six processus partagent un artefact Maven pour garder les contrats d’événements cohérents, mais le profil actif détermine quels contrôleurs, agrégats et gestionnaires se chargent. Un processus `*-query` ne peut pas exécuter les commandes métier, et un processus `*-command` n’écrit pas les tables de projection métier.

```mermaid
flowchart LR
    UI["Navigateur · React"] <-->|"OIDC · code + PKCE"| K["Keycloak"]
    UI -->|"/api · access token"| G["Nginx → Gateway"]
    G -.->|"Résolution des noms"| D["Eureka"]
    CFG["Config Server · dépôt natif"] -.->|"Configuration au démarrage"| G
    CFG -.-> W
    CFG -.-> R
    G -->|"POST, PUT, PATCH"| W["Customer / Inventory / Order · Command"]
    G -->|"GET"| R["Customer / Inventory / Order · Query"]
    W -->|"Vérification des références"| R
    W -->|"Axon CommandGateway puis append"| A[("Axon Server · journal d’événements")]
    A -->|"Tracking Event Processors"| R
    R <--> M[("MySQL · projections et tokens par domaine")]
    A -->|"OrderCreatedEvent · processeur dédié"| P["Publication Kafka"]
    P --> B[("Kafka · orders.created.v1")]
    B --> S["Analytics · Kafka Streams"]
    G -->|"GET /api/analytics/windows"| S
```

Un contrôleur REST valide son DTO et transmet une commande via `CommandGateway`. Axon reconstruit l’agrégat avec ses `@EventSourcingHandler` et appelle le `@CommandHandler`. Seuls les événements acceptés sont ajoutés au journal. Les gestionnaires de lecture `@EventHandler` consomment le journal indépendamment et écrivent leur projection via JDBC. Le `JdbcTokenStore` enregistre leur position dans MySQL ; les mises à jour de projection et de position participent à la transaction Spring. Les contrôleurs de lecture interrogent les `@QueryHandler` via `QueryGateway` sans reconstruire d’agrégat. L’insertion dans la projection est rejouable et le reset du processeur efface sa projection avant reconstruction.

## 2. Diagramme de classes global

Le diagramme montre le modèle métier. Les associations entre services sont implémentées par identifiants, pas par des clés étrangères interservices. Les clés étrangères MySQL sont réservées à catégorie–produit et commande–ligne, à l’intérieur d’une projection.

```mermaid
classDiagram
    class Customer {
        UUID id
        String name
        String address
        String email
        String phone
    }
    class Category {
        UUID id
        String name
        String description
    }
    class Product {
        UUID id
        UUID categoryId
        String name
        BigDecimal price
        int stock
        ProductStatus status
    }
    class ProductStatus {
        <<enumeration>>
        AVAILABLE
        OUT_OF_STOCK
        IN_PRODUCTION
        DISCONTINUED
    }
    class Order {
        UUID id
        UUID customerId
        Instant orderedAt
        LocalDate deliveryDate
        String deliveryAddress
        OrderStatus status
        BigDecimal total
    }
    class OrderLine {
        UUID id
        UUID productId
        int quantity
        BigDecimal unitPrice
        BigDecimal discount
        BigDecimal total
    }
    class OrderStatus {
        <<enumeration>>
        CREATED
        ACTIVATED
        ABANDONED
        PREPARING
        SHIPPED
        DELIVERED
    }
    Customer "1" <-- "0..*" Order : customerId
    Category "1" <-- "0..*" Product : categoryId
    Order "1" *-- "1..20" OrderLine
    Product "1" <-- "0..*" OrderLine : productId
    Product --> ProductStatus
    Order --> OrderStatus
```

## 3. Axon Server et Kafka

Axon Server 2024.1.4 fonctionne en mode autonome, avec le contexte `default`. Les données et les segments du journal sont sur des volumes Docker. Kafka 3.9.1 utilise KRaft, sans ZooKeeper. Le service ponctuel `kafka-init` crée le topic `orders.created.v1` avant le démarrage du producteur et des Streams. Axon reste la source de vérité : Kafka ne reçoit que les données utiles aux statistiques.

## 4–6. Services métier

| Domaine | Commandes principales | Événements persistés | Projection MySQL |
|---|---|---|---|
| Customer | Création, modification des coordonnées | `CustomerCreatedEvent`, `CustomerUpdatedEvent` | `customers` |
| Inventory | Création de catégorie, création et mise à jour de produit | `CategoryCreatedEvent`, `ProductCreatedEvent`, `ProductUpdatedEvent` | `categories`, `products` |
| Order | Création avec lignes, changement d’état | `OrderCreatedEvent`, `OrderStatusChangedEvent` | `orders`, `order_lines` |

### Exécution d’une commande d’achat

1. Le client soumet les identifiants, les quantités et les remises. Order Command vérifie le client et les produits auprès des API de lecture via Eureka. Un produit doit être disponible et sa quantité projetée suffisante.
2. Le prix courant du catalogue est figé sur chaque ligne. Le serveur utilise `BigDecimal`. Il arrondit chaque sous-total à deux décimales (`HALF_UP`), puis additionne les sous-totaux. Exemple : `3 × 19,99 × 0,90 = 53,973 → 53,97 MAD`.
3. L’agrégat refuse les produits dupliqués et les dates passées, puis publie `OrderCreatedEvent`. La création est suivie via l’URI retournée en `202`.
4. Pour les transitions ultérieures, la décision s’appuie sur l’état **reconstruit à partir du journal**, pas sur un état de lecture éventuellement obsolète.

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> ACTIVATED
    CREATED --> ABANDONED
    ACTIVATED --> ABANDONED
    ACTIVATED --> PREPARING
    PREPARING --> SHIPPED
    SHIPPED --> DELIVERED
    ABANDONED --> [*]
    DELIVERED --> [*]
```

## 7. Services techniques

La **Gateway** sélectionne les routes selon le chemin *et* la méthode HTTP, puis résout les URI `lb://…` via **Eureka**. Le **Config Service** expose le dépôt natif `config-repo/` qui contient la configuration partagée non sensible (intervalle de découverte, cache et topic). Les mots de passe sont fournis par l’environnement. Les clients Compose attendent la disponibilité du Config Service et importent sa configuration au démarrage.

## 8. Statistiques Kafka Streams

Le processeur Axon `order-analytics-publisher` ne publie que `OrderCreatedEvent`, avec l’identifiant de la commande en clé, le total en centimes en valeur, et la date de commande comme timestamp Kafka. Il attend l’acquittement du broker avant d’avancer. Une interruption entre l’acquittement et l’enregistrement du token peut provoquer un doublon ; la topologie Kafka Streams conserve les identifiants déjà traités dans un état journalisé et active `exactly_once_v2` pour les transactions Kafka Streams. L’analytics ne transporte ni adresse ni données client.

La topologie calcule, en temps d’événement, `count` et `sum` dans des fenêtres fixes `[t, t + 5 s)`, avec dix secondes de grâce pour les arrivées tardives. Les résultats sont matérialisés dans un `WindowStore` local avec un changelog Kafka. L’API expose les fenêtres récentes non vides ; le tableau de bord les actualise environ toutes les 2,5 secondes. Les montants sont convertis à l’affichage sans calcul en virgule flottante côté serveur.

## 9–10. Interface et sécurité

L’interface React regroupe les clients, le catalogue, les commandes et les statistiques. Elle gère les réponses asynchrones en réessayant de lire la projection après l’écriture. Keycloak utilise **OpenID Connect, Authorization Code + PKCE S256**, avec un client public et une redirection locale exacte. La Gateway et les API vérifient le JWT (signature, expiration, émetteur et audience `orders-api`) et n’utilisent pas de session HTTP. Les ports MySQL, Kafka et les API internes ne sont pas publiés sur l’hôte. En local, les consoles et services exposés sont liés à l’interface de bouclage.

## 11. Déploiement, vérification et limites

`docker-compose.yml` décrit les services, le réseau, les dépendances de démarrage et les volumes persistants. Les instructions reproductibles et la démonstration se trouvent dans le [README](../README.md). Les tests Axon vérifient l’absence d’événement lors d’une commande invalide, la relecture de l’historique, les changements d’état, le stock et les remises. Un test d’intégration vérifie l’authentification HTTP et la mise à jour asynchrone d’une projection JDBC. Le test Kafka Streams vérifie les bornes des fenêtres, la déduplication et les arrivées tardives. Le [script de vérification](../scripts/smoke.mjs) rejoue le scénario métier sur la pile déployée.

**Périmètre.** Le stock est contrôlé à la création à partir d’une projection : il n’est pas réservé ni décrémenté atomiquement. Deux commandes concurrentes peuvent donc observer le même stock. Une extension utiliserait une réservation événementielle Inventory et une saga compensatrice. Le déploiement de démonstration utilise une instance Axon/Kafka et une instance analytics ; une version de production nécessiterait réplication, HTTPS, authentification interservices, droits par rôle, gestion des secrets et sauvegardes. À ce périmètre, tout utilisateur provisionné du realm et muni d’un jeton destiné à l’API a accès aux fonctions de gestion.
