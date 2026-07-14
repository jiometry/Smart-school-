# Phase 4: API Design — Smart School Connect
## Enterprise REST & Live Gateway API Specification

This document defines the complete, production-ready API specification for **Smart School Connect**. It details endpoint structures, authentication mechanisms, data synchronization routes, query capabilities (filtering/sorting/pagination), rate limiting strategies, and real-time streaming contracts.

---

## 1. Global API Configuration & Architectural Design

The API acts as the secure gateway connecting our Android application and responsive Web Admin Panel to our backend microservices.

### Versioning
To maintain backward compatibility during feature rollouts and mobile application updates, the API enforces path-based versioning:
- **Production Base URL**: `https://api.smartschoolconnect.com/v1/`
- **Beta Base URL**: `https://api-beta.smartschoolconnect.com/v1/`

### Global HTTP Headers
All API clients must attach the following headers to incoming requests:
```http
Content-Type: application/json
Accept: application/json
X-Tenant-ID: <Tenant-UUID>          # Identifies the active multi-tenant school instance
X-Device-ID: <Device-UUID>          # Hardware identifier for device registration
X-App-Version: 1.0.4                # Used to track legacy clients and trigger auto-update alerts
```

### Standard Error Response Format
To ensure consistent client-side handling, every error response returns a structured JSON payload with HTTP status codes matching RFC standards:

```json
{
  "success": false,
  "error": {
    "code": "VALIDATION_FAILED",
    "message": "The request payload contains invalid fields.",
    "timestamp": "2026-07-14T09:15:30Z",
    "details": [
      {
        "field": "email",
        "issue": "Please enter a valid email address matching domain constraints."
      }
    ]
  }
}
```

Common Error Codes:
- `UNAUTHORIZED`: Provided authorization token is missing, expired, or tampered with.
- `FORBIDDEN`: User authenticated successfully but lacks RBAC permissions for the target operation.
- `RESOURCE_NOT_FOUND`: Specified ID does not exist in the tenant's database.
- `RATE_LIMIT_EXCEEDED`: Active client has exceeded the defined requests-per-minute window.
- `OFFLINE_SYNC_CONFLICT`: Sync payload timestamp is older than current server data state.

---

## 2. Authentication & Session API

Secure session state management uses a dual-token JWT architecture (Short-lived Access Token + Cryptographically Signed Refresh Token).

### 1. Authenticate / Login (`POST /v1/auth/login`)
Handles multi-role authentication.

**Request Payload**:
```json
{
  "email": "teacher.smith@tenant1.com",
  "password": "SecurePassword123!",
  "device_id": "9a3f2b60-4e2a-11ed-b878-0242ac120002",
  "device_name": "Pixel 7 Pro",
  "os_version": "Android 14"
}
```

**Success Response (HTTP 200 OK)**:
```json
{
  "success": true,
  "data": {
    "user_id": "4a7b524c-9f7c-48c0-82cb-2be96cf5d9f0",
    "role": "TEACHER",
    "first_name": "John",
    "last_name": "Smith",
    "tenant_id": "8b08709d-cb9a-4c28-98f5-ff753ef05d1a",
    "access_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refresh_token": "def50200cf547bd9fb7a...",
    "expires_in": 3600, // 1 hour expiration
    "mfa_required": false
  }
}
```

### 2. Token Refresh (`POST /v1/auth/refresh`)
Issues a fresh Access Token using the database-tracked Refresh Token.

**Request Payload**:
```json
{
  "refresh_token": "def50200cf547bd9fb7a...",
  "device_id": "9a3f2b60-4e2a-11ed-b878-0242ac120002"
}
```

**Success Response (HTTP 200 OK)**:
```json
{
  "success": true,
  "data": {
    "access_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refresh_token": "def50200cf547bd9fb7b...", // Rotated refresh token (one-time use)
    "expires_in": 3600
  }
}
```

---

## 3. Core Academic & Attendance APIs

Optimized APIs used by teachers for logging states and retrieved dynamically by parents/students.

### 1. Retrieve Students List (`GET /v1/classes/{class_id}/students`)
Supports pagination, sorting, and dynamic search.

**Query Parameters**:
- `page`: Page index (default `1`)
- `limit`: Number of items (default `50`, maximum `200`)
- `sort_by`: Field name (e.g., `roll_number`, `first_name`)
- `order`: `ASC` or `DESC` (default `ASC`)
- `search`: Match string (names, roll numbers)

**Success Response (HTTP 200 OK)**:
```json
{
  "success": true,
  "data": {
    "students": [
      {
        "id": "e4f8d9b1-0e78-43d9-a292-cc7ee46d03f0",
        "roll_number": 1,
        "first_name": "Alice",
        "last_name": "Johnson",
        "gender": "Female",
        "admission_number": "ADM-2026-0091"
      }
    ],
    "pagination": {
      "total_records": 32,
      "current_page": 1,
      "total_pages": 1,
      "limit": 50
    }
  }
}
```

### 2. Batch Record/Sync Attendance (`POST /v1/attendance/sync`)
Enables transactional logging of class-wide attendance. Works seamlessly with local SQLite sync pipelines.

**Request Payload**:
```json
{
  "class_id": "7a8b9c0d-1e2f-3a4b-5c6d-7e8f9a0b1c2d",
  "date": "2026-07-14",
  "records": [
    {
      "student_id": "e4f8d9b1-0e78-43d9-a292-cc7ee46d03f0",
      "status": "PRESENT",
      "remarks": ""
    },
    {
      "student_id": "b0a1c2d3-4e5f-6a7b-8c9d-0e1f2a3b4c5d",
      "status": "ABSENT",
      "remarks": "Fever, parent submitted medical notice"
    }
  ]
}
```

**Success Response (HTTP 207 Multi-Status / HTTP 200 OK)**:
```json
{
  "success": true,
  "data": {
    "synced_records_count": 2,
    "conflicts_resolved": 0,
    "timestamp": "2026-07-14T09:16:12Z"
  }
}
```

---

## 4. Live Telemetry & Bus Tracking APIs

Powering low-latency GPS updating and geofenced ETA calculations.

### 1. Ingest GPS Telemetry (`POST /v1/transport/telemetry`)
High-frequency driver-app tracking endpoint. Uses lightweight arrays to batch points if offline queuing occurred.

**Request Payload**:
```json
{
  "vehicle_id": "c1f8a7e0-1c32-4d23-9c88-6625ad0be8e0",
  "telemetry_points": [
    {
      "latitude": 12.971598,
      "longitude": 77.594562,
      "bearing": 180.50,
      "speed": 45.20,
      "recorded_at": "2026-07-14T09:15:20Z"
    },
    {
      "latitude": 12.972102,
      "longitude": 77.594712,
      "bearing": 181.10,
      "speed": 47.50,
      "recorded_at": "2026-07-14T09:15:25Z"
    }
  ]
}
```

**Success Response (HTTP 202 Accepted)**:
*Uses HTTP 202 because telemetry data is handed off asynchronously to high-speed Redis memory blocks for live WebSocket pub/sub propagation.*
```json
{
  "success": true,
  "message": "Telemetry points accepted for propagation."
}
```

### 2. Fetch Active Bus Route (`GET /v1/transport/routes/{route_id}/tracking`)
Returns active driver details, route path geometries, stops, and current live GPS cache.

**Success Response (HTTP 200 OK)**:
```json
{
  "success": true,
  "data": {
    "route_id": "9c118671-bf31-41d3-98fe-0a440cc24bc3",
    "route_name": "North Transit Line 3",
    "driver_name": "David Miller",
    "vehicle_plate": "KA-51-EF-8911",
    "stops": [
      {
        "id": "2b3c4d5e-6f7a-8b9c-0d1e-2f3a4b5c6d7e",
        "stop_name": "Royal Residency Main Gate",
        "sequence_order": 1,
        "scheduled_time": "07:30:00",
        "latitude": 12.965412,
        "longitude": 77.601243
      }
    ],
    "live_gps": {
      "latitude": 12.972102,
      "longitude": 77.594712,
      "bearing": 181.10,
      "speed": 47.50,
      "eta_seconds_to_next_stop": 340,
      "updated_at": "2026-07-14T09:15:25Z"
    }
  }
}
```

---

## 5. WebSocket Event Contracts (Real-Time Communication)

Used for instant messaging and real-time telemetry streaming in active UI scopes.

### WebSocket Connection Establishment
- **Secure Endpoint URL**: `wss://gateway.smartschoolconnect.com/ws`
- **Handshake Verification**: Handshake requires a valid query parameter access token: `?token=eyJhbGciOi...` and Tenant ID header.

### 1. Driver Location Updates (Topic: `vehicles:{vehicle_id}:gps`)
Pushed continuously from server to parent devices during active transit trips.

**Payload Structure**:
```json
{
  "event": "gps_update",
  "vehicle_id": "c1f8a7e0-1c32-4d23-9c88-6625ad0be8e0",
  "data": {
    "lat": 12.972102,
    "lng": 77.594712,
    "bearing": 181.1,
    "speed": 47.5,
    "eta_seconds": 340,
    "timestamp": 1784010925000
  }
}
```

### 2. Active Chat Messages (Topic: `chat:{channel_id}`)
Bi-directional channel for instant messaging.

**Payload Structure (Send / Receive)**:
```json
{
  "event": "new_message",
  "channel_id": "8f8b0e7c-8822-48df-ab40-3ef0b78c3b01",
  "message": {
    "id": "e40ffc60-a8d1-419b-bf50-9c29cd08539e",
    "sender_id": "4a7b524c-9f7c-48c0-82cb-2be96cf5d9f0",
    "sender_name": "John Smith (Teacher)",
    "type": "TEXT",
    "content": "Good morning. Please remember the history assignment deadline is tomorrow morning.",
    "attachment_urls": [],
    "timestamp": 1784010985000
  }
}
```

---

## 6. API Rate Limiting, Throttling & Security

To prevent Denial of Service (DoS) attacks and ensure system stability across multi-tenant scopes, our API Gateway (Nginx/Cloudflare) implements strict rate limiting:

### Throttling Tiers
1. **Authentication tier (`/v1/auth/*`)**:
   - Limit: **5 requests per minute** per IP.
   - Mechanism: Strict sliding window. Exceeding triggers automated lockouts (HTTP 429 Too Many Requests) and logs IP telemetry for security audits.
2. **Standard API Operations (`/v1/attendance/*`, `/v1/classes/*`)**:
   - Limit: **60 requests per minute** per User Token.
3. **High-Frequency GPS Ingestion (`/v1/transport/telemetry`)**:
   - Limit: **20 requests per minute** per Registered Vehicle Token. (Driver App buffers updates locally if network delays trigger rapid catching-up uploads).

### Security Header Compliancy
Our API enforces standard security protection policies returned on every response:
```http
Strict-Transport-Security: max-age=63072000; includeSubDomains; preload
X-Frame-Options: DENY
X-Content-Type-Options: nosniff
Referrer-Policy: strict-origin-when-cross-origin
Content-Security-Policy: default-src 'none'; frame-ancestors 'none';
```

---

## 7. Verification and Analysis of Phase 4

### 1. Consistency Verification (with Phase 2 & 3)
- Real-time coordinates in telemetry payload map perfectly onto the double-precision values modeled in our SQL `gps_telemetry` tables.
- Authentication parameters (including Argon2/MFA properties) represent the payload structure processed via PostgreSQL `users` accounts.
- WebSocket payloads integrate directly into our Local SQLite chat database models.

### 2. Identification of Security Issues & Mitigations
- *Issue*: Malicious user hijacking WebSocket connections to listen to other school classes or buses.
  - **Mitigation**: WebSocket gateway enforces authorization checks at the subscription level. When a client attempts to subscribe to `vehicles:{vehicle_id}:gps`, the gatekeeper validates that the authenticated student/parent is explicitly allocated to that transport route (`student_transport` table). Any invalid subscription attempts terminate the WebSocket connection instantly.

### 3. Identification of Scalability Issues & Mitigations
- *Issue*: Deep, paginated SQL queries (e.g., query page 10,000) causes heavy relational index scans on Postgres.
  - **Mitigation**: Implement **Cursor-Based Pagination** (using an encoded cursor base64 of the ID or unique sequential timestamp) instead of Offset-Based pagination for high-volume logs like `audit_logs` or historic `gps_telemetry`.

### 4. Identification of Performance Bottlenecks & Mitigations
- *Issue*: Large payload size of HTTP JSON responses for school timetables or chat lists.
  - **Mitigation**: Enable standard GZIP and Brotli payload compression on our API Gateway, reducing transfer payload sizes by up to 75%.

### 5. Suggested API Design Improvements
- Introduce **GraphQL Schema Stitching** for the Admin panel: Combine school metrics, fee collection statistics, and roster totals into a single GraphQL query, avoiding multiple round-trip latencies over mobile networks.

---

## 8. Next Steps & Phase 5 Transition

The API Design and REST/WebSocket contracts are finalized. We are ready to transition to **Phase 5: Authentication** to build robust authentication flows, secure biometrics setups, token rotations, and multi-tenant authentication logic in our application files.

*Awaiting approval to proceed to Phase 5.*
