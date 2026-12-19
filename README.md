# JobBoard – Service Discovery (Eureka) & Observabilité (Actuator)

Ateliers du module **Architecture Web Distribuée** – chapitre 4, année 2026-2027.

**Réalisé par :** Sarra MEJBRI

---

## 1. Architecture

Tous les microservices s'enregistrent auprès d'un même serveur Eureka et se retrouvent par leur nom logique (`spring.application.name`), sans adresse écrite en dur.

| Microservice | Technologie | Port(s) | Nom dans Eureka | Santé / infos |
|---|---|---|---|---|
| eureka-server | Spring Boot 3.5 + Spring Cloud 2025.0 | 8761 | – | dashboard http://localhost:8761 |
| candidat | Spring Boot + H2 | 8081 | CANDIDAT | `/actuator/health`, `/actuator/info` |
| job | Spring Boot + MySQL | 8082 | JOB | `/actuator/health` (db MySQL) |
| canditature | Spring Boot 4 | 8085 | CANDIDATURE | `/actuator/health`, `/actuator/info` |
| meeting | Node.js / Express | 8083, 8093 | MEETING | `/health`, `/info` |
| notification | Python / FastAPI | 8084, 8094 | NOTIFICATION | `/health`, `/info` |

## 2. Travail réalisé

### Atelier  – Eureka
- **Serveur Eureka** (`eureka-server`) : dépendance `spring-cloud-starter-netflix-eureka-server`, `@EnableEurekaServer`, port 8761, `register-with-eureka=false` et `fetch-registry=false`.
- **Candidat, Job, Candidature** : dépendance `spring-cloud-starter-netflix-eureka-client`, `@EnableDiscoveryClient`, `defaultZone=http://localhost:8761/eureka`, `prefer-ip-address=true`, `instance-id=${spring.application.name}:${server.port}` (une instance par port).
- **Meeting (Node.js)** : `eureka-js-client`, enregistrement sous le nom `MEETING`, port lu dans la variable `PORT`, désinscription à l'arrêt (Ctrl+C).
- **Notification (Python)** : `py-eureka-client`, enregistrement sous le nom `NOTIFICATION` au démarrage (lifespan FastAPI), arrêt du client à la fermeture, port lu dans la variable `PORT`.
- **Plusieurs instances** : MEETING (8083, 8093) et NOTIFICATION (8084, 8094).

### Atelier  – Actuator
- **Candidat, Job, Candidature** : `spring-boot-starter-actuator`, endpoints exposés `health,info,metrics,loggers`, `show-details=always`, `info.app.*`.
- **Santé publiée dans Eureka** : `eureka.client.healthcheck.enabled=true`. Quand la base MySQL est arrêtée, JOB passe DOWN dans le dashboard.
- **HealthIndicator personnalisé** (`CandidatHealthIndicator`) : composant `candidat` dans `/actuator/health` avec le nombre de candidats et d'adresses.
- **Meeting et Notification** : routes `GET /health` (`{"status":"UP"}`) et `GET /info` (nom et version), déclarées à Eureka via `healthCheckUrl` et `statusPageUrl`.

## 3. Captures

### Dashboard Eureka : les 5 services, 2 instances de MEETING et de NOTIFICATION
![Dashboard Eureka](docs/02-eureka-dashboard.png)

### Serveur Eureka au démarrage (aucune instance)
![Eureka vide](docs/01-eureka-sans-instance.png)

### /actuator/health – Job (composant db MySQL)
![Job health](docs/03-job-health-up.png)

### /actuator/health – Candidat (HealthIndicator personnalisé `candidat`)
![Candidat health](docs/04-candidat-health.png)

### /actuator/info – Candidat
![Candidat info](docs/05-candidat-info.png)

### Meeting – /health et /info
![Meeting health](docs/06-meeting-health.png)
![Meeting info](docs/07-meeting-info.png)

### Notification – /health et /info
![Notification health](docs/08-notification-health.png)
![Notification info](docs/09-notification-info.png)

### Registre Eureka – NOTIFICATION (`healthCheckUrl` et `statusPageUrl` présents)
![Registre NOTIFICATION](docs/10-eureka-registre-notification.png)

### Panne de la base : Job passe DOWN
![Job DOWN](docs/11-job-health-down.png)
![Eureka JOB DOWN](docs/12-eureka-job-down.png)

## 4. Question – /actuator/metrics/http.server.requests

Mesures relevées après plusieurs appels à `GET /mic1/candidates` :

| Mesure | Valeur |
|---|---|
| COUNT | 9 |
| TOTAL_TIME | 0,29 s |
| MAX | 0,16 s |
| COUNT avec `?tag=status:200` | 10 |

- **COUNT = 9** : Candidat a traité 9 requêtes HTTP depuis son démarrage, c'est-à-dire les appels à `/mic1/candidates` et aux endpoints `/actuator/metrics` (Actuator compte aussi ses propres requêtes).
- **MAX = 0,16 s** : c'est la requête la plus lente sur la fenêtre récente (environ 2 minutes). Il s'agit de la première requête, plus lente parce que Spring initialise le DispatcherServlet à ce moment-là. La moyenne est d'environ 32 ms.
- **`?tag=status:200`** : COUNT = 10 et MAX = 0,16 s. Toutes les requêtes ont réussi (`outcome = SUCCESS`, aucune 404 ni 500). COUNT passe de 9 à 10 parce que l'appel précédent à `/actuator/metrics` a lui-même été compté. Le filtre isole le trafic réussi ; on peut combiner les tags, par exemple `?tag=uri:/mic1/candidates&tag=method:GET`.

**Remarque – auto-préservation :** au démarrage, le dashboard affiche « EMERGENCY! EUREKA MAY BE INCORRECTLY CLAIMING INSTANCES ARE UP… ». Eureka reçoit moins de heartbeats que son seuil, donc il arrête de retirer des instances par prudence. C'est normal en local, et le message disparaît une fois les heartbeats stabilisés.

## 5. Lancer le projet

Prérequis : Java 17+, Maven (ou IntelliJ IDEA), Node.js 18+, Python 3.10+, MySQL (XAMPP) avec la base `job_db` importée depuis `microservices/job/database/job_db.sql`.

Ordre de démarrage : MySQL, puis Eureka, puis Candidat, Job et Candidature, puis Meeting et Notification.

```bash
# Services Spring Boot (ou bouton Run dans IntelliJ)
cd microservices/eureka-server && mvn spring-boot:run
cd microservices/candidat      && mvn spring-boot:run
cd microservices/job           && mvn spring-boot:run
cd microservices/canditature   && mvn spring-boot:run

# Meeting
cd microservices/meeting && npm install && npm start
$env:PORT=8093; npm start            # 2e instance (PowerShell)

# Notification
cd microservices/notification && pip install -r requirements.txt && python -m app.main
$env:PORT=8094; python -m app.main   # 2e instance (PowerShell)
```

Dashboard : **http://localhost:8761**

Changer le niveau des logs sans redémarrer :
```bash
curl -X POST http://localhost:8081/actuator/loggers/com.awd.candidat -H "Content-Type: application/json" -d '{"configuredLevel":"DEBUG"}'
```
---

## Atelier  – API Gateway (`ApiGatew`, port 9000)

Méthode utilisée : **classe de configuration** (`RouteLocator` dans `ApiGatewApplication`).

| Route | Prédicat | Filtre | Destination |
|---|---|---|---|
| Candidat | `/candidat/**` | `stripPrefix(1)` | `lb://candidat` |
| Job | `/jobs/**` | `stripPrefix(1)` | `lb://job` |

`stripPrefix(1)` retire le premier segment : `/candidat/api/candidates` arrive chez Candidat comme `/api/candidates`.
Le port 9000 remplace le 8085 de l'énoncé, déjà utilisé par le microservice Candidature.

### Question 2.b – Algorithme par défaut
Avec 2 instances de Candidat (8081 et 8091), les logs `LoadBalancerClientFilter url chosen` montrent les instances
choisies à tour de rôle (8081, 8091, 8081…). L'algorithme par défaut est **Round Robin** (`RoundRobinLoadBalancer`).

### Question 3 – Autres algorithmes et Random sur Candidat
Autres stratégies : Round Robin (défaut), **Random**, Weighted, Zone preference, Health-check, Same instance / sticky session,
et historiquement (Netflix Ribbon) Weighted Response Time et Zone Avoidance.

Random est appliqué **uniquement** à Candidat : `CandidatLoadBalancerConfig` crée un `RandomLoadBalancer` (sans `@Configuration`)
et `LoadBalancerConfiguration` le rattache au seul service `candidat` avec `@LoadBalancerClient(name = "candidat", ...)`.
Les logs de `/candidat/**` montrent un ordre irrégulier, ceux de `/jobs/**` restent alternés.

### Partie 4 – Documentation et tests
- Swagger unifié : http://localhost:9000/swagger-ui.html (Candidat et Job)
- Collection Postman : `ApiGatew/Atelier_API_Gateway.postman_collection.json`

### Lancement
Eureka (8761) → Candidat (8081, puis 2e instance `-Dserver.port=8091`) → Job (8082) → ApiGatew (9000).

---

## Atelier – Communication entre microservices avec OpenFeign (Candidat → Job)

Communication **synchrone** : Candidat appelle l'API REST de Job et attend la réponse,
comme s'il s'agissait d'une méthode Java locale.

| Élément | Fichier (microservice Candidat) |
|---|---|
| Dépendance `spring-cloud-starter-openfeign` | `pom.xml` |
| Activation des clients Feign : `@EnableFeignClients` | `CandidatApplication.java` |
| DTO de transfert (non persisté) : `id`, `name`, `available` | `dto/JobDTO.java` |
| Client Feign : `@FeignClient(name = "job-service", url = "http://localhost:8082")` | `repository/JobClient.java` |
| Appels `findAll()` / `findById()` et gestion des favoris | `service/CandidateService.java` |
| Favoris stockés en table séparée : `@ElementCollection Set<Long> favoriteJobs` | `entity/Candidate.java` |
| Endpoints exposés | `controller/CandidateController.java` |

### Scénario 1 – Consulter les jobs depuis Candidat
- `GET http://localhost:8081/api/candidates/jobs` → liste des jobs (récupérée chez Job)
- `GET http://localhost:8081/api/candidates/jobs/1` → un job par id

### Scénario 2 – Jobs favoris d'un candidat
- `POST http://localhost:8081/api/candidates/1/favorite-jobs/2` → `200 Job saved as favorite successfully.`
  (le job est d'abord vérifié chez Job : s'il n'existe pas, Feign lève `FeignException.NotFound` → réponse 404)
- `GET http://localhost:8081/api/candidates/1/favorite-jobs` → détails des jobs favoris, récupérés chez Job

Lancement : Job (8082, MySQL) puis Candidat (8081, H2).

---
## Atelier – Communication asynchrone avec RabbitMQ (Job → Candidat)

Communication **asynchrone** : quand une offre est créée, Job publie un message dans RabbitMQ
et continue sans attendre ; Candidat le consomme quand il est disponible.

```
POST /api/jobs ──> Job MS (producer) ──> RabbitMQ (jobQueue) ──> Candidat MS (consumer)
```

| Élément | Fichier |
|---|---|
| Dépendance `spring-boot-starter-amqp` (les deux services) | `job/pom.xml`, `candidat/pom.xml` |
| Connexion au broker `spring.rabbitmq.*` (localhost:5672, guest/guest) | `application.properties` (job et candidat) |
| Queue durable `jobQueue` | `candidat/.../config/RabbitMQConfig.java` |
| Consumer : `@RabbitListener(queues = "jobQueue")` | `candidat/.../consumer/JobConsumer.java` |
| Producer : `RabbitTemplate.convertAndSend("jobQueue", message)` | `job/.../producer/JobProducer.java` |
| Publication après la sauvegarde MySQL dans `create()` | `job/.../service/JobService.java` |
| Producer simulé dans les tests (`@MockBean`) : les tests tournent sans RabbitMQ | `job/src/test/.../JobApiIntegrationTest.java` |

### Tests
1. RabbitMQ démarré, console : http://localhost:15672 (guest / guest) → `jobQueue` avec 1 consumer.
2. `POST http://localhost:8082/api/jobs`
   `{"name":"Developpeur Java","description":"Developpement de microservices","available":true,"date":"2026-12-08","categoryId":1}`
   → **201** ; console Job : `Notification envoyée à RabbitMQ : Nouvelle offre disponible : Developpeur Java` ;
   console Candidat : bloc `NOUVELLE NOTIFICATION`.
3. Asynchronisme : Candidat arrêté → nouveau POST → `jobQueue` **Ready = 1** ;
   Candidat relancé → message consommé, **Ready = 0** (aucun message perdu).

Lancement : RabbitMQ → MySQL → Eureka → Candidat → Job.

---

## Atelier 1 – Sécurisation de l'API Gateway avec Keycloak

La Gateway (port 9000) est le point d'entrée : elle valide le token JWT **avant** de router la requête.

### Configuration Keycloak (http://localhost:8080, `kc.bat start-dev`, Java 21)
| Élément | Valeur |
|---|---|
| Realm | `JobBoardKeycloack` |
| Client | `apiGateway` – Client authentication ON, Standard flow, Direct access grants, Service accounts roles |
| Redirect URI | `http://localhost:9000/*` |
| Rôles du client `apiGateway` | `admin`, `user` |
| Utilisateurs | `ahmed` → `admin`, `amine` → `user` (mot de passe non temporaire) |

### Côté Gateway (`ApiGatew`)
| Élément | Fichier |
|---|---|
| `spring-boot-starter-webflux`, `-security`, `-security-oauth2-resource-server` | `pom.xml` |
| `spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8080/realms/JobBoardKeycloack` | `application.properties` |
| Routes `lb://candidat` (`/candidat/**`, context-path conservé) et `lb://job` (`/jobs/**`, `stripPrefix(1)`) | `ApiGatewApplication.java` |
| `SecurityWebFilterChain` : `/eureka/**` ouvert, le reste exige un JWT | `config/SecurityConfig.java` |
| `ReactiveJwtAuthenticationConverter` : `resource_access.apiGateway.roles` → `ROLE_admin` / `ROLE_user` | `config/SecurityConfig.java` |

Règles par rôle (l'ordre compte) :
- `GET /candidat/**` → `user` ou `admin`
- `POST / PUT / DELETE /candidat/**` → `admin`
- autres routes → token valide

### Tests (Postman)
Token : `POST http://localhost:8080/realms/JobBoardKeycloack/protocol/openid-connect/token`
(`client_credentials`, ou `password` avec `username` = ahmed / amine).

| Requête | Token | Résultat |
|---|---|---|
| `GET http://localhost:9000/candidat/api/candidates` | aucun | **401** |
| idem | Client Credentials (compte de service, sans rôle) | **403** |
| idem | amine (`user`) | **200** |
| `DELETE http://localhost:9000/candidat/api/candidates/1` | amine (`user`) | **403** |
| idem | ahmed (`admin`) | **204** |

401 = pas identifié (token absent ou invalide) ; 403 = identifié mais rôle insuffisant.

---

## Atelier 2 – Sécurité du microservice Candidat avec Keycloak

Le même token traverse la Gateway sans être modifié : Candidat refait **sa propre vérification**
(2e niveau de contrôle, plus fin, par méthode).

| Élément | Fichier (microservice Candidat) |
|---|---|
| `spring-boot-starter-security`, `spring-boot-starter-oauth2-resource-server` (+ `spring-security-test`) | `pom.xml` |
| `issuer-uri` du realm `JobBoardKeycloack` | `application.properties` |
| `@EnableWebSecurity` + `@EnableMethodSecurity`, sessions STATELESS, Swagger / H2 / actuator ouverts | `config/SecurityConfig.java` |
| `JwtAuthenticationConverter` : rôles `resource_access.apiGateway.roles` → `ROLE_*` | `config/SecurityConfig.java` |
| `@PreAuthorize("hasAnyRole('user', 'admin')")` sur les GET, `@PreAuthorize("hasRole('admin')")` sur POST/PUT/DELETE | `controller/CandidateController.java` |
| Tests exécutés avec un utilisateur simulé : `@WithMockUser(roles = "admin")` | `src/test/.../CandidatApiIntegrationTest.java` |

### Tests (directement sur Candidat, port 8081)
| Requête | Token | Résultat |
|---|---|---|
| `GET http://localhost:8081/candidat/api/candidates` | aucun | **401** |
| idem | amine (`user`) | **200** |
| `POST http://localhost:8081/candidat/api/candidates` | amine (`user`) | **403** |
| idem | ahmed (`admin`) | **201** |

Lancement : Keycloak (8080) → Eureka (8761) → Candidat (8081) → Job (8082) → ApiGatew (9000).
---

## Atelier Docker – Dockerisation du microservice Candidat

Objectif : packager Candidat dans une image Docker, la publier sur Docker Hub
et la lancer sur une autre machine (KillerCoda).

| Élément | Fichier (microservice Candidat) |
|---|---|
| Image de base `eclipse-temurin:17`, `EXPOSE 8081`, profil `docker`, `ENTRYPOINT java -jar` | `Dockerfile` |
| Profil `docker` : Eureka désactivé, listener RabbitMQ désactivé, sécurité désactivée, données de démo | `src/main/resources/application-docker.properties` |
| Données de démo (2 adresses, 3 candidats) | `src/main/resources/data-docker.sql` |
| Sécurité activable par `app.security.enabled` (désactivée dans le conteneur) | `config/SecurityConfig.java` |
| `@EnableMethodSecurity` seulement si la sécurité est activée | `config/MethodSecurityConfig.java` |

Pourquoi un profil `docker` : seul dans son conteneur, Candidat n'a accès ni à Eureka,
ni à RabbitMQ, ni à Keycloak. Le profil les désactive pour que l'image démarre seule.

### 1. Construire et lancer en local
```bash
cd microservices/candidat
mvn clean install -DskipTests
docker build -t candidat .
docker run -p 8083:8081 --name candidatContainer candidat
```
Test : `GET http://localhost:8083/candidat/api/candidates` → **200**, 3 candidats.

### 2. Publier sur Docker Hub
```bash
docker login
docker tag candidat sarra101/candidat:v1.0
docker push sarra101/candidat:v1.0
```
Image publique : https://hub.docker.com/r/sarra101/candidat

### 3. Lancer sur une autre machine (KillerCoda, playground Ubuntu)
```bash
docker pull sarra101/candidat:v1.0
docker run -d -p 8082:8081 --name candidat1 sarra101/candidat:v1.0
docker ps
curl http://localhost:8082/candidat/api/candidates
```
Résultat : conteneur `candidat1` **Up**, `curl` renvoie les 3 candidats en JSON.
---

## Atelier docker-compose – Application multi-conteneurs

Un seul fichier `docker-compose.yml` (à la racine) construit les images et démarre toute l'application.

| Service | Image | Port PC → conteneur |
|---|---|---|
| eureka-server | `sarra101/eureka:1.0` (build `microservices/eureka-server`) | 8761 → 8761 |
| candidat | `sarra101/candidat:1.0` (build `microservices/candidat`) | 8081 → 8081 |
| job | `sarra101/job:1.0` (build `microservices/job`) | 8082 → 8082 |
| api-gateway | `sarra101/apigateway:1.0` (build `ApiGatew`) | 9000 → 9000 |
| mysqldb | `mysql:8.0` (tables créées par `job_db.sql`) | 3307 → 3306 |
| rabbitmq | `rabbitmq:3-management` | 5673 → 5672, 15673 → 15672 |
| keycloak | `quay.io/keycloak/keycloak:26.8.2` (admin / admin) | 8090 → 8080 |

Ports côté PC décalés pour MySQL (XAMPP sur 3306), RabbitMQ (service Windows sur 5672/15672)
et Keycloak (listener Oracle sur 8080).

### Modifications pour Docker
| Élément | Fichier |
|---|---|
| Dockerfiles (`eclipse-temurin:17` + jar) | `microservices/eureka-server/Dockerfile`, `microservices/job/Dockerfile`, `ApiGatew/Dockerfile` |
| Adresse d'Eureka paramétrable : `${EUREKA_URL:http://localhost:8761/eureka}` | `application.properties` de candidat, job et ApiGatew |

Dans un conteneur, `localhost` désigne le conteneur lui-même : le compose passe donc les **noms de services**
par variables d'environnement (`EUREKA_URL=http://eureka-server:8761/eureka`, `SPRING_DATASOURCE_URL=jdbc:mysql://mysqldb:3306/...`,
`SPRING_RABBITMQ_HOST=rabbitmq`). En local hors Docker, les valeurs par défaut (`localhost`) restent utilisées.
`depends_on` + `healthcheck` : Job attend que MySQL et RabbitMQ soient prêts.

Keycloak : le token est demandé depuis le PC (`iss = http://localhost:8090/realms/JobBoardKeycloack`), mais Candidat et la Gateway
lisent les clés publiques dans le conteneur (`jwk-set-uri = http://keycloak:8080/.../certs`).

### 1. Lancer en local
```bash
# jars : mvn clean install -DskipTests (racine) + ApiGatew\mvnw.cmd clean install -DskipTests
docker compose up --build
```
Résultat : http://localhost:8761 affiche **APIGATEW, CANDIDAT et JOB** à l'état UP.

### 2. Realm Keycloak
Export du realm local (Keycloak arrêté) : `kc.bat export --realm JobBoardKeycloack --file JobBoardKeycloack-export.json`,
puis import dans le Keycloak du conteneur (http://localhost:8090 → Create realm → Browse).
Le fichier exporté n'est pas versionné (il contient le secret du client).

### 3. Docker Hub et KillerCoda
```bash
docker compose push
```
Sur KillerCoda (Playgrounds → Ubuntu), on utilise le même fichier **sans les lignes `build:`** (aucune image à construire)
et sans le volume `job_db.sql` (fichier absent ; Job crée ses tables avec `SPRING_JPA_HIBERNATE_DDL_AUTO=update`) :
```bash
docker-compose up -d
docker ps
```
Vérification : Traffic / Ports → 8761 → services enregistrés dans Eureka.