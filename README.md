# ChargeQueue – Intelligent EV Charging Discovery, Navigation & Resource Allocation Platform

ChargeQueue is a full-stack EV charging discovery, battery-aware route planning, slot reservation, and priority queue management platform built with **Java 21**, **Spring Boot 3.x**, **MySQL 8.x**, **HTML5/CSS3/Vanilla JavaScript**, and **Leaflet.js (OpenStreetMap, Nominatim, OSRM)**.

> **Sample Data Notice:** The 11 initial Tamil Nadu charging hubs (Chennai, Coimbatore, Madurai, Tiruchirappalli, Salem, Erode, Tirunelveli, Vellore, Thanjavur, and Kanyakumari) are clearly marked as `[Sample]` demonstration records (`is_sample_data = true`).

---

## 1. Prerequisites
- **Java 21+**
- **Apache Maven 3.8+**
- **MySQL 8.x** running on `localhost:3306`

---

## 2. Database Setup
1. Ensure MySQL 8 is running.
2. Run the schema script (or let Spring Boot Hibernate `ddl-auto: update` create tables automatically when `createDatabaseIfNotExist=true` is enabled):
   ```sql
   SOURCE database/schema.sql;
   ```
3. Optional SQL sample data script is also available at `database/sample-data.sql` (and `DataInitializer.java` automatically seeds roles, demo users, and the 11 Tamil Nadu sample stations on first boot when `SEED_DEMO_DATA=true`).

---

## 3. Configuration
Copy `.env.example` to `.env` (or export environment variables):
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/chargequeue?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="your_long_256bit_secret_key_for_chargequeue"
```

---

## 4. Build, Test & Run
Run the automated test suite (uses H2 in MySQL mode for isolated test execution):
```powershell
mvn test
```

Start the Spring Boot application connected to MySQL:
```powershell
mvn spring-boot:run
```

Open your browser at: **http://localhost:8080**

### Seeded Demo Accounts
- **EV Driver:** `driver@chargequeue.in` / `Driver@123`
- **Administrator:** `admin@chargequeue.in` / `Admin@123`

---

## 5. Key Implemented Modules & Algorithms
- **Authentication & RBAC:** BCrypt password hashing + stateless JWT (`ROLE_DRIVER`, `ROLE_ADMIN`).
- **Interactive Tamil Nadu Map:** Manual click-to-select pin, draggable marker, Nominatim search + local Tamil Nadu fallback, and optional browser GPS.
- **Haversine + OSRM Routing:** Straight-line radius filtering paired with OSRM driving distance/geometry and graceful fallback.
- **Weighted Recommendation Engine:** Configurable weights across distance, availability, compatibility, charging speed, waiting time, and cost, with human-readable explanations.
- **Concurrency-Safe Slot Booking:** `@Transactional` + `PESSIMISTIC_WRITE` row locking prevents double-booking under simultaneous requests.
- **Priority Queue Scheduler:** MySQL-persisted waiting queue scored by battery urgency, waiting-time aging, and energy requirement, with connector-compatible allocation when chargers become free.
