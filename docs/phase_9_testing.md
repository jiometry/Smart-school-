# Phase 9: Testing Strategy — Smart School Connect
## Enterprise-Grade QA & Automated Verification Architecture

This document defines the complete testing strategy and automated verification architecture for **Smart School Connect**, ensuring maximum codebase reliability, regression prevention, visual fidelity, and security integrity.

---

## 1. Multi-Tier Testing Hierarchy

To maintain high test coverage while keeping build pipelines fast, our testing strategy is structured into distinct, decoupled tiers:

```
+---------------------------------------------------------------------------------+
|                                 TEST TIERING                                    |
|                                                                                 |
|   +-------------------------------------------------------------------------+   |
|   | 1. Local Unit Tests (JVM)                                               |   |
|   |    - Domain Use Cases, pure Kotlin logic, Utility Mappers               |   |
|   +------------------------------------+------------------------------------+   |
|                                        |                                        |
|                                        v                                        |
|   +-------------------------------------------------------------------------+   |
|   | 2. Robolectric Integration & State Tests (JVM)                          |   |
|   |    - ViewModels, Live Data flows, Local Room DB Queries                 |   |
|   +------------------------------------+------------------------------------+   |
|                                        |                                        |
|                                        v                                        |
|   +-------------------------------------------------------------------------+   |
|   | 3. Roborazzi Visual Regression / Screenshot Tests (JVM Native Graphics) |   |
|   |    - Component Rendering, Theme Consistency, Dark/Light Mode comparison |   |
|   +------------------------------------+------------------------------------+   |
|                                        |                                        |
|                                        v                                        |
|   +-------------------------------------------------------------------------+   |
|   | 4. Backend integration / API End-to-End Tests                           |   |
|   |    - Token Rotations, RLS Isolations, Webhook Signatures                |   |
|   +-------------------------------------------------------------------------+   |
+---------------------------------------------------------------------------------+
```

---

## 2. Android Client Unit Testing & Mocks (JVM)

We utilize standard unit tests for pure domain logic and mock dependencies using clean constructors to ensure deterministic test execution.

### Pure Domain Use Case Unit Test
```kotlin
package com.example.domain.usecase

import com.example.domain.model.StudentAttendanceItem
import com.example.domain.repository.AttendanceRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class GetStudentAttendanceUseCaseTest {

    private val attendanceRepository = mock(AttendanceRepository::class.java)
    private val useCase = GetStudentAttendanceUseCase(attendanceRepository)

    @Test
    fun `when repository returns list, use case forwards exact payload`() = runTest {
        // Arrange
        val expectedList = listOf(
            StudentAttendanceItem(studentId = "stu-1", name = "Alice", status = "PRESENT")
        )
        `when`(attendanceRepository.getAttendanceForClass("class-10-A", "2026-07-14"))
            .thenReturn(expectedList)

        // Act
        val result = useCase.execute("class-10-A", "2026-07-14")

        // Assert
        assertEquals(expectedList, result)
    }
}
```

---

## 3. Robolectric Integration Testing (Room & ViewModels)

Robolectric allows us to test Android framework code (like Room DB transactions, Lifecycles, and LiveData/Flow emissions) directly on local JVMs without the overhead of emulators.

### SQLite / Room DB Integration Test
```kotlin
package com.example.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.core.database.dao.AttendanceDao
import com.example.core.database.entity.LocalAttendanceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AttendanceDatabaseTest {

    private lateinit var db: SmartSchoolDatabase
    private lateinit var attendanceDao: AttendanceDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SmartSchoolDatabase::class.java)
            .allowMainThreadQueries() // Acceptable for lightweight unit/integration tests
            .build()
        attendanceDao = db.attendanceDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun `write attendance record, read exact same record via Flow`() = runTest {
        val record = LocalAttendanceEntity(
            id = "rec-1",
            tenantId = "tenant-1",
            studentId = "stu-1",
            classId = "class-10",
            date = "2026-07-14",
            status = "PRESENT",
            remarks = "On time",
            recordedBy = "teacher-1"
        )

        attendanceDao.insertRecord(record)
        val list = attendanceDao.observeAttendanceForClass("class-10", "2026-07-14").first()

        assertEquals(1, list.size)
        assertEquals("stu-1", list[0].studentId)
        assertEquals("PRESENT", list[0].status)
    }
}
```

---

## 4. Roborazzi Visual Regression / Screenshot Testing

Roborazzi captures the precise pixel layout of our Compose UI components and compares them to pre-recorded baselines.

### 1. Mandates for Visual Testing
- **ALWAYS** include `@GraphicsMode(GraphicsMode.Mode.NATIVE)` to enable accurate shadows, custom paths, and typographic weights.
- **ALWAYS** set explicit device configurations to guarantee identical layout densities across all build containers.
- **ALWAYS** wait for UI to settle with `waitForIdle()` before running capture actions.

### 2. Live Screenshot Test Case
```kotlin
package com.example.ui.screens

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.theme.SmartSchoolConnectTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class DashboardVisualTest {

    @get:Rule val composeTestRule = createComposeRule()

    @Test
    fun teacher_dashboard_light_theme_matches_baseline() {
        composeTestRule.setContent {
            SmartSchoolConnectTheme(darkTheme = false) {
                TeacherDashboardPreviewContent()
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onRoot().captureRoboImage(
            filePath = "src/test/screenshots/teacher_dashboard_light.png"
        )
    }
}
```

---

## 5. API & Integration Testing (E2E API Tests)

To verify the integrity of the API surface, we implement end-to-end integration tests that validate JWT claims, authorization boundaries, and error formatting under load.

- **MockWebServer Integration**: In client-side integration tests, we mock endpoints using OkHttp's `MockWebServer` to serve pre-configured REST JSON payloads and verify proper state transitions in our network controllers.
- **Postgres DB Seeding**: End-to-end tests run within ephemeral Docker containers containing seeded transactional tables, validating Postgres RLS filters against multi-tenant isolation claims.

---

## 6. Verification and Analysis of Phase 9

### 1. Consistency Verification (with Phase 1-8)
- Robolectric DB tests use the identical Room schema, type-converters, and entities compiled in Phase 3.
- Test suites leverage the modular architecture designed in Phase 2, isolating core logic tests from UI.
- Use of TestTags guarantees that visual test assertions map to Material Design 3 coordinates outlined in Phase 8.

### 2. Identification of Security Issues & Mitigations
- *Issue*: Local database tests exposing cryptographic secrets or Keystore configurations.
  - **Mitigation**: Mock key generation in JUnit tests using temporary keystore providers (`AndroidKeyStore` is simulated via Robolectric’s built-in cryptographic providers).

### 3. Identification of Scalability Issues & Mitigations
- *Issue*: Massive test suite slow down during full Gradle compilation.
  - **Mitigation**: Leverage Gradle Build Cache and run tests selectively by isolating changed modules (incremental testing), allowing pull request (PR) validations to execute within minutes.

### 4. Identification of Performance Bottlenecks & Mitigations
- *Issue*: Roborazzi screenshot compilation time increases dramatically on larger displays.
  - **Mitigation**: Constrain screen resolution dynamically during test suite launches using optimized display qualifiers (e.g., standard phone screens like `Pixel 8` rather than high-density 4K layouts).

---

## 7. Next Steps & Phase 10 Transition

The testing specifications, Robolectric configurations, Roborazzi screenshot protocols, and verification modules are defined. We are ready to transition to **Phase 10: Deployment** to outline CI/CD, Docker configurations, cloud hosting architectures, and staging/production rollout pipelines.

*Awaiting approval to proceed to Phase 10.*
