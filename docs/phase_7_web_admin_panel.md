# Phase 7: Web Admin Panel — Smart School Connect
## Responsive SaaS Multi-Tenant Administration Dashboard

This document details the architectural design, frontend technologies, dashboard views, interface components, and performance optimizations for the **Smart School Connect Web Admin Panel**.

---

## 1. Frontend Technology Stack & Architecture

The Web Admin Panel is designed as a secure, responsive, high-performance web application tailored for School Administrators, Principals, Accountants, and Transport Managers.

```
+---------------------------------------------------------------------------------+
|                                PRESENTATION LAYER                               |
|   +-------------------------------------------------------------------------+   |
|   |                      React + TypeScript (Vite.js)                       |   |
|   +------------------------------------+------------------------------------+   |
|                                        |                                        |
|                                        v                                        |
|   +-------------------------------------------------------------------------+   |
|   |         State Management: Redux Toolkit (RTK Query / Global Cache)      |   |
|   +------------------------------------+------------------------------------+   |
|                                        |                                        |
|                                        v                                        |
|   +-------------------------------------------------------------------------+   |
|   |          Design System: Tailwind CSS + Radix UI + Lucide Icons           |   |
|   +------------------------------------+------------------------------------+   |
+----------------------------------------|----------------------------------------+
                                         |
                                         | (Secure HTTPS / WSS)
                                         v
+---------------------------------------------------------------------------------+
|                               BACKEND API SERVICES                              |
|                       REST / GraphQL Multi-Tenant Gateways                      |
+---------------------------------------------------------------------------------+
```

### Technical Stack Selection
- **Core Library**: **React (TypeScript)** with **Vite** for fast HMR (Hot Module Replacement) and optimized production builds.
- **Styling**: **Tailwind CSS** for responsive design, paired with **Radix UI** primitives for accessible, customizable components (WAI-ARIA compliant).
- **Icons**: **Lucide React** for clean, modern, and light SVG-based iconography.
- **State Management & Data Fetching**: **Redux Toolkit (RTK) Query** for auto-caching, polling management, and offline state reconciliation.
- **Data Visualization**: **Recharts** for declarative, responsive, SVG-based dashboards and analytics charts.

---

## 2. Dynamic Analytics Dashboards

The Admin home feed delivers immediate, high-impact visibility into critical tenant metrics, structured across four primary sub-sections:

### 1. Unified Key Performance Indicators (KPIs)
- **Roster Counters**: Total active students, teachers, and non-academic staff.
- **Attendance Rate**: Live daily attendance percentage with comparative indicators from the previous week.
- **Financial Status**: Real-time collections ledger comparing enqueued fees vs. reconciled payments.
- **Transit Telemetry**: Number of active buses currently en route with normal or delayed statuses.

### 2. High-Performance Interactive Charts (Recharts)
- **Attendance Tracking Chart**: A multi-line chart comparing teacher attendance rates vs. student attendance rates over monthly intervals.
- **Revenue Operations Grid**: A stacked bar chart presenting paid, partial, and overdue invoice distributions by grade level.

```
       [DAILY ATTENDANCE RATE COMPARATIVE CHART]
       
  100% |--------------------*---------*----------  <- Teachers
   90% |---*-----*------------------------------  <- Students
   80% |----------------------------------------
       +----------------------------------------
          Mon   Tue   Wed   Thu   Fri   Sat
```

---

## 3. Role & Permission Management Matrix (RBAC & ABAC)

To control user permissions across administrative, accounting, and security staffs, the Admin panel implements a secure, visual **Permission Matrix Control Board**.

### Permission Matrix UI Component
- Admins can create custom administrative sub-roles (e.g., "Assitant Accountant", "Junior Registrar").
- A responsive, dynamic table presents functional domains (Rows) against permission types (Columns: Read, Write, Delete, Audit).
- Changes are submitted in a single bulk transaction and immediately invalidate cache layers on the API gateway.

```
+-------------------------------------------------------+
| ROLE PERMISSION MATRIX: ASSISTANT ACCOUNTANT          |
+----------------------+--------+---------+------+------+
| Domain               | Read   | Write   | Edit | Del  |
+----------------------+--------+---------+------+------+
| Student Profile      |  [X]   |   [ ]   |  [ ] |  [ ] |
| Academic Calendars   |  [X]   |   [ ]   |  [ ] |  [ ] |
| Fee Ledger / Invoices|  [X]   |   [X]   |  [X] |  [ ] |
| Bank Transactions    |  [X]   |   [X]   |  [ ] |  [ ] |
| System Settings      |  [ ]   |   [ ]   |  [ ] |  [ ] |
+----------------------+--------+---------+------+------+
```

---

## 4. Bulk Operations & Reporting Core

To save administrative hours, the panel provides robust data import/export engines equipped with real-time feedback.

### 1. Bulk Student/Teacher Import Engine
- **Supported Formats**: CSV, Excel (`.xlsx`).
- **Validation Pipeline**:
  - Raw files are parsed client-side using `SheetJS` / `PapaParse` to validate column headers, data types, and email formats.
  - A visual **Pre-flight Error Grid** highlights invalid fields (e.g., duplicated email addresses or missing class section IDs) before any records are uploaded to the API.
  - Valid rows are sent in transactional batches (e.g., 100 records per batch) to `/v1/imports/students` with interactive progress trackers.

### 2. Export & Report Generators
- Reports (Attendance records, Fee ledgers, Academic grades) are generated on demand.
- **CSV/Excel Export**: Client-side compiled streams using virtualized memory buffers.
- **PDF Report Card Export**: High-fidelity PDF layout compilation using **pdfmake** or backend Chromium printing services, pre-configured with the school's dynamic branding, headers, and principal signatures.

---

## 5. Security Auditing & Logs Panel

A tamper-proof **Audit Logs Viewer** enables principals and security personnel to review system modifications.

- **Immutable Streams**: Every record contains exact IP coordinates, geo-IP metadata, user agent signatures, and target resource modifications.
- **Differential State View**: Clicking an audit record displays a visual side-by-side JSON diff highlighting precise schema edits:

```json
{
  "resource": "student_fees",
  "action": "UPDATE_DISCOUNT",
  "changed_by": "accounting_user_1",
  "diff": {
    "discount": {
      "before": 0.00,
      "after": 150.00
    }
  }
}
```

---

## 6. Verification and Analysis of Phase 7

### 1. Consistency Verification (with Phase 1-6)
- The Permission Matrix and Role configuration controls map directly onto the RBAC models and tables modeled in Phase 3.
- Audit Log Viewers utilize cursor-paginated APIs specified in Phase 4 to scroll smoothly through millions of records without database load.
- CSV/Excel imports handle the transactional class allocations and student directories required for clean tenant isolation.

### 2. Identification of Security Issues & Mitigations
- *Issue*: Session Hijacking (XSS) in the browser capturing admin JWT credentials.
  - **Mitigation**: Access and Refresh tokens are stored strictly within **HTTP-Only, Secure, SameSite=Strict cookies** instead of localStorage/sessionStorage. This prevents malicious JavaScript blocks from accessing session identifiers.

### 3. Identification of Scalability Issues & Mitigations
- *Issue*: Loading dashboards with hundreds of thousands of student records overloads browser memory.
  - **Mitigation**: Pure virtualized tables (using `@tanstack/react-virtual`) rendering only the active rows currently visible in the screen viewport.

### 4. Identification of Performance Bottlenecks & Mitigations
- *Issue*: Heavy computational load of decoding and charting historical multi-tenant statistical graphs.
  - **Mitigation**: Execute chart calculation algorithms on background **Web Workers**, keeping the main browser UI thread fully responsive for scrolling and interactions.

---

## 7. Next Steps & Phase 8 Transition

The Web Admin Panel structures, analytics, permissions control, and data import pipelines are successfully designed. We are now ready to progress to **Phase 8: Android Application**, where we will construct our core layouts, dynamic dashboards, Google Maps integration, and Room database clients.

*Awaiting approval to proceed to Phase 8.*
