# Gestion distribuée des commandes — CQRS et Event Sourcing

Application Spring Cloud et React pour gérer des clients, un catalogue et le cycle de vie des commandes. Les écritures produisent des événements stockés dans Axon Server. Des processus indépendants projettent ces événements dans MySQL. Kafka Streams calcule le nombre et le montant des commandes créées par fenêtre de cinq secondes.

**[Rapport : architecture, diagrammes et choix techniques](docs/rapport.md)**

## Démarrage avec Docker Compose

Prérequis : Java 21+, Maven 3.9+, Docker avec Compose v2 ou ultérieur. Le build Docker de l’interface installe Node.js automatiquement. Pour lancer la pile complète, allouez idéalement au moins 6 Gio de mémoire à Docker et évitez de démarrer plusieurs piles en parallèle.

1. Copiez `.env.example` vers `.env` et remplacez les trois mots de passe. Le fichier `.env` n’est pas versionné.
2. Depuis la racine du dépôt :

   ```sh
   mvn verify
   docker compose config --quiet
   docker compose up -d --build --wait --wait-timeout 300
   docker compose ps -a
   ```

   Le conteneur `kafka-init` doit se terminer normalement (code `0`) après avoir créé le topic.
3. Ouvrez la console [Keycloak](http://localhost:8280/admin/) avec `admin` et le mot de passe `KEYCLOAK_ADMIN_PASSWORD`. Dans le realm **orders** (pas `master`), ajoutez un utilisateur avec un nom, un courriel et un prénom/nom, puis définissez son mot de passe via **Credentials**. Désactivez l’option **Temporary** pour le compte de démonstration. Aucun compte applicatif ni mot de passe par défaut n’est livré.
4. Ouvrez **[http://localhost:8088/](http://localhost:8088/)** et connectez-vous avec cet utilisateur. Utilisez `localhost`, qui correspond à l’origine et à l’URL de redirection déclarées dans Keycloak.

| Point d’accès local | URL |
|---|---|
| Interface React | `http://localhost:8088/` |
| Gateway | `http://localhost:8380/` |
| Console Axon Server | `http://localhost:8024/` |
| Tableau de bord Eureka | `http://localhost:8761/` |
| Keycloak | `http://localhost:8280/` |

### Démonstration

1. Dans **Clients**, ajoutez un client.
2. Dans **Catalogue**, créez une catégorie, puis un produit `Disponible` à `19,99 MAD` avec au moins trois unités.
3. Dans **Commandes**, commandez trois unités avec une remise de 10 %. Le prix provient du catalogue et le total attendu est `53,97 MAD`.
4. Passez la commande par les états **Activée**, **En préparation**, **Expédiée** et **Livrée**. Une commande créée ou activée peut aussi être abandonnée.
5. Dans **Temps réel**, retrouvez la commande dans la fenêtre de cinq secondes correspondant à sa date de création. Les changements d’état ne sont pas comptés comme de nouvelles commandes.

Une écriture renvoie `202` avec un identifiant et un en-tête `Location`. Si la lecture arrive avant la projection, elle peut renvoyer `404` ou un état ancien pendant un court délai ; l’interface effectue quelques nouvelles tentatives.

## API

Les routes `/api/**` acceptent un **access token** Keycloak du realm `orders` destiné à `orders-api`. Le jeton d’identité ne remplace pas le jeton d’accès.

Le fichier [docs/requests.http](docs/requests.http) contient des requêtes directement exécutables depuis IntelliJ IDEA avec `ORDERS_TOKEN` défini dans son environnement. Si le port `GATEWAY_PORT` a été modifié, adaptez la variable `base` dans le fichier.

| Méthode et chemin | Fonction |
|---|---|
| `POST /api/customers` | Créer un client |
| `PUT /api/customers/{id}` | Remplacer ses coordonnées |
| `GET /api/customers`, `GET /api/customers/{id}` | Liste ou détail des clients |
| `POST /api/inventory/categories` | Créer une catégorie |
| `GET /api/inventory/categories`, `GET /api/inventory/categories/{id}` | Liste ou détail des catégories |
| `POST /api/inventory/products`, `PUT /api/inventory/products/{id}` | Créer ou modifier un produit |
| `GET /api/inventory/products`, `GET /api/inventory/products/{id}` | Liste ou détail des produits |
| `POST /api/orders` | Créer une commande à partir des références client et produits |
| `PATCH /api/orders/{id}/status` | Changer le statut avec `{"status":"ACTIVATED"}` |
| `GET /api/orders`, `GET /api/orders/{id}` | Liste ou détail avec lignes |
| `GET /api/analytics/windows?limit=20` | Fenêtres non vides des 60 dernières minutes, les plus récentes d’abord |

Exemple de corps pour `POST /api/orders`, avec des identifiants déjà projetés :

```json
{
  "customerId": "7a4b59dd-8b86-4db5-86cc-b607747f73b7",
  "deliveryDate": "2027-01-31",
  "deliveryAddress": "12 avenue Hassan II, Rabat",
  "lines": [
    { "productId": "f2c60104-2094-4c69-b386-03e826798c0e", "quantity": 3, "discount": 10 }
  ]
}
```

## Tests et exploitation

```sh
mvn verify
npm --prefix frontend ci
npm --prefix frontend run build
```

Pour développer l’interface avec Vite, démarrez le backend Compose sans le service `frontend`, puis exécutez `npm --prefix frontend run dev` et ouvrez `http://localhost:8088/`. Si la Gateway n’écoute pas sur le port par défaut `8380`, définissez `ORDERS_DEV_GATEWAY` (par exemple `http://localhost:9380`) avant de lancer Vite.

Pour vérifier une pile démarrée, le script `scripts/smoke.mjs` crée des données de test, vérifie les réponses `401` et `409`, puis suit une commande jusqu’à sa livraison et à sa fenêtre Kafka. Il requiert Node.js 22+ et un jeton d’accès valide. Après connexion, récupérez le JWT de l’en-tête `Authorization` d’une requête `/api/` dans les outils réseau du navigateur, sans y inclure le préfixe `Bearer`. Ne partagez pas ce jeton.

```sh
read -rs ORDERS_TOKEN
export ORDERS_TOKEN
node scripts/smoke.mjs
unset ORDERS_TOKEN
```

Pour arrêter les conteneurs tout en conservant leurs données : `docker compose down`. Les volumes d’Axon, MySQL, Kafka, Kafka Streams et Keycloak sont persistants. `docker compose down -v` supprime ces données ; réservez cette commande à une pile de démonstration jetable.

Si un rôle reste indisponible, examinez `docker compose logs <service>` puis vérifiez son inscription dans Eureka. Sur une machine limitée, lancez d’abord `mysql axon-server kafka-init keycloak config-service discovery-service`, puis les rôles métier et l’interface, au lieu de tout démarrer simultanément.
