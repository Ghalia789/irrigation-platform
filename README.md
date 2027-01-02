# Irrigation Platform

Application de gestion météo et de planification d'arrosage, développée avec Spring Boot.

## Sujet et filière

- **Sujet :** Sujet 3 — Planification d'arrosage guidée par la météo
- **Filière :** Agriculture / irrigation

Le périmètre actuel couvre deux services métier : la gestion des stations et prévisions météo, et la gestion des programmes et journaux d'arrosage.

## État actuel

### Disponible

- Config Server, Eureka et API Gateway ; la Gateway route `/stations/**` vers `meteo-service`.
- Gestion REST des stations météo, rafraîchissement et consultation des prévisions Open-Meteo.
- Gestion REST des programmes d'arrosage, de leurs exécutions, journaux et décisions.
- Règles d'ajustement météo dans `arrosage-service`, avec tests unitaires.
- Publication de `ChangementConditions` après validation d'une prévision nouvelle ou modifiée, puis ajustement des programmes concernés via RabbitMQ.

### À venir

- Frontend Angular.
- Dockerfiles, Docker Compose, déploiement Kubernetes et HPA.
- Scénarios de résilience complets autour des appels inter-services et du traitement RabbitMQ.

## Architecture présente

```mermaid
flowchart LR
    Client[Client REST] -->|/stations/**| Gateway[API Gateway :8000]
    Gateway -->|lb://meteo-service| Meteo[Meteo Service :8081]
    Meteo -->|OpenFeign / REST| OpenMeteo[API Open-Meteo]
    Meteo --> MeteoDB[(PostgreSQL meteo_db)]
    Arrosage[Arrosage Service :8082] --> ArrosageDB[(PostgreSQL arrosage_db)]
    Meteo --> Eureka[Eureka :8761]
    Arrosage --> Eureka
    Config[Config Server :8888] -->|configuration Git| Meteo
    Config --> Arrosage
    Config --> Gateway
    Meteo -->|ChangementConditions v1| Rabbit[RabbitMQ]
    Rabbit --> Arrosage
```

Les services Météo et Arrosage disposent de bases PostgreSQL distinctes.

## Services métier

### `meteo-service`

- Créer, lister, consulter, modifier et supprimer des stations météo.
- Rafraîchir les prévisions d'une station depuis Open-Meteo pour les sept prochains jours.
- Lister les prévisions, avec filtres de dates optionnels.
- Enregistrer les prévisions et les stations dans sa base PostgreSQL.

Les coordonnées de la station sont utilisées pour l'appel à Open-Meteo. Le champ `fournisseur` est actuellement une donnée descriptive ; il ne sélectionne pas dynamiquement un fournisseur d'API.

### `arrosage-service`

- Créer, lister et consulter des programmes d'arrosage.
- Enregistrer une exécution et son journal.
- Consulter le journal d'un programme et l'historique de ses décisions.
- Appliquer les règles d'ajustement météo au niveau du service.

Les règles sont évaluées dans cet ordre :

1. Un programme exécuté ou annulé est ignoré.
2. Si la prévision manque ou ne correspond pas à la date planifiée, le programme est conservé et marqué `nonAjuste`.
3. Pluie prévue d'au moins **10 mm** : annulation.
4. Sinon, pluie prévue d'au moins **3 mm** : report d'un jour.
5. Sinon, température maximale d'au moins **32 °C** : augmentation de volume de **20 %** ; vent d'au moins **30 km/h** : augmentation de **10 %**. Les augmentations chaleur et vent se cumulent.
6. Sinon, le volume initial est restauré.

Le volume ajusté est calculé à partir du volume original. Chaque décision enregistre son motif et l'identifiant de la mise à jour météo ; un même identifiant ne peut pas produire une seconde décision pour le même programme.

## Événement météo `ChangementConditions`

Après le commit d'un rafraîchissement météo, `meteo-service` publie un événement pour chaque prévision nouvelle ou dont les valeurs ont changé. `arrosage-service` consomme l'événement et délègue aux règles d'ajustement existantes les programmes de la station et de la date concernés, sauf ceux déjà exécutés ou annulés.

Version 1 du schéma JSON :

```json
{
  "schemaVersion": 1,
  "stationId": 7,
  "forecastDate": "2026-12-29",
  "rainMm": 2.5,
  "temperatureMaxC": 34.0,
  "windKmh": 15.0
}
```

Le message est publié sur l'échange durable `irrigation.weather.events` avec la clé `weather.conditions.changed.v1`. La file durable `arrosage.weather.conditions.v1` utilise l'échange de dead-letter `irrigation.weather.dlx` et la file `arrosage.weather.conditions.dlq` après trois tentatives de traitement.

## Configuration des seuils

Les seuils et pourcentages d'ajustement sont configurables dans le dépôt Git de configuration. Les valeurs ci-dessous servent à la démonstration du scénario ; elles ne constituent pas des recommandations agronomiques. Le fournisseur météo utilisé par le code est Open-Meteo.

Ajoutez ces propriétés dans le fichier existant [`arrosage-service.properties`](https://github.com/Ghalia789/irrigation-config/blob/main/arrosage-service.properties) du dépôt de configuration :

```properties
arrosage.ajustement-meteo.pluie-annulation-mm=10
arrosage.ajustement-meteo.pluie-report-mm=3
arrosage.ajustement-meteo.temperature-max-c=32
arrosage.ajustement-meteo.vent-kmh=30
arrosage.ajustement-meteo.augmentation-chaleur-pourcent=20
arrosage.ajustement-meteo.augmentation-vent-pourcent=10
```

Ces propriétés sont obligatoires pour le démarrage de `arrosage-service`. Le dépôt de configuration contient aussi les réglages de connexion des services ; le mot de passe de base de données est référencé via la variable d'environnement `DB_PASSWORD` et ne doit pas être ajouté au dépôt.

## API REST disponible

### Stations et prévisions

Base URL directe : `http://localhost:8081`. Ces routes sont également disponibles via la Gateway sur `http://localhost:8000`.

| Méthode | Route | Fonction |
|---|---|---|
| `POST` | `/stations` | Créer une station |
| `GET` | `/stations` | Lister les stations |
| `GET` | `/stations/{id}` | Consulter une station |
| `PUT` | `/stations/{id}` | Modifier une station |
| `DELETE` | `/stations/{id}` | Supprimer une station |
| `POST` | `/stations/{id}/previsions/refresh` | Rafraîchir les prévisions depuis Open-Meteo |
| `GET` | `/stations/{id}/previsions?from=yyyy-MM-dd&to=yyyy-MM-dd` | Lister les prévisions ; `from` et `to` sont optionnels |

Exemple de création d'une station :

```json
{
  "nom": "Station Nord",
  "latitude": 36.8,
  "longitude": 10.1,
  "fournisseur": "Open-Meteo"
}
```

### Programmes d'arrosage

Base URL directe : `http://localhost:8082`. Ces routes sont également disponibles via la Gateway sur `http://localhost:8000`.

| Méthode | Route | Fonction |
|---|---|---|
| `POST` | `/programmes` | Créer un programme |
| `GET` | `/programmes` | Lister les programmes |
| `GET` | `/programmes/{id}` | Consulter un programme |
| `POST` | `/programmes/{id}/ajustement` | Récupérer la météo et ajuster le programme |
| `GET` | `/programmes/{id}/journal` | Consulter les exécutions enregistrées |
| `GET` | `/programmes/{id}/decisions` | Consulter les décisions météo enregistrées |
| `POST` | `/programmes/{id}/executions` | Enregistrer une exécution |

Exemple de création d'un programme :

```json
{
  "parcelleId": 1,
  "stationId": 1,
  "datePlanifiee": "2026-12-24T09:00:00",
  "duree": 30,
  "volumePrevu": 100
}
```

Les opérations de gestion des stations et prévisions sont documentées dans Swagger UI à `http://localhost:8081/swagger-ui/index.html` lorsque le service météo est démarré. L'API Arrosage expose son document OpenAPI, mais la logique d'ajustement météo n'est pas une opération HTTP.

## Lancer le projet

### Avec Docker Compose

Prérequis : Docker avec le plugin Compose, accès au dépôt Git de configuration et une URL CloudAMQP valide.

Copiez `.env.example` vers `.env`, puis remplacez les valeurs de démonstration par vos propres paramètres. Ne partagez pas et ne committez pas `.env`.

Depuis la racine du dépôt :

```powershell
Copy-Item .env.example .env
docker compose up --build -d
docker compose ps
```

Compose attend que Config Server, Eureka et les bases PostgreSQL soient en bonne santé avant de démarrer les services qui en dépendent. Les bases utilisent des volumes nommés. Les services Météo et Arrosage utilisent le broker CloudAMQP configuré par `RABBITMQ_URL` ; aucun broker RabbitMQ local n'est démarré.

Pour suivre le démarrage ou consulter les journaux d'un service :

```powershell
docker compose ps
docker compose logs -f config-server
docker compose logs -f meteo-service arrosage-service
```

Le dépôt de configuration actuel est public : `CONFIG_REPO_USERNAME` et `CONFIG_REPO_PASSWORD` peuvent rester vides. Si Config Server indique qu'il n'a pas pu récupérer la branche distante, vérifiez l'accès réseau à GitHub. Il peut continuer à fournir sa copie locale du dépôt, qui pourrait ne pas inclure les derniers changements. Le conteneur Config Server utilise un répertoire personnel inscriptible pour les métadonnées JGit.

Dans le dépôt `irrigation-config`, remplacez les URLs locales codées en dur par des propriétés avec valeurs par défaut locales :

```yaml
# application.yml
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_SERVER_URL:http://localhost:8761/eureka/}

# meteo-service.yml
spring:
  datasource:
    url: "${METEO_DB_URL:jdbc:postgresql://localhost:5434/meteo_db}"
```

Dans `arrosage-service.properties`, utilisez `spring.datasource.url=${ARROSAGE_DB_URL:jdbc:postgresql://localhost:5435/arrosage_db}`. Les propriétés RabbitMQ des deux services doivent continuer à lire `RABBITMQ_URL`. Ces valeurs par défaut gardent le démarrage depuis STS compatible ; Compose fournit les noms DNS des conteneurs.

La Gateway écoute sur `http://localhost:8000` et route `/stations/**` vers Météo ainsi que `/programmes/**` vers Arrosage. Les services restent aussi accessibles directement sur leurs ports habituels. Pour arrêter les conteneurs sans supprimer les données des volumes :

```powershell
docker compose down
```

Prérequis :

- JDK 17
- Accès au dépôt Git de configuration utilisé par Config Server
- PostgreSQL accessible avec les bases et paramètres définis dans ce dépôt
- `DB_PASSWORD` défini dans l'environnement de chaque processus qui se connecte à PostgreSQL
- Accès Internet depuis `meteo-service` pour appeler Open-Meteo

Ports configurés : Config Server `8888`, Eureka `8761`, Gateway `8000`, Météo `8081` et Arrosage `8082`.

Depuis la racine du dépôt, ouvrir un terminal par composant et les démarrer dans cet ordre :

```powershell
.\config-server\mvnw.cmd -f .\config-server\pom.xml spring-boot:run
.\eureka-server\mvnw.cmd -f .\eureka-server\pom.xml spring-boot:run
.\meteo-service\mvnw.cmd -f .\meteo-service\pom.xml spring-boot:run
.\arrosage-service\mvnw.cmd -f .\arrosage-service\pom.xml spring-boot:run
.\api-gateway\mvnw.cmd -f .\api-gateway\pom.xml spring-boot:run
```

Le Config Server doit être disponible avant les services qui importent sa configuration. Le service Arrosage ne démarrera pas si les six propriétés d'ajustement météo ci-dessus ne sont pas présentes dans son fichier de configuration distante.

## Tests

Les tests ciblés sur l'ajustement météo peuvent être lancés depuis la racine :

```powershell
.\arrosage-service\mvnw.cmd -f .\arrosage-service\pom.xml "-Dtest=DecisionAjustementMeteoTest,ProgrammeArrosageMeteoServiceTest" test
```

Ils couvrent les seuils et leur priorité, l'absence de prévision, les ajustements cumulés, la restauration du volume initial et le traitement idempotent d'une mise à jour répétée.
