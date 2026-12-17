cd path\to\Food-Waste-Management-App# Smart Food Waste Management & Donation System

A beginner-friendly Spring Boot MVP that connects food donors with NGOs. It uses a conventional **Controller → Service → Repository → Entity** structure, MySQL, and a small browser interface. It intentionally avoids security frameworks, Docker, microservices, and messaging infrastructure.

## Requirements

- Java 17 or newer
- Maven 3.6+
- MySQL 8+ running on `localhost:3306`

## Project layout

```text
src/main/java/com/foodwaste/
├── controller/       # REST endpoints and centralized API error handling
├── dto/              # Validated request and response objects
├── entity/           # JPA entities and enums
├── exception/        # Simple application exceptions
├── repository/       # Spring Data JPA repositories
├── service/          # Donation and registration workflows
└── FoodDonationApplication.java
src/main/resources/
├── application.properties
├── schema.sql
└── static/           # Login/register and separate donor/NGO dashboards
```

## Run locally

1. Create the database in MySQL:

   ```sql
   CREATE DATABASE food_donation_db;
   ```

2. Set database credentials if needed. The default configuration uses MySQL user `root` with an empty password:

   ```bash
   export DB_USERNAME=root
   export DB_PASSWORD=your_mysql_password
   ```

   The JDBC URL and defaults are in `src/main/resources/application.properties`.

3. Start the app from the project directory:

   ```bash
   mvn spring-boot:run
   ```

   `schema.sql` creates the original tables and inserts demo data on startup. Hibernate updates the schema to add the `users` table and profile links. Open [http://localhost:8080](http://localhost:8080) to register or log in. A donor/NGO registering with a seeded profile's email links to that profile.

4. Build and run tests:

   ```bash
   mvn test
   ```

## Data model

- **Donor**: name, organization type (`RESTAURANT`, `HOSTEL`, `HOTEL`, `EVENT`), phone, email, address.
- **NGO**: name, contact person, phone, email, address.
- **User**: name, unique email, password, role (`DONOR` or `NGO`), phone, address. Demo passwords are stored as plain text to keep authentication easy to explain; this is not suitable for production.
- **Donation**: donor, food details, quantity in kg, pickup location, expiry, status, and creation time. Donation statuses are `AVAILABLE`, `REQUESTED`, `ACCEPTED`, `COLLECTED`.
- **CollectionRequest**: donation, NGO, request status (`PENDING`, `ACCEPTED`, `REJECTED`, `COLLECTED`), and request time.

## REST API

All endpoints are under `/api`. JSON request/response bodies use enum values in uppercase. Dates use ISO local date-time format, for example `2026-12-18T18:30:00`.

| Method | Endpoint | Purpose | Success |
|---|---|---|---|
| `POST` | `/api/auth/register` | Register a donor or NGO account and profile | `201 Created` |
| `POST` | `/api/auth/login` | Sign in and start a session | `200 OK` |
| `POST` | `/api/auth/logout` | End the current session | `204 No Content` |
| `POST` | `/api/donations` | Donor posts food (starts as `AVAILABLE`) | `201 Created` |
| `GET` | `/api/donations/available` | NGO lists unexpired available food | `200 OK` |
| `POST` | `/api/donations/{id}/request` | NGO requests pickup for a donation | `201 Created` |
| `PUT` | `/api/donations/{id}/status` | Donor accepts, rejects, or marks collected | `200 OK` |
| `GET` | `/api/donations/statistics` | Get current user's donation/collection totals | `200 OK` |
| `GET` | `/api/donations/mine` | Donor lists their own donations | `200 OK` |
| `GET` | `/api/donations/requests/incoming` | Donor lists requests on their donations | `200 OK` |
| `GET` | `/api/donations/requests/mine` | NGO tracks its own requests | `200 OK` |

The API uses a simple server-side `HttpSession` cookie. The browser sends it automatically. For Postman, keep the cookie returned by login and send it with later requests. A missing/invalid login returns `401`; an authenticated user with the wrong role receives `403`.

### Register and log in

```json
{
  "name": "Green Garden Cafe",
  "email": "cafe@example.com",
  "password": "demo-password",
  "role": "DONOR",
  "phone": "555-0101",
  "address": "12 Market Street"
}
```

Use the same shape for an NGO by setting `"role": "NGO"`. Login accepts email and password:

```json
{
  "email": "cafe@example.com",
  "password": "demo-password"
}
```

The successful login response contains `id`, `name`, `email`, and `role`. The session cookie authenticates API requests; never pass a role or profile ID from the browser as authorization.

### Post a donation (DONOR)

`POST /api/donations` (expiry must be in the future)

```json
{
  "foodName": "Fresh vegetable curry",
  "foodType": "VEG",
  "quantityKg": 8.5,
  "pickupLocation": "12 Market Street",
  "expiryTime": "2026-12-18T18:30:00"
}
```

Food type is `VEG` or `NON_VEG`. The response contains the assigned donation ID and `AVAILABLE` status.

### View and request available food

`GET /api/donations/available` returns an array; expired donations are excluded. The browser's Available Food list refreshes every 15 seconds, so expired food disappears while the page is open. Expired donations remain stored for history and statistics.

`POST /api/donations/1/request` needs no request body. The NGO is taken from the signed-in session.

This creates a `PENDING` collection request and changes the donation to `REQUESTED`. A donation can only have one active request at a time.

### Manage the request

`PUT /api/donations/1/status`

Accept a request:

```json
{
  "status": "ACCEPTED"
}
```

Mark an accepted donation collected:

```json
{
  "status": "COLLECTED"
}
```

Reject a pending request:

```json
{
  "status": "REJECTED"
}
```

`REJECTED` is a workflow command, not a donation status: it marks the collection request rejected and returns the donation to `AVAILABLE`. Allowed transitions are `REQUESTED → ACCEPTED → COLLECTED`, or `REQUESTED → REJECTED → AVAILABLE`.

### Statistics

`GET /api/donations/statistics` is scoped to the signed-in user: donors see their own donation totals; NGOs see their request and collection totals.

```json
{
  "totalDonationsCount": 3,
  "totalQuantityKg": 24.5,
  "collectedDonationsCount": 1,
  "collectedQuantityKg": 4.0
}
```

### Errors

Errors use a small JSON body such as `{"error":"Donation 99 was not found"}`. Invalid input returns `400`, missing records return `404`, unauthenticated requests return `401`, wrong-role requests return `403`, and invalid workflow transitions or duplicate unique emails return `409`.

## Demo interface

The static pages at `/`, `/donor-dashboard.html`, and `/ngo-dashboard.html` provide the login/register flow and role-specific dashboards. Dashboard routes redirect to login when the local user record is missing or has the wrong role; the API independently enforces session authorization. Available food refreshes every 15 seconds and when the NGO dashboard becomes visible, so expired donations disappear while the page is open.
