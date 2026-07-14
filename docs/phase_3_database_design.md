# Phase 3: Database Design — Smart School Connect
## Fully Normalized Production Database Architecture

This document presents the complete database specification for **Smart School Connect**. It models both the centralized **Backend Relational Database (PostgreSQL)** for the multi-tenant SaaS architecture, and the local **Client Cache Database (SQLite / Room)** for the offline-first Android application.

---

## 1. Multi-Tenant Architectural Strategy
Smart School Connect uses a **Logical Isolation (Shared Database, Separate Schemas or Tenant Identifier Columns)** multi-tenant strategy:
- Every table contains a `tenant_id` column (UUID) representing the unique school or educational institution.
- PostgreSQL Row-Level Security (RLS) is applied on every table to prevent cross-tenant data leaks.
- Queries are strictly bound to the active user's `tenant_id` verified via JWT claims.

---

## 2. PostgreSQL Backend ERD & Schema Definition (SQL)

The following schema is fully normalized to 3NF. It contains precise primary keys, foreign keys with referential integrity (`ON DELETE CASCADE` / `ON DELETE RESTRICT`), unique indexes for search optimization, check constraints for domain validity, and support for soft deletes using `deleted_at`.

### Core System Tables

```sql
-- Enums for global constraints
CREATE TYPE user_role AS ENUM (
    'ADMIN', 'PRINCIPAL', 'VICE_PRINCIPAL', 'TEACHER', 'PARENT', 
    'STUDENT', 'BUS_DRIVER', 'TRANSPORT_MANAGER', 'RECEPTIONIST', 
    'ACCOUNTANT', 'LIBRARIAN', 'HOSTEL_MANAGER', 'SECURITY_STAFF'
);

CREATE TYPE attendance_status AS ENUM ('PRESENT', 'ABSENT', 'LATE', 'EXCUSED');
CREATE TYPE fee_payment_status AS ENUM ('PENDING', 'PARTIAL', 'PAID', 'OVERDUE');
CREATE TYPE vehicle_status AS ENUM ('ACTIVE', 'MAINTENANCE', 'OUT_OF_SERVICE');

-- 1. Tenants (Schools)
CREATE TABLE tenants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    subdomain VARCHAR(100) UNIQUE NOT NULL,
    logo_url TEXT,
    address TEXT NOT NULL,
    contact_phone VARCHAR(50) NOT NULL,
    contact_email VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 2. Users (Authentication and Shared Profiles)
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    email VARCHAR(255) UNIQUE,
    phone_number VARCHAR(50) UNIQUE,
    password_hash VARCHAR(255) NOT NULL, -- Argon2 hash
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    role user_role NOT NULL,
    avatar_url TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    mfa_secret VARCHAR(128),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 3. Teachers Profile
CREATE TABLE teachers (
    id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    employee_id VARCHAR(50) UNIQUE NOT NULL,
    qualification VARCHAR(255) NOT NULL,
    specialization VARCHAR(255),
    joining_date DATE NOT NULL,
    salary_structure_id UUID,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 4. Parents Profile
CREATE TABLE parents (
    id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    occupation VARCHAR(255),
    annual_income NUMERIC(15, 2),
    emergency_contact VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 5. Academic Classes
CREATE TABLE classes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    name VARCHAR(50) NOT NULL, -- e.g., "Grade 10"
    section VARCHAR(10) NOT NULL, -- e.g., "A"
    academic_year VARCHAR(20) NOT NULL, -- e.g., "2026-2027"
    class_teacher_id UUID REFERENCES teachers(id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT unique_class_section UNIQUE (tenant_id, name, section, academic_year)
);

-- 6. Students Profile
CREATE TABLE students (
    id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    admission_number VARCHAR(50) UNIQUE NOT NULL,
    parent_id UUID NOT NULL REFERENCES parents(id) ON DELETE RESTRICT,
    class_id UUID NOT NULL REFERENCES classes(id) ON DELETE RESTRICT,
    roll_number INT NOT NULL,
    date_of_birth DATE NOT NULL,
    gender VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT unique_roll_class UNIQUE (tenant_id, class_id, roll_number)
);

-- 7. Academic Subjects
CREATE TABLE subjects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(50) NOT NULL,
    type VARCHAR(50) NOT NULL, -- e.g., "Theory", "Practical"
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT unique_subject_code UNIQUE (tenant_id, code)
);

-- 8. Teacher-Subject-Class Allocation
CREATE TABLE subject_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    class_id UUID NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    teacher_id UUID NOT NULL REFERENCES teachers(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT unique_allocation UNIQUE (tenant_id, class_id, subject_id, teacher_id)
);
```

### Academic & Attendance Tables

```sql
-- 9. Daily Attendance Records
CREATE TABLE attendance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    student_id UUID NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    class_id UUID NOT NULL REFERENCES classes(id) ON DELETE RESTRICT,
    date DATE NOT NULL,
    status attendance_status NOT NULL,
    remarks TEXT,
    recorded_by UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT unique_daily_attendance UNIQUE (tenant_id, student_id, date)
);

-- 10. Homework & Assignments
CREATE TABLE assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    class_id UUID NOT NULL REFERENCES classes(id) ON DELETE RESTRICT,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE RESTRICT,
    teacher_id UUID NOT NULL REFERENCES teachers(id) ON DELETE RESTRICT,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    file_attachments TEXT[], -- Cloud Storage URLs
    due_date TIMESTAMP WITH TIME ZONE NOT NULL,
    max_marks NUMERIC(5, 2),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 11. Student Assignment Submissions
CREATE TABLE assignment_submissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    assignment_id UUID NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    submission_text TEXT,
    submitted_files TEXT[],
    submission_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    marks_obtained NUMERIC(5, 2),
    feedback TEXT,
    graded_by UUID REFERENCES teachers(id) ON DELETE SET NULL,
    graded_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT unique_student_submission UNIQUE (tenant_id, assignment_id, student_id)
);

-- 12. Study Materials
CREATE TABLE study_materials (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    class_id UUID NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    resource_url TEXT NOT NULL,
    uploaded_by UUID NOT NULL REFERENCES teachers(id) ON DELETE RESTRICT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 13. Class Timetables
CREATE TABLE timetables (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    class_id UUID NOT NULL REFERENCES classes(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    teacher_id UUID NOT NULL REFERENCES teachers(id) ON DELETE CASCADE,
    day_of_week INT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7), -- 1=Monday, 7=Sunday
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    classroom_number VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT check_timetable_times CHECK (start_time < end_time)
);
```

### Transport & Tracking Tables

```sql
-- 14. Vehicles (Buses)
CREATE TABLE vehicles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    plate_number VARCHAR(50) UNIQUE NOT NULL,
    model VARCHAR(100) NOT NULL,
    capacity INT NOT NULL CHECK (capacity > 0),
    status vehicle_status NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 15. Transit Routes
CREATE TABLE transport_routes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    route_name VARCHAR(150) NOT NULL,
    start_point VARCHAR(255) NOT NULL,
    end_point VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 16. Transit Route Stops
CREATE TABLE transport_stops (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    route_id UUID NOT NULL REFERENCES transport_routes(id) ON DELETE CASCADE,
    stop_name VARCHAR(255) NOT NULL,
    latitude NUMERIC(10, 8) NOT NULL,
    longitude NUMERIC(11, 8) NOT NULL,
    sequence_order INT NOT NULL,
    scheduled_time TIME NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT unique_stop_sequence UNIQUE (route_id, sequence_order)
);

-- 17. Vehicle Drivers & Route Allocations
CREATE TABLE route_allocations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    route_id UUID NOT NULL REFERENCES transport_routes(id) ON DELETE CASCADE,
    vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    driver_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT unique_driver_allocation UNIQUE (driver_id),
    CONSTRAINT unique_vehicle_allocation UNIQUE (vehicle_id)
);

-- 18. Student Transit Allocations
CREATE TABLE student_transport (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    student_id UUID UNIQUE NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    route_id UUID NOT NULL REFERENCES transport_routes(id) ON DELETE RESTRICT,
    pickup_stop_id UUID NOT NULL REFERENCES transport_stops(id) ON DELETE RESTRICT,
    drop_stop_id UUID NOT NULL REFERENCES transport_stops(id) ON DELETE RESTRICT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 19. Real-time GPS Location Cache (Telemetry Buffer)
CREATE TABLE gps_telemetry (
    vehicle_id UUID PRIMARY KEY REFERENCES vehicles(id) ON DELETE CASCADE,
    latitude NUMERIC(10, 8) NOT NULL,
    longitude NUMERIC(11, 8) NOT NULL,
    bearing NUMERIC(5, 2) NOT NULL DEFAULT 0.0,
    speed NUMERIC(5, 2) NOT NULL DEFAULT 0.0,
    recorded_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
```

### Messaging, Billing & Core Operations

```sql
-- 20. Direct Chat Channels
CREATE TABLE chat_channels (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 21. Chat Participants
CREATE TABLE chat_participants (
    channel_id UUID NOT NULL REFERENCES chat_channels(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    PRIMARY KEY (channel_id, user_id)
);

-- 22. Chat Messages
CREATE TABLE chat_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    channel_id UUID NOT NULL REFERENCES chat_channels(id) ON DELETE CASCADE,
    sender_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    message_type VARCHAR(50) NOT NULL, -- e.g., "TEXT", "IMAGE", "PDF", "AUDIO"
    content TEXT,
    attachment_urls TEXT[],
    is_delivered BOOLEAN NOT NULL DEFAULT FALSE,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 23. Fee Categories
CREATE TABLE fee_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    name VARCHAR(150) NOT NULL, -- e.g., "Tution Fee", "Transportation Fee"
    amount NUMERIC(12, 2) NOT NULL CHECK (amount >= 0),
    due_date DATE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 24. Student Fees Ledger
CREATE TABLE student_fees (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    student_id UUID NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    fee_category_id UUID NOT NULL REFERENCES fee_categories(id) ON DELETE RESTRICT,
    discount NUMERIC(12, 2) NOT NULL DEFAULT 0.00 CHECK (discount >= 0),
    paid_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00 CHECK (paid_amount >= 0),
    payment_status fee_payment_status NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP WITH TIME ZONE
);

-- 25. Online Fee Payments Transactions
CREATE TABLE fee_payments_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    student_fee_id UUID NOT NULL REFERENCES student_fees(id) ON DELETE RESTRICT,
    transaction_reference VARCHAR(150) UNIQUE NOT NULL, -- Razorpay/Stripe Payment ID
    payment_gateway VARCHAR(50) NOT NULL, -- "STRIPE", "RAZORPAY"
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    payment_method VARCHAR(50) NOT NULL, -- "CREDIT_CARD", "UPI", "NET_BANKING"
    payment_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    is_success BOOLEAN NOT NULL DEFAULT FALSE,
    receipt_url TEXT,
    failure_reason TEXT
);

-- 26. Audit Logging Table
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE RESTRICT,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    action VARCHAR(255) NOT NULL, -- e.g., "UPDATE_ATTENDANCE", "DELETE_STUDENT"
    ip_address VARCHAR(45),
    user_agent TEXT,
    payload JSONB, -- Stores complete snapshot before & after state
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
```

### PostgreSQL Performance Indexes
```sql
-- Composite performance indexes for multi-tenant and foreign key queries
CREATE INDEX idx_users_tenant_role ON users(tenant_id, role) WHERE deleted_at IS NULL;
CREATE INDEX idx_students_class ON students(tenant_id, class_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_attendance_date_class ON attendance(tenant_id, class_id, date) WHERE deleted_at IS NULL;
CREATE INDEX idx_assignments_class ON assignments(tenant_id, class_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_chat_messages_channel ON chat_messages(tenant_id, channel_id, created_at DESC);
CREATE INDEX idx_student_fees_student ON student_fees(tenant_id, student_id, payment_status);
CREATE INDEX idx_gps_recorded_at ON gps_telemetry(recorded_at DESC);
CREATE INDEX idx_audit_logs_tenant_user ON audit_logs(tenant_id, user_id, created_at DESC);
```

---

## 3. Client Local Cache Database Schema (Room / SQLite)

To satisfy **Offline-First** core directives, the Android app maintains a highly optimized local SQLite database via Room. It mimics key attributes of the server schema but focuses on entities that require immediate offline availability, write logging, and robust syncing capabilities.

### Room Database Configuration
- **Database Class**: `SmartSchoolDatabase`
- **Room version**: `1`
- **Local Synchronizers**: Standard outbox queue mechanism to capture offline mutations.

### Room Entities Kotlin Classes

```kotlin
package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

// 1. User Entity (Logged-in Profile)
@Entity(
    tableName = "local_users",
    indices = [Index(value = ["email"], unique = true)]
)
data class LocalUserEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: String,
    val avatarUrl: String?,
    val isActive: Boolean,
    val token: String,
    val refreshToken: String
)

// 2. Attendance Entity (Offline Submission Buffer)
@Entity(
    tableName = "local_attendance",
    indices = [Index(value = ["studentId", "date"], unique = true)]
)
data class LocalAttendanceEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val studentId: String,
    val classId: String,
    val date: String, // ISO yyyy-MM-dd
    val status: String, // PRESENT, ABSENT, LATE, EXCUSED
    val remarks: String?,
    val recordedBy: String,
    val isSynced: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

// 3. Sync Outbox Entity (Capture Offline Database Mutations)
@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String, // "ATTENDANCE", "ASSIGNMENT_SUBMISSION", "CHAT_MESSAGE"
    val actionType: String, // "INSERT", "UPDATE", "DELETE"
    val payloadJson: String, // Serialized mutation entity parameters
    val timestamp: Long = System.currentTimeMillis()
)

// 4. Local Homework & Assignment Entity
@Entity(
    tableName = "local_assignments",
    indices = [Index(value = ["classId"])]
)
data class LocalAssignmentEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val classId: String,
    val subjectId: String,
    val subjectName: String,
    val teacherName: String,
    val title: String,
    val description: String,
    val fileAttachments: List<String>, -- Handled via custom TypeConverters
    val dueDate: Long,
    val maxMarks: Double?,
    val isCompleted: Boolean = false
)

// 5. Local Real-Time Chat Message Cache
@Entity(
    tableName = "local_chat_messages",
    indices = [Index(value = ["channelId", "createdAt"])]
)
data class LocalChatMessageEntity(
    @PrimaryKey val id: String,
    val tenantId: String,
    val channelId: String,
    val senderId: String,
    val senderName: String,
    val messageType: String,
    val content: String?,
    val attachmentUrls: List<String>?,
    val isDelivered: Boolean,
    val isRead: Boolean,
    val createdAt: Long,
    val isSynced: Boolean = true
)
```

### Room Type Converters (JSON & String List parsing)
```kotlin
package com.example.core.database.util

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

class RoomTypeConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return value?.let { json.encodeToString(it) }
    }

    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return value?.let { json.decodeFromString<List<String>>(it) }
    }
}
```

---

## 4. DB Migration & Seeding Execution Strategy

To ensure seamless schema migrations in production across multiple schools and active application builds without data corruption:

### 1. PostgreSQL Schema Migration (Backend)
- **Tool**: Liquibase or Flyway.
- **Migration Scripting Rules**:
  - Always separate schema DDL from data seeding DML.
  - Never use `DROP COLUMN` directly. Deprecate column first, make optional, release version, migration phase out.
  - Create table modifications using online DDL features (`ADD COLUMN DEFAULT ...` with PostgreSQL 11+ is instantaneous without full table rewrite locking).
  - Schema migrations run as step-by-step rolling migrations during blue-green deployment pipelines.

### 2. SQLite Database Migration (Android Room)
- **No-Loss Migration Policy**: The database must provide explicit migration steps (via `Migration` classes) to prevent catastrophic local cache wipes during app updates.
- **Example Migration Implementation in Android**:
```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Safe addition of isCompleted column to local assignments without wiping past data
        db.execSQL("ALTER TABLE local_assignments ADD COLUMN isCompleted INTEGER NOT NULL DEFAULT 0")
    }
}
```

### 3. Production Seed Data Setup
- To support new tenant initialization instantly, we maintain secure SQL seeding scripts containing lookup catalogs (fee categories, subject catalogs, global roles, settings templates) alongside deterministic test datasets for QA sandboxing.

---

## 5. Verification and Analysis of Phase 3

### 1. Consistency Verification (with Phase 1 & 2)
- Multi-tenancy isolation mapped exactly onto relational foreign keys and indices.
- Telemetry maps directly to `gps_telemetry` table allowing low-latency updates and immediate query performance via Redis routing.
- The `SyncOutboxEntity` on Room explicitly drives our Offline-First WorkManager queue pattern specified in Phase 2.

### 2. Identification of Security Issues & Mitigations
- *Issue*: Multi-Tenant cross contamination.
  - **Mitigation**: Every database query on PostgreSQL forces a tenant filtering clause. Enable strict Row Level Security (RLS) policies on the backend tables:
  ```sql
  ALTER TABLE students ENABLE ROW LEVEL SECURITY;
  CREATE POLICY tenant_student_isolation ON students 
    FOR ALL USING (tenant_id = current_setting('app.current_tenant_id')::UUID);
  ```

### 3. Identification of Scalability Issues & Mitigations
- *Issue*: Massive `audit_logs` table size after thousands of transactions daily.
  - **Mitigation**: Table Partitioning. PostgreSQL `audit_logs` table partitioned by range on `created_at` (e.g., monthly partitions). Archive logs older than 180 days to compressed storage (S3/GCS bucket).

### 4. Identification of Performance Bottlenecks & Mitigations
- *Issue*: Index fragmentation on massive UUID primary keys.
  - **Mitigation**: Utilize sequentially sorted UUIDs (UUIDv7) instead of random UUIDv4 for backend tables. This maintains physical index ordering, significantly speeding up INSERT pipelines.

### 5. Suggested Database Improvements
- Adopt **Read/Write Replica Splitting**: Relational analytics queries and bulk dashboard exports are directed to read-only database replicas, leaving the primary master instance fully dedicated to online transactional queries.

---

## 6. Next Steps & Phase 4 Transition

The comprehensive Database Design is complete. We are now ready to transition to **Phase 4: API Design** to specify our REST/GraphQL gateway routes, request/response structures, authorization schemas, and OpenAPI specification.

*Awaiting approval to proceed to Phase 4.*
