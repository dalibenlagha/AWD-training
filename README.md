# My work: Eureka workshop (Chapter 4) and API Gateway workshop (Chapter 5)

**Student:** Mohamed Ali Ben Lagha (individual work)

- [Workshop 4: Eureka](#workshop-4-eureka)
- [Workshop 6: API Gateway](#workshop-6-api-gateway)

## Workshop 4: Eureka

**Eureka dashboard** (http://localhost:8761): CANDIDAT, JOB, MEETING and NOTIFICATION at the same time,
with 2 instances of CANDIDAT (8081, 8091) and 2 of MEETING (8083, 8093). The GATEWAY of workshop 6 is registered too.

![Eureka dashboard](documentation/screenshots/eureka-dashboard.png)

### What I did

| Part | What | Main files |
| --- | --- | --- |
| 1 | Eureka server, port 8761 | `backend/eureka/` (new project): `@EnableEurekaServer`, `application.properties` |
| 2 | Candidat and Job registered as `CANDIDAT` and `JOB` | `pom.xml` (eureka-client), `@EnableDiscoveryClient`, `application.properties` |
| 3 | Meeting (Node.js) registered as `MEETING` | `src/config/eureka.js`, `src/server.js` (start + de-register on Ctrl+C) |
| 3 | Notification (Python) registered as `NOTIFICATION` | `app/eureka.py`, `app/main.py` (FastAPI lifespan) |
| Bonus | `GET /health`, declared as `healthCheckUrl` / `statusPageUrl` | meeting `src/app.js`, notification `app/main.py` |
| Bonus | Find CANDIDAT through Eureka (no hard-coded URL), then call `GET /api/candidates/{id}` | meeting `src/services/candidat.client.js`, notification `app/routers/notification.py` |

### How to run everything (Windows, in this order)

One terminal (or one IntelliJ Run tab) per instance. A service can take **up to 30 s** to appear in the dashboard: refresh the page.

**1. Eureka server**: in IntelliJ, run `EurekaApplication` (`backend/eureka`).
If IntelliJ doesn't see the project, right-click `backend/eureka/pom.xml` → *Add as Maven Project*.
Open http://localhost:8761: "No instances available".

**2. Candidat, 2 instances**: run `CandidatApplication` (port 8081).
For the 2nd instance: *Run → Edit Configurations*, copy `CandidatApplication`, *Modify options → Add VM options*: `-Dserver.port=8091`, then run it.
Command line instead: `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8091"`

**3. Job**: start MySQL and create `job_db` (see `backend/microservices/job/README.md`), then run `JobApplication` (port 8082).

**4. Meeting, 2 instances** (Node.js 18+)
```powershell
cd backend/microservices/meeting
npm install
npm start                      # instance 1: port 8083
```
In a 2nd terminal, same folder:
```powershell
$env:PORT=8093; npm start      # instance 2: port 8093
```

**5. Notification, 2 instances** (Python 3.10+)
```powershell
cd backend/microservices/notification
python -m venv venv
.\venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m app.main             # instance 1: port 8084
```
In a 2nd terminal, same folder:
```powershell
.\venv\Scripts\Activate.ps1
$env:PORT=8094; python -m app.main     # instance 2: port 8094
```

**6. Check**: http://localhost:8761 must show `CANDIDAT (2)`, `JOB (1)`, `MEETING (2)` and `NOTIFICATION (2)`. Take the screenshot.
- http://localhost:8083/api/meetings/hello and http://localhost:8084/api/notifications/hello still answer.
- Bonus: create a candidate in Swagger (http://localhost:8081/swagger-ui.html), then open
  http://localhost:8083/api/meetings/candidates/1 or http://localhost:8084/api/notifications/candidates/1.
  `servedBy` shows which Candidat instance answered. Each Candidat instance has its **own** H2 database,
  so you get a 404 when the instance without this candidate is chosen: create it on 8091 too.

Tests (no Eureka needed): `npm test` in `meeting`, `pip install -r requirements-dev.txt` then `pytest` in `notification`.

### If something goes wrong

| What you see | Why | What to do |
| --- | --- | --- |
| `ECONNREFUSED 127.0.0.1:8761` (Meeting) or `Register error! Will try in next heartbeat` (Notification) | Eureka is not started | Start Eureka. Meeting tries again every 10 s, Notification every 30 s. |
| Red text in the dashboard: `EMERGENCY! EUREKA MAY BE INCORRECTLY CLAIMING INSTANCES ARE UP...` | Self-preservation mode: few heartbeats arrive, so Eureka stops removing instances | Normal with few services on one PC (see the course). For the workshop only, you can add `eureka.server.enable-self-preservation=false` to Eureka's `application.properties`. |
| A stopped instance is still in the dashboard | It was killed without saying goodbye | Wait about 90 s. Stop Meeting and Notification with Ctrl+C: they de-register at once. |
| `EADDRINUSE` or `address already in use` | Another instance already uses this port | Set `PORT` to another value before starting the 2nd instance. |
| Only 1 NOTIFICATION although 2 are running | The 2nd one was started with `uvicorn --port 8094` but without `PORT`, so it told Eureka "8084" | Start it with `$env:PORT=8094; python -m app.main`. |
| `Activate.ps1 cannot be loaded because running scripts is disabled` | PowerShell security policy | Run `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` once, then try again. |
| npm warnings about `request` (deprecated, vulnerabilities) | eureka-js-client uses this old library | Expected for this workshop. Do not run `npm audit fix --force`. |

## Workshop 6: API Gateway

The gateway (`backend/gateway`, port **8085**) is now the single entry point: the client only calls
`http://localhost:8085/...`, the gateway finds an instance in Eureka and forwards the request.

| Through the gateway | Goes to |
| --- | --- |
| `/api/candidates/**`, `/api/addresses/**` | `lb://candidat` (Random, see question 3 + circuit breaker) |
| `/api/jobs/**`, `/api/categories/**` | `lb://job` |
| `/api/meetings/**` | `lb://meeting` |
| `/api/notifications/**` | `lb://notification` |
| `/swagger-ui.html` | unified Swagger portal (Candidat, Job, Meeting, Notification) |

I kept the real paths of the microservices (`/api/candidates/...`) instead of `/candidat/**` from the brief,
so no `StripPrefix` is needed and the path is the same with or without the gateway.

### What I did

| Part | What | Main files |
| --- | --- | --- |
| 1 | Spring Boot project with the **Gateway** and **Eureka Discovery Client** starters, `@EnableDiscoveryClient` | `backend/gateway/pom.xml`, `GatewayApplication.java` |
| 2 | **Static** routes (`http://localhost:8081`), method 1 (Java `RouteLocator`) and method 2 (properties) | `config/JavaRoutesConfig.java` (profile `java-static`), `application-static.properties` |
| 3 | **Dynamic** routes (`lb://candidat`), method 1 and method 2 | `config/JavaRoutesConfig.java` (profile `java-dynamic`), `application-dynamic.properties` (default) |
| 3 | DEBUG logs + one clear line per request with the chosen instance | `application.properties`, `filter/ChosenInstanceLogFilter.java` |
| 3 Q3 | **Random** load balancer for Candidat only | `config/LoadBalancerConfig.java`, `loadbalancer/CandidatLoadBalancerConfig.java` |
| 4 | springdoc in each microservice (already there) + **unified Swagger** in the gateway | `springdoc.swagger-ui.urls` in `application.properties`, `*-DOCS` routes |
| 4 | **Postman** collection, at least one request per microservice, all through the gateway | `documentation/gateway/Atelier-API-Gateway.postman_collection.json` |
| Bonus | **Circuit breaker** (Resilience4j) on Candidat, fallback answered by the gateway | `application-dynamic.properties`, `controller/FallbackController.java` |

Choose the routes with a Spring profile (IntelliJ: *Run → Edit Configurations → Active profiles*;
command line: `--spring.profiles.active=static`):

| Profile | Part | Routes |
| --- | --- | --- |
| `dynamic` (default) | 3, method 2 | properties, `lb://` + Eureka |
| `static` | 2, method 2 | properties, `http://localhost:port` |
| `java-static` | 2, method 1 | Java `RouteLocator`, `http://localhost:port` |
| `java-dynamic` | 3, method 1 | Java `RouteLocator`, `lb://` |

### Question 2.b: which load balancing algorithm by default?

**Round Robin.** With 2 instances of Candidat (8081 and 8091) and nothing configured, I sent
`GET http://localhost:8085/api/candidates/1` six times. The gateway log shows the instances **in turn**,
one after the other ([full log](documentation/gateway/q2b-round-robin.log)):

```
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8091
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8091
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8091
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
```

This is `RoundRobinLoadBalancer`, the default of Spring Cloud LoadBalancer.
Tip: create the candidate on **both** instances first (each one has its own H2 database), or every other request gets a 404.

**Screenshot:**

![Q2.b Round Robin](documentation/gateway/q2b-round-robin.png)

### Question 3: other algorithms, and Random for Candidat only

| Algorithm | How it picks the instance | In Spring Cloud LoadBalancer |
| --- | --- | --- |
| **Round Robin** | each instance in turn | default, `RoundRobinLoadBalancer` |
| **Random** | an instance at random | `RandomLoadBalancer` |
| Weighted | more requests to the instances with a bigger weight | `ServiceInstanceListSupplier...withWeighted()` |
| Zone preference | instances of the same zone first | `...withZonePreference()` |
| Same instance preference / sticky session | the same instance as last time, if still up | `...withSameInstancePreference()`, `withRequestBasedStickySession()` |
| Health check | only instances whose health check is UP | `...withHealthChecks()` |
| Least connections, Weighted response time | fewest active requests / fastest instance | not built in (Netflix Ribbon, NGINX, HAProxy) |

**Configuration** (Random applies to `candidat` only, every other service stays Round Robin):

- `config/LoadBalancerConfig.java`: `@LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)`.
- `loadbalancer/CandidatLoadBalancerConfig.java`: returns `new RandomLoadBalancer(factory.getLazyProvider(name, ServiceInstanceListSupplier.class), name)`.
  This class has **no `@Configuration`** on purpose: otherwise component scanning puts the Random bean in the main
  context and Random applies to **all** the services.
- Switched on with `atelier.loadbalancer.candidat=random` in `application.properties`
  (or program argument `--atelier.loadbalancer.candidat=random`).

**Test** with 2 Candidat instances (8081, 8091) and 2 Meeting instances (8083, 8093)
([full log](documentation/gateway/q3-random.log)): Candidat is random (8081 five times in a row, then mixed),
while Meeting still alternates, so Random really applies to Candidat only.

```
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8091
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8081
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8091
GET /api/candidates/1 -> route CANDIDAT -> instance localhost:8091
GET /api/meetings/hello -> route MEETING -> instance localhost:8093
GET /api/meetings/hello -> route MEETING -> instance localhost:8083
GET /api/meetings/hello -> route MEETING -> instance localhost:8093
GET /api/meetings/hello -> route MEETING -> instance localhost:8083
```

**Screenshot:**

![Q3 Random for Candidat](documentation/gateway/q3-random.png)

### Part 4: unified Swagger portal and Postman

http://localhost:8085/swagger-ui.html, choose the service in **Select a definition**. The JSON of each service is read
through the gateway (`/candidat/v3/api-docs` → `/v3/api-docs` of one Candidat instance, with the `SetPath` filter).

| Candidat | Job |
| --- | --- |
| ![Swagger Candidat](documentation/gateway/swagger-gateway-candidat.png) | ![Swagger Job](documentation/gateway/swagger-gateway-job.png) |

Postman: import [`Atelier-API-Gateway.postman_collection.json`](documentation/gateway/Atelier-API-Gateway.postman_collection.json),
then *Run collection*. Every request goes to `{{gateway}}` = `http://localhost:8085`, with tests on the status code and the body:
Candidat (POST, GET list, GET by id), Job (GET list, GET by id, categories), Meeting and Notification (hello), and the api-docs.

### Bonus: circuit breaker

Candidat is stopped, the gateway answers by itself instead of an error, and the circuit goes from `CLOSED` to `OPEN`
([log](documentation/gateway/bonus-circuit-breaker.log)):

```
GET http://localhost:8085/api/candidates/1   ->  503 {"message":"Service Candidat temporairement indisponible","degraded":true}
CircuitBreaker 'candidatCB' changed state from CLOSED to OPEN
```

The brief writes the filter in short form, `CircuitBreaker=name=candidatCB,fallbackUri=forward:/fallback/candidat`.
In a `.properties` file this short form is read by position: the breaker is then named `name=candidatCB` and the
fallback is never called. I use the long form (`filters[0].name=CircuitBreaker`, `filters[0].args.name=...`,
`filters[0].args.fallbackUri=...`). The time limit is raised from 1 s to 5 s, so that a cold Candidat is not cut off.

**Screenshot:**

![Bonus circuit breaker](documentation/gateway/bonus-circuit-breaker.png)

### How to run (in this order)

1. Eureka (`backend/eureka`), port 8761.
2. Candidat ×2 (8081, and 8091 with `-Dserver.port=8091`), Job (8082, MySQL), Meeting ×2 (8083, `$env:PORT=8093`), Notification (8084).
3. Gateway: run `GatewayApplication` (`backend/gateway`), port 8085. Wait about 10 s for it to read Eureka.
4. Test: http://localhost:8085/api/jobs/1, http://localhost:8085/swagger-ui.html, the Postman collection.

| What you see | Why | What to do |
| --- | --- | --- |
| `503 Service Unavailable` from the gateway right after start | The gateway has not read the registry yet, or the service is not registered | Wait 10–30 s, check the Eureka dashboard. |
| Every other `GET /api/candidates/1` is 404 | Each Candidat instance has its own H2 database | Create the candidate on 8081 **and** 8091 (directly on each port). |
| Job does not start: `Communications link failure` | MySQL is not on port 3306 | XAMPP may use another port (3307): run Job with `--spring.datasource.url=jdbc:mysql://localhost:3307/job_db`. |
| In the unified Swagger, *Try it out* calls `localhost:8081`, not the gateway | `OpenApiConfig` of Candidat/Job declares `http://localhost:<port>` as the server | Normal for this workshop; to go through the gateway, use Postman. |

---

<div align="center">

# Chapter 4 — Service Discovery and Observability

**Distributed Web Architecture (AWD)** · ESPRIT School of Engineering · 4th-year Computer Engineering · 2026–2027

[![Module](https://img.shields.io/badge/module-AWD-7E0C6E)](https://github.com/badi3a/AWD-Training)
[![Chapter](https://img.shields.io/badge/chapter-04-A5559A)](#chapter-4--service-discovery-and-observability)
[![Topic](https://img.shields.io/badge/topic-Service%20Discovery-CB9EC5)](#what-this-chapter-covers)
[![Eureka](https://img.shields.io/badge/Spring%20Cloud-Netflix%20Eureka-6DB33F?logo=spring&logoColor=white)](#eureka-in-a-nutshell)
[![Actuator](https://img.shields.io/badge/Spring%20Boot-Actuator-6DB33F?logo=springboot&logoColor=white)](#observability-with-spring-boot-actuator)

</div>

---

## Why this chapter?

In Chapter 3, JobBoard was decomposed **by business domain** into autonomous services, each with its own database.
On paper, the target architecture is clear. In practice, a first question arises as soon as two services must talk:
Candidature needs Candidat and Job, **but where are they?** In the cloud, an address is never stable: a container is recreated,
an instance is added under load, a crashed service restarts elsewhere.

A second question follows immediately: once a request crosses four or five services, **how do we see what is happening inside each of them?**

This chapter answers both questions. Services **register** with a discovery server and **find each other by name**, never by IP.
Each service **exposes its health**, so that a failing instance is detected and no longer receives traffic.

---

## Learning outcomes

By the end of this chapter, students will be able to:

1. **Explain** the role of a discovery server and the limits of hard-coded IP addresses in the cloud.
2. **Describe** the life cycle of an instance: registration, heartbeat, lease expiry and eviction.
3. **Distinguish** client-side discovery from server-side discovery.
4. **Analyse** the REST exchanges between microservices and the Eureka server.
5. **Interpret** the Eureka dashboard, including self-preservation mode.
6. **Justify** the need for observability: logs, metrics and traces.
7. **Use** Spring Boot Actuator: the `/health`, `/info` and `/metrics` endpoints.
8. **Connect** Actuator to Eureka so that an unhealthy instance is no longer offered to other services.

---

## What this chapter covers

| # | Section | Key ideas |
| --- | --- | --- |
| 1 | Why? | Unstable addresses, scaling, failures, *N × (N − 1)* hard-coded URLs |
| 2 | Architecture | Registry, provider, consumer · client-side vs server-side discovery · Eureka, Consul, ZooKeeper, Kubernetes |
| 3 | Eureka | Server and clients, logical names, the REST API, polyglot clients (Node.js, Python), the dashboard |
| 4 | Life cycle | Register, heartbeat (30 s), lease (90 s), eviction, local cache, failure scenario, self-preservation |
| 5 | Observability | Why it becomes mandatory, the three pillars: logs, metrics, traces |
| 6 | Spring Boot Actuator | Endpoints, `/actuator/health`, custom health indicators, liveness and readiness, link with Eureka |
| 7 | Good practices | Naming, securing Actuator, highly available Eureka, common pitfalls |

---

## JobBoard with Eureka: the architecture

```mermaid
flowchart TB
    E["Eureka Server<br/>:8761"]
    subgraph Spring Boot
        C["Candidat<br/>:8081"]
        J["Job<br/>:8082"]
        A["Candidature<br/>:8085"]
    end
    M["Meeting<br/>Node.js · :8083"]
    N["Notification<br/>Python · :8084"]

    C -- "register + heartbeat" --> E
    J -- "register + heartbeat" --> E
    M -- "register + heartbeat" --> E
    N -- "register + heartbeat" --> E
    A -- "fetch registry (cache)" --> E
    A == "direct HTTP call" ==> C
    A == "direct HTTP call" ==> J
```

| Service | Technology | Port | Name in Eureka | Eureka client |
| --- | --- | --- | --- | --- |
| **Eureka Server** | Spring Boot (Spring Cloud Netflix) | 8761 | — | `spring-cloud-starter-netflix-eureka-server` |
| **Candidat** | Spring Boot · H2 | 8081 | `CANDIDAT` | `spring-cloud-starter-netflix-eureka-client` |
| **Job** | Spring Boot · MySQL | 8082 | `JOB` | `spring-cloud-starter-netflix-eureka-client` |
| **Meeting** | Node.js / Express | 8083 | `MEETING` | `eureka-js-client` |
| **Notification** | Python / FastAPI | 8084 | `NOTIFICATION` | `py-eureka-client` |

> **Rule of thumb:** Eureka is a **registry, not a proxy**. Services register, send a heartbeat every 30 s and fetch the registry,
> then call each other **directly**. No business request ever goes through Eureka.

---

## Eureka in a nutshell

| Step | What happens |
| --- | --- |
| **① Register** | At start-up, a service sends its logical name, IP, port and status (`UP`) to Eureka. |
| **② Heartbeat** | Every 30 s, the service renews its lease. Without a heartbeat for 90 s, the lease expires and the instance is evicted. |
| **③ Fetch registry** | The consumer downloads the registry once, then only the changes (delta) every 30 s, and keeps it in a **local cache**. |
| **④ Direct call** | Spring Cloud LoadBalancer picks an instance from the cache (round robin by default) and the call goes straight to it. |

Detecting a failure takes **minutes, not seconds** (lease expiry, eviction task, client caches).
The caller must protect itself: short timeouts, retry on another instance, circuit breaker.

When fewer than **85 %** of the expected heartbeats arrive, Eureka enters **self-preservation mode** and stops evicting instances:
it assumes a network partition rather than the death of every service. Keep it enabled in production.

---

## Observability with Spring Boot Actuator

| Pillar | Question it answers | Typical tools |
| --- | --- | --- |
| **Logs** | What happened? | ELK, Loki |
| **Metrics** | How is the system behaving? | Micrometer, Prometheus, Grafana |
| **Traces** | Where did this request go? | Micrometer Tracing, Zipkin, OpenTelemetry |

Minimal Actuator configuration used in the workshop (`application.properties` of the Job service):

```properties
# Expose the health, info and metrics endpoints (only health is exposed by default)
management.endpoints.web.exposure.include=health,info,metrics

# Show the details of each component in /health (db, diskSpace, ping…)
management.endpoint.health.show-details=always

# Publish the /health status to Eureka (Job goes DOWN if its database fails)
eureka.client.healthcheck.enabled=true

# Publish the info.* properties in /actuator/info (disabled by default)
management.info.env.enabled=true

# Content returned by /actuator/info
info.app.name=Job
info.app.version=1.0.0
info.app.description=Job offers microservice
```

> **Try it:** stop MySQL, open `http://localhost:8082/actuator/health` (`db` is `DOWN`), wait about 30 s and reload the Eureka dashboard:
> `JOB` is now `DOWN` and is no longer offered to the other services.

---

## Workshop — Implementing the Eureka server

| Part | Work | Where |
| --- | --- | --- |
| **1** | Create the Eureka server (`@EnableEurekaServer`, port 8761) and open its dashboard | In class |
| **2** | Register **Candidat** and **Job** as Eureka clients, run several instances of Candidat on different ports | In class |
| **3** | Register **Meeting** (Node.js, `eureka-js-client`) and **Notification** (Python, `py-eureka-client`) in the same server | In teams |
| **Bonus** | Add a `/health` endpoint to Meeting and Notification · discover `CANDIDAT` through Eureka instead of a hard-coded URL | In teams |

Deliverables per team:

- a working **Eureka server**;
- **CANDIDAT, JOB, MEETING and NOTIFICATION** visible at the same time in the dashboard;
- **at least two instances** of Meeting or Notification on different ports;
- a **screenshot of the dashboard** in the team README;
- the project pushed to **GitHub**, with the names of the team members.

> **Tip:** start the Eureka server first, then Candidat and Job, then Meeting and Notification.
> A service may take up to 30 s to appear in the dashboard.

---

## Resources in this branch

| Resource | Description |
| --- | --- |
| `eureka-server/` | Spring Boot Eureka server (port 8761) |
| `candidat-service/` | Candidat microservice registered as an Eureka client, with Actuator |
| `job-service/` | Job microservice registered as an Eureka client, with Actuator |
| `meeting-service/` | Meeting microservice (Node.js / Express), starting point for Part 3 |
| `notification-service/` | Notification microservice (Python / FastAPI), starting point for Part 3 |

Course slides, workshop brief, the "Service Discovery" and "Observability" pages and the chapter quiz:
on the ESPRIT Blackboard space of the module.

---

## Previous and next

- ⬅ [Chapter 3 — Migrating to Microservices](https://github.com/badi3a/AWD-Training/tree/Chapter_03)
  · video: [Microservices architecture](https://youtu.be/iTa7LFezcSU)
- 🏠 [Module home page (main branch)](https://github.com/badi3a/AWD-Training)
- ➡ Chapter 5 — API Gateway and centralised configuration *(coming soon)*

---

## Main references

- S. Newman, *Building Microservices*, 2nd ed., O'Reilly, 2021.
- C. Richardson, *Microservices Patterns*, Manning, 2018 · microservices.io: *Service registry*, *Client-side discovery*, *Server-side discovery*.
- C. Sridharan, *Distributed Systems Observability*, O'Reilly, 2018.
- C. Majors, L. Fong-Jones & G. Miranda, *Observability Engineering*, O'Reilly, 2022.
- Spring Cloud Netflix reference documentation — *Service Discovery: Eureka Clients* and *Eureka Server*.
- Spring Boot reference documentation — *Production-ready Features* (Actuator).
- Netflix Eureka wiki — *Eureka REST operations* · *Server Self Preservation Mode*, github.com/Netflix/eureka.

---

## Instructor

<table>
  <tr>
    <td width="140" align="center" valign="top">
      <img src="https://avatars.githubusercontent.com/u/12083408?s=240&v=4" alt="Dr. Badia Bouhdid" width="120">
    </td>
    <td valign="top">
      <h3>Dr. Badia Bouhdid</h3>
      <p>
        Lecturer at <b>ESPRIT School of Engineering</b>, in charge of the
        <b>Distributed Web Architecture (AWD)</b> module for 4th-year Computer Engineering students.
      </p>
      <p>
        Teaching focus: software architecture, distributed systems, REST APIs and microservices,
        through problem-based learning and a single running example, <b>JobBoard</b>.
      </p>
      <p>
        <a href="mailto:badiaa.bouhdid@esprit.tn"><img src="https://img.shields.io/badge/Email-badiaa.bouhdid%40esprit.tn-7E0C6E?logo=gmail&logoColor=white" alt="Email"></a>
        <a href="https://www.linkedin.com/in/badiabouhdid"><img src="https://img.shields.io/badge/LinkedIn-badiabouhdid-0A66C2?logo=linkedin&logoColor=white" alt="LinkedIn"></a>
        <a href="https://github.com/badi3a"><img src="https://img.shields.io/badge/GitHub-badi3a-181717?logo=github&logoColor=white" alt="GitHub"></a>
      </p>
    </td>
  </tr>
</table>

<div align="center">
<sub>Enjoy the journey into distributed systems.</sub>
</div>