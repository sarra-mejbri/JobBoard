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