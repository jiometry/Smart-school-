# Phase 2: System Architecture — Smart School Connect
## Enterprise-Grade ERP Ecosystem Architecture Blueprint

This document defines the comprehensive system architecture for **Smart School Connect**, an enterprise-grade, multi-tenant School ERP ecosystem designed to support thousands of schools and millions of users.

---

## 1. Architectural Style & Design Patterns

We adopt a highly disciplined, decoupled, and testable architecture combining **Clean Architecture**, **MVVM (Model-View-ViewModel)**, and **Domain-Driven Design (DDD)** principles.

```
       +-------------------------------------------------------------+
       |                     PRESENTATION LAYER                      |
       |  [Jetpack Compose Views] <--> [ViewModels / UI State]       |
       +------------------------------+------------------------------+
                                      |
                                      | Uses (UDF / State Flows)
                                      v
       +-------------------------------------------------------------+
       |                        DOMAIN LAYER                         |
       |  [Use Cases / Interactors] <--> [Domain Models / Rules]      |
       +------------------------------+------------------------------+
                                      |
                                      | Implements / Calls
                                      v
       +-------------------------------------------------------------+
       |                         DATA LAYER                          |
       |  [Repository Pattern]                                       |
       |       /                \                                    |
       |      v                  v                                   |
       | [Local Source]   [Remote Source]                            |
       | (Room Database)  (Retrofit/Ktor HTTP & WebSockets)          |
       +-------------------------------------------------------------+
```

### Clean Architecture Layers

1. **Presentation Layer (UI/UX)**:
   - **Framework**: Jetpack Compose (Kotlin) for mobile; React (TypeScript) for Web Admin.
   - **State Management**: Unidirectional Data Flow (UDF). ViewModels expose read-only `StateFlow<UiState>` and receive user inputs as intent-based Events/Actions.
   - **Responsibilities**: Renders UI, handles user input, executes visual transitions/animations, respects Edge-to-Edge display and system safe insets.

2. **Domain Layer (Core Business Rules)**:
   - **Purity**: A pure Kotlin module with absolutely zero dependencies on Android libraries, databases, or network frameworks.
   - **Components**:
     - **Use Cases / Interactors**: Single-responsibility components (e.g., `GetStudentAttendanceUseCase`, `SubmitAttendanceUseCase`) that contain core orchestration rules.
     - **Domain Entities**: Rich domain models representing business objects (e.g., `Student`, `Teacher`, `ClassRoute`).
     - **Repository Interfaces**: Define contracts for data access, to be implemented by the Data layer.

3. **Data Layer (Persistence & Communication)**:
   - **Repository Implementation**: Coordinates data retrieval from local (cache) and remote (cloud) data sources.
   - **Local Data Source**: Android Room database (SQLite with custom schema, indexes, and relations).
   - **Remote Data Source**: Retrofit/Ktor clients for REST/GraphQL APIs, combined with persistent WebSocket channels for real-time features.
   - **Data Mappers**: Translates Network Data Transfer Objects (DTOs) and Room Entities to Domain Models, preventing database or API changes from breaking UI code.

### SOLID Principles Compliance
- **S (Single Responsibility)**: Each ViewModel manages a single screen's state; each Use Case does one business action; each Repository handles one domain aggregate.
- **O (Open/Closed)**: UI styling and thematic rules use Material Theme tokens. New features can be added by declaring new Use Cases without altering existing business logic.
- **L (Liskov Substitution)**: Use Cases consume interface definitions (e.g., `AttendanceRepository`). Mock repository implementations can seamlessly swap with production repositories for Robolectric unit testing.
- **I (Interface Segregation)**: Repository interfaces are granular and cohesive (e.g., separating `ChatRepository` from `PaymentRepository`).
- **D (Dependency Inversion)**: ViewModels depend on Use Cases, which depend on Repository *interfaces* rather than concrete SQL/Network implementations. These dependencies are injected via constructor injection.

---

## 2. Modularization Strategy

For scalability, build speeds, and team isolation, the system is organized as a multi-module Gradle project:

```
                                  +------------+
                                  |    :app    |
                                  +------+-----+
                                         |
            +----------------------------+----------------------------+
            |                            |                            |
            v                            v                            v
  +------------------+         +------------------+         +------------------+
  |  :feature:auth   |         | :feature:tracking|         |  :feature:chat   |
  +--------+---------+         +--------+---------+         +--------+---------+
           |                            |                            |
           +----------------------------+----------------------------+
                                         |
            +----------------------------+----------------------------+
            |                            |                            |
            v                            v                            v
  +------------------+         +------------------+         +------------------+
  |   :core:network  |         |  :core:database  |         |   :core:model    |
  +------------------+         +------------------+         +------------------+
```

### Module Breakdown & Dependencies

1. **`:app`**:
   - The shell module. Handles application initialization (Firebase App Check, crash reporting), Navigation routing graphs, dependency injection setups, and global theme configurations.
2. **`:feature:*` (e.g., `:feature:auth`, `:feature:attendance`, `:feature:tracking`, `:feature:chat`)**:
   - Feature modules containing Jetpack Compose views, localized ViewModels, and local Use Cases.
   - Feature modules depend on `:core` modules, but never on other `:feature` modules directly (preventing circular dependencies).
3. **`:core:model`**:
   - Shared business model entities used across features.
4. **`:core:network`**:
   - Encapsulates network operations, OAuth2 token refreshing, SSL/Certificate Pinning, WebSockets, rate limit handling, and API client initializations.
5. **`:core:database`**:
   - House of Room Database configurations, migrations, DAOs, and data synchronization helpers.
6. **`:core:designsystem`**:
   - Material Design 3 tokens, shared colors, professional typography pairings, standard buttons, dialogs, loaders, and accessibility helpers.

---

## 3. Data Flow & Communication Patterns

Unidirectional Data Flow (UDF) is strictly enforced to guarantee predictable application states, single sources of truth, and seamless offline updates:

```
[User Action] ---> [UI Intent / Event] ---> [ViewModel]
                                                 |
                                                 v
[UI State Flow] <--- [Domain Use Case] <--- [Repository Cache / API Sync]
```

### Network Communication Protocols
- **REST APIs**: Used for resource-heavy operations like document downloads, student registrations, fee collection reporting, and bulk configurations.
- **GraphQL APIs (Optional Layer)**: Tailored for the Web Admin dashboard to dynamically query sparse, nested statistics without multiple HTTP rounds (e.g., fetching a student list with complex nested grades, fee histories, and attendance rates).
- **WebSockets / Server-Sent Events (SSE)**: Configured for real-time messaging, typing indicators, active call alerts, and live transit location telemetry.
- **gRPC**: Evaluated for microservice-to-microservice communication in the backend infrastructure to achieve sub-millisecond latencies and low overhead.

---

## 4. Offline-First & Synchronization Architecture

Offline usability is a first-class citizen in Smart School Connect, especially in areas with unstable connectivity. 

### Database Synchronization Flow
The app maintains a local Room Database as its **single source of truth** for all visual components.

```
       [Write Request] ---> [Room Database] ---> Update UI Immediately
                                   |
                         (Triggers Sync Request)
                                   v
                       [Sync Queue / Outbox DAO]
                                   |
                   (Enqueued to Jetpack WorkManager)
                                   v
                       [WorkManager SyncWorker]
                                   |
                      +------------+------------+
                      |                         |
               (Network Online)         (Network Offline)
                      |                         |
                      v                         v
               [Push to Backend]          Retries with Exponential Backoff
                      |
                      v
             [Clear Sync Queue]
```

### State Cache & Outbox Pattern
1. **Reads**: UI always queries the local Room database via Flow. When the database updates, the UI automatically recomposes with the fresh data stream.
2. **Writes**: When a user creates data (e.g., a teacher submits attendance offline), the app writes directly to Room AND appends a serialized event to a local `SyncQueue` / `Outbox` table.
3. **Background Syncing**: The app enqueues a `SyncWorker` using **Jetpack WorkManager** with connectivity constraints.
   - **Connectivity Constraints**: `NetworkType.CONNECTED`.
   - **Retry Policy**: Exponential backoff (`BackoffPolicy.EXPONENTIAL`).
   - **Process**: When connectivity is restored, the `SyncWorker` reads pending changes from the `Outbox`, pushes them to the server via transactional REST endpoints, and upon receiving an HTTP 200 OK, deletes the corresponding events from the `Outbox`.

### Conflict Resolution Matrix
When offline edits conflict with modifications on the server, the system applies strict rules:
- **Attendance**: **Merge / Last Write Wins (LWW)** with a server-validated timestamp.
- **Fees/Payments**: **Server Priority**. Any transactional state modification requires active network authorization; payment attempts are fully blocked when offline, only history and invoices can be viewed.
- **Homework / Submissions**: **Merge / Append**. Multiple student attempts or revisions are stored separately to prevent loss of submission records.
- **Shared Data (e.g., Classroom Schedules)**: **Server Priority**. Local schedules are strictly read-only cached variants; they are fully overwritten upon a server sync.

---

## 5. Live Bus Tracking & Telemetry Engine

The school transport module requires low-latency updates, background GPS recording, and minimal battery consumption.

```
+------------------------------------------+
|                 DRIVER DEVICE            |
|                                          |
|  [Foreground Service]                    |
|       |                                  |
|       +--> (Polls FusedLocationProvider) |
|       |                                  |
|       +--> (Batching Queue)              |
|                 |                        |
|                 v                        |
|         [WebSocket Engine]               |
+-----------------+------------------------+
                  |
                  | Send coordinates (JSON / Proto)
                  v
+-----------------+------------------------+
|                 BACKEND API              |
|                                          |
|  [Redis Pub/Sub / WebSocket Server]      |
|       |                                  |
|       +--> (Saves telemetry to DB)       |
|       |                                  |
|       +--> (Calculates Geofence & ETA)   |
+-----------------+------------------------+
                  |
                  | Push notification / live stream
                  v
+-----------------+------------------------+
|                 PARENT DEVICE            |
|                                          |
|  [Google Maps SDK Client]                |
|       |                                  |
|       +--> (Decodes coordinates)         |
|       |                                  |
|       +--> (Smooth marker interpolation) |
+------------------------------------------+
```

### Telemetry Pipeline
1. **Driver App Location Collection**:
   - Uses Android's `FusedLocationProviderClient` wrapped in a robust, sticky `Foreground Service` with a visible notification (respecting Android's background location execution limits).
   - Coordinates are polled every **5 seconds** or when the device moves more than **5 meters**.
2. **Offline Buffer (GPS Queue)**:
   - If the vehicle enters a network blind spot, locations are buffered in an in-memory ring buffer (up to 500 points) or saved to a lightweight Room cache.
   - Once connection resumes, the accumulated queue is flushed as a bulk payload to maintain path integrity.
3. **Transmission Protocols**:
   - When online, coordinates are pushed over a low-overhead WebSockets or MQTT channel in a lightweight binary/JSON format containing: `{vehicleId, latitude, longitude, bearing, speed, timestamp}`.
4. **Geofencing & ETA Calculations**:
   - **Geofencing**: Handled server-side using a high-performance Redis Geospatial index or PostgreSQL/PostGIS. Triggers alerts (SMS/Push Notification) when a bus crosses a 500-meter threshold from a student's stop.
   - **ETA Calculation**: Calculated dynamically combining spatial distances, current velocity, historical route duration, and integration with Mapbox/Google Roads APIs.
5. **UI Rendering (Parent App)**:
   - Google Maps SDK for Android integrates directly with the live telemetry stream.
   - To prevent jittery vehicle icons, the app utilizes **Spherical Linear Interpolation (Slerp)** and Android `ValueAnimator` to animate the bus marker smoothly between coordinates over the 5-second polling interval.

---

## 6. Security & Cryptographic System

Security is integrated natively into every layer of our system architecture, following the Principle of Least Privilege and Zero Trust:

### 1. Data-At-Rest Encryption
- **Encrypted Local Storage**: Local shared settings, OAuth2 JSON Web Tokens (JWT), and authentication details are saved using **Jetpack Security (EncryptedSharedPreferences)**, which utilizes the **Android Keystore System** to hardware-encrypt keys (AES-256-GCM).
- **Database Encryption**: The Room Database is fully encrypted at-rest using **SQLCipher**, with the dynamic decryption key securely generated from the Android Keystore system at runtime.

### 2. Data-In-Transit Security
- **Strict HTTPS/WSS**: Every network boundary enforces TLS 1.3. Cleartext traffic (`HTTP`) is programmatically blocked via network security configurations (`network_security_config.xml`).
- **Certificate Pinning**: Programmatically configured via OkHttp's `CertificatePinner` to prevent Man-in-the-Middle (MitM) attacks, pinning against SHA-256 signatures of our server’s leaf/intermediate certificates.

### 3. Application Integrity & Anti-Tampering
- **Google Play Integrity API**: Validates that network requests originate from our authentic, unmodified app running on a certified Google Play device.
- **Root Detection**: Integrates lightweight, secure integrity checks (verifying the presence of dangerous binaries like `su`, `busybox`, or active Magisk modules) to disable critical payment features on compromised devices.
- **API Rate Limiting**: Token-bucket rate-limiting applied via Nginx/Cloudflare and Redis at the backend level, blocking aggressive scraping of student/teacher profiles.

---

## 7. Cross-Cutting Concerns

For maximum observability, system reliability, and rapid bug resolution, we integrate standard monitoring pipelines:

- **Structured Logging**: Android components utilize a customized Timber tree that routes severe exceptions (Warn, Error, Assert) directly to a remote log aggregation pipeline, keeping local debug logs completely private.
- **Crash Reporting**: Automated, detailed crash captures using **Firebase Crashlytics**. Custom keys (e.g., active user role, current tenant school ID) are tagged to crashes to identify isolated multi-tenant issues.
- **Performance Monitoring**: Integration with Firebase Performance SDK to track slow screen transitions, network latency distributions, and background sync worker efficiencies.
- **Telemetry & Analytics**: Privacy-compliant metrics tracking. Identifiers are anonymized and school performance trends are summarized in aggregate.

---

## 8. Verification and Analysis of Phase 2

As demanded by our architectural mandates, we perform a thorough validation of our proposed design:

### 1. Consistency Verification (with Phase 1)
- The architecture fully supports all functional modules: Live Bus Tracking (using our foreground GPS Telemetry Engine), Offline attendance submission (Outbox syncing), secure Multi-tenant user roles (RBAC with Cryptographic security), and real-time chat (via robust WebSockets).
- Respects the non-functional requirements for extreme performance, offline-first reliability, high security, and high accessibility.

### 2. Identification of Security Issues & Mitigations
- *Issue*: Background GPS spoofing in the Driver App to fake bus paths.
  - **Mitigation**: Driver telemetry records not only the FusedLocation API but also cellular tower cell IDs, network timestamps, and accelerometer telemetry to detect anomalous patterns and flag spoofed GPS inputs.
- *Issue*: Local Room database reverse engineering on rooted devices.
  - **Mitigation**: SQLCipher completely encrypts the SQLite file. The encryption key is dynamically derived from Android's hardware-backed Keystore system, which prevents reading database contents even if a user extracts the physical DB file.

### 3. Identification of Scalability Issues & Mitigations
- *Issue*: Millions of coordinates sent concurrently by thousands of bus drivers during school pickup hours can overwhelm the primary relational database.
  - **Mitigation**: Split the telemetry write pipeline. Bus coordinates are streamed to a high-speed Redis database first, serving as the live tracking cache. Only aggregate trip stats and geofence-crossing alerts are persisted to PostgreSQL.
- *Issue*: Hundreds of thousands of concurrent WebSocket connections from parents watching live bus tracking.
  - **Mitigation**: Use an event-driven architecture with Nginx load balancing to route WebSocket traffic to stateless Node.js/Go connection nodes. Use Redis Pub/Sub to scale WebSocket message broadcasts horizontally.

### 4. Identification of Performance Bottlenecks & Mitigations
- *Issue*: Excessive battery drain on driver devices due to continuous GPS polling and network streaming.
  - **Mitigation**: Batch coordinates locally when battery is low (<20%) and stream them every 15 seconds instead of 5, or fallback to cell-tower/Wi-Fi positioning when moving in straight lines.
- *Issue*: Main-thread UI jank in the Android app when performing database queries for attendance or chat histories.
  - **Mitigation**: Utilize Kotlin Coroutines (`Dispatchers.IO`) in all Use Cases and Room DAOs. Expose records to UI elements strictly as flows to ensure all database reading and mapping occurs off the main thread.

### 5. Suggested Architecture Improvements
- Introduce **Proactive Prefetching**: When a user logs in, prefetch and cache the current day's complete dataset (timetables, homework assignments, user details) to avoid any blank states or lag if connectivity is immediately lost.
- Introduce **Binary Payload Compression**: For large chat transfers or offline sync queues, use GZIP compression or Protobuf payload serialization to minimize bandwidth usage.

---

## 9. Recommended Technology Stack Summary

| Layer | Recommended Technology | Technical Justification |
| :--- | :--- | :--- |
| **Mobile OS** | Android (Min SDK 24, Target SDK 36) | Reaches 95%+ of target user devices with modern Jetpack Compose APIs. |
| **Mobile UI** | Jetpack Compose (M3) | High UI consistency, modern Declarative API, native accessibility. |
| **Mobile Core** | Kotlin Coroutines & Flow | Non-blocking asynchronous flows and native structured concurrency. |
| **Mobile DB** | Room Database + SQLCipher | Offline persistence with hardware-backed file-level encryption. |
| **Mobile Network** | OkHttp + Retrofit / Ktor | Highly configurable HTTP client, custom connection pools, certificate pinning. |
| **Background Jobs** | Jetpack WorkManager | Intelligent scheduling with auto-retry and system-enforced constraints. |
| **Map SDK** | Google Maps SDK for Android | Industry standard, robust marker performance, smooth vector overlays. |
| **Realtime Channel** | WebSockets (via OkHttp/Socket.io) | Low-latency duplex communication for chat and telemetry. |
| **Crashlytics** | Firebase Crashlytics | Instant error reporting, stacktrace deobfuscation, custom metadata tags. |

---

## 10. Next Steps & Phase 3 Transition

The system architecture is now finalized and fully verified against our strict constraints. We are ready to proceed to **Phase 3: Database Design** to model the fully normalized relational and local schemas, draft migration strategies, compile indexing optimizations, and detail secure soft-delete implementations.

*Awaiting approval to proceed to Phase 3.*
