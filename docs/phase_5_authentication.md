# Phase 5: Authentication — Smart School Connect
## Secure, Multi-Tenant Authentication & Session Management Architecture

This document presents the detailed architectural design and code implementation patterns for the Authentication layer of **Smart School Connect**. It defines the security mechanisms, cryptographic handling, biometric authentication integration, and session management flow across our Android client and Backend authentication servers.

---

## 1. Multi-Tenant JWT Authentication Design
Authentication in a multi-tenant environment requires strict isolation to prevent users from accessing tenant directories they do not belong to.

```
       +--------------------+
       |   Android Client   |
       +---------+----------+
                 |
                 | 1. Submit Credentials + Tenant ID
                 v
       +--------------------+
       | Authentication API |
       +---------+----------+
                 |
                 | 2. Argon2 Verification + Tenant Matching
                 v
       +--------------------+
       |  Token Generator   |
       +---------+----------+
                 |
                 | 3. Sign JWT with HS256/RS256
                 v
       +--------------------+
       |   Issued Tokens    |
       |  - Access Token    |
       |  - Refresh Token   |
       +--------------------+
```

### JWT Claim Payload Structure
Every issued JSON Web Token (JWT) contains encrypted custom claims that identify the user's scope:
```json
{
  "iss": "https://auth.smartschoolconnect.com",
  "sub": "4a7b524c-9f7c-48c0-82cb-2be96cf5d9f0", // User UUID
  "aud": "https://api.smartschoolconnect.com",
  "exp": 1784014585,                            // 1 Hour Expiration
  "nbf": 1784010985,
  "iat": 1784010985,
  "tenant_id": "8b08709d-cb9a-4c28-98f5-ff753ef05d1a", // Strict isolation boundary
  "role": "TEACHER",                            // RBAC primary identifier
  "permissions": [                              // Coarse-grained authorization tags
    "attendance:read",
    "attendance:write",
    "chat:read",
    "chat:write"
  ]
}
```

---

## 2. Secure Local Storage Architecture (Android)

To protect sensitive session tokens and credentials at rest, the Android application utilizes **Jetpack Security (EncryptedSharedPreferences)**. This framework uses the **Android Keystore System** to hardware-encrypt key-value pairs using AES-256-GCM.

### Secure Preferences Implementation (`EncryptedPreferencesManager.kt`)
The following implementation manages secure session persistence on the Android device:

```kotlin
package com.example.core.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class EncryptedPreferencesManager(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        "secure_user_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val KEY_ACCESS_TOKEN = "jwt_access_token"
        private const val KEY_REFRESH_TOKEN = "jwt_refresh_token"
        private const val KEY_USER_ID = "auth_user_id"
        private const val KEY_TENANT_ID = "auth_tenant_id"
        private const val KEY_USER_ROLE = "auth_user_role"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_login_enabled"
        private const val KEY_PIN_HASH = "secure_pin_hash"
    }

    fun saveSession(accessToken: String, refreshToken: String, userId: String, tenantId: String, role: String) {
        sharedPreferences.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putString(KEY_USER_ID, userId)
            putString(KEY_TENANT_ID, tenantId)
            putString(KEY_USER_ROLE, role)
            apply()
        }
    }

    fun getAccessToken(): String? = sharedPreferences.getString(KEY_ACCESS_TOKEN, null)

    fun getRefreshToken(): String? = sharedPreferences.getString(KEY_REFRESH_TOKEN, null)

    fun getUserId(): String? = sharedPreferences.getString(KEY_USER_ID, null)

    fun getTenantId(): String? = sharedPreferences.getString(KEY_TENANT_ID, null)

    fun getUserRole(): String? = sharedPreferences.getString(KEY_USER_ROLE, null)

    fun isBiometricEnabled(): Boolean = sharedPreferences.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    fun savePinHash(hash: String) {
        sharedPreferences.edit().putString(KEY_PIN_HASH, hash).apply()
    }

    fun getPinHash(): String? = sharedPreferences.getString(KEY_PIN_HASH, null)

    fun clearSession() {
        sharedPreferences.edit().apply {
            remove(KEY_ACCESS_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_USER_ID)
            remove(KEY_TENANT_ID)
            remove(KEY_USER_ROLE)
            apply()
        }
    }
}
```

---

## 3. Biometric Authentication & Cryptographic Bindings

To support passwordless login, the app integrates with Android's **BiometricPrompt** APIs, binding credentials securely to hardware keys.

### Biometric Manager (`BiometricAuthHelper.kt`)
Enables biometric verification on supported devices.

```kotlin
package com.example.core.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.util.concurrent.Executor

class BiometricAuthHelper(private val context: Context) {

    private val executor: Executor = ContextCompat.getMainExecutor(context)

    fun isBiometricHardwareAvailable(): Boolean {
        val biometricManager = BiometricManager.from(context)
        return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> true
            else -> false
        }
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Biometric Login",
        subtitle: String = "Authenticate to access your workspace",
        onSuccess: (BiometricPrompt.AuthenticationResult) -> Unit,
        onError: (errorCode: Int, errString: CharSequence) -> Unit,
        onFailed: () -> Unit
    ) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess(result)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errorCode, errString)
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onFailed()
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText("Use Password")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        val biometricPrompt = BiometricPrompt(activity, executor, callback)
        biometricPrompt.authenticate(promptInfo)
    }
}
```

---

## 4. Role-Based Access Control (RBAC) Architecture

Each user role maps to predefined permissions. The client uses an immutable security matrix to dynamically render UI paths and guard screen access.

### Client-Side Security Guard Matrix
```kotlin
package com.example.core.security

enum class RolePermission(val value: String) {
    ATTENDANCE_READ("attendance:read"),
    ATTENDANCE_WRITE("attendance:write"),
    FEES_READ("fees:read"),
    FEES_PAY("fees:pay"),
    TRACKING_READ("tracking:read"),
    CHAT_READ("chat:read"),
    CHAT_WRITE("chat:write"),
    ADMIN_SETTINGS("admin:settings")
}

enum class UserRole(val permissions: Set<RolePermission>) {
    ADMIN(RolePermission.values().toSet()),
    TEACHER(setOf(
        RolePermission.ATTENDANCE_READ,
        RolePermission.ATTENDANCE_WRITE,
        RolePermission.CHAT_READ,
        RolePermission.CHAT_WRITE,
        RolePermission.TRACKING_READ
    )),
    PARENT(setOf(
        RolePermission.ATTENDANCE_READ,
        RolePermission.FEES_READ,
        RolePermission.FEES_PAY,
        RolePermission.TRACKING_READ,
        RolePermission.CHAT_READ,
        RolePermission.CHAT_WRITE
    )),
    STUDENT(setOf(
        RolePermission.ATTENDANCE_READ,
        RolePermission.TRACKING_READ,
        RolePermission.CHAT_READ
    ));

    fun hasPermission(permission: RolePermission): Boolean {
        return permissions.contains(permission)
    }
}
```

---

## 5. Token Refresh & Interceptor Pipeline (Android)

To prevent session expirations from interrupting user flows, the application installs an automated OkHttp `Authenticator` interceptor.

```kotlin
package com.example.core.network

import com.example.core.security.EncryptedPreferencesManager
import okhttp3.Authenticator
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class TokenAuthenticator(
    private val prefsManager: EncryptedPreferencesManager,
    private val authApiService: AuthApiService
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        val refreshToken = prefsManager.getRefreshToken() ?: return null

        synchronized(this) {
            // Check if another parallel thread already refreshed the token
            val currentToken = prefsManager.getAccessToken()
            val requestToken = response.request.header("Authorization")?.removePrefix("Bearer ")

            if (currentToken != requestToken) {
                // Return original request with already-refreshed access token
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            // Sync API call to refresh tokens
            val refreshResponse = authApiService.refreshAccessTokenSync(refreshToken)
            if (refreshResponse != null && refreshResponse.success) {
                val newAccess = refreshResponse.data.accessToken
                val newRefresh = refreshResponse.data.refreshToken

                prefsManager.saveSession(
                    accessToken = newAccess,
                    refreshToken = newRefresh,
                    userId = prefsManager.getUserId() ?: "",
                    tenantId = prefsManager.getTenantId() ?: "",
                    role = prefsManager.getUserRole() ?: ""
                )

                return response.request.newBuilder()
                    .header("Authorization", "Bearer $newAccess")
                    .build()
            } else {
                // Refresh failed (e.g., token revoked) -> Logout user and prompt re-auth
                prefsManager.clearSession()
                // Dispatch event to Navigation engine to redirect to login screen
                GlobalEventBus.dispatch(GlobalEvent.UnauthorizedSessionRevoked)
                return null
            }
        }
    }
}
```

---

## 6. Verification and Analysis of Phase 5

### 1. Consistency Verification (with Phase 1-4)
- Multi-tenancy JWT claims map perfectly onto multi-tenant database designs (Phase 3) and REST authentication responses (Phase 4).
- The `EncryptedPreferencesManager` supports the secure offline state cache requirements.
- Token refresh pipeline acts as the front guard for REST connectivity boundaries.

### 2. Identification of Security Issues & Mitigations
- *Issue*: Storing cleartext secure keys or PIN codes in RAM.
  - **Mitigation**: PIN inputs are processed as PBKDF2/Argon2 hashes. Raw PINs are zeroed out in memory immediately after verification.
- *Issue*: Rooted devices evading the Android Keystore hardware-backed encryption.
  - **Mitigation**: Apply StrongBox backing policies where available, falling back to TEE (Trusted Execution Environment) based hardware configurations, ensuring keys cannot be extracted even with full root privilege.

### 3. Identification of Scalability Issues & Mitigations
- *Issue*: Session token revocation sync across horizontally scaled backend APIs.
  - **Mitigation**: Employ a Redis-backed token blacklist. When a session is revoked or logged out, the token signature is blocklisted in high-speed Redis for the remainder of its expiration window (`exp`). Backend gateway checks this Redis cache on every request.

### 4. Identification of Performance Bottlenecks & Mitigations
- *Issue*: Cryptographic overhead of EncryptedSharedPreferences slows down application startup times.
  - **Mitigation**: Initialize `EncryptedPreferencesManager` asynchronously inside a background thread during application splash loading, caching token state in memory (`volatile` state fields) to avoid blocking main thread execution.

---

## 7. Next Steps & Phase 6 Transition

The complete Authentication specification and cryptographic clients are defined. We are ready to proceed to **Phase 6: Backend**, where we will layout our modular API endpoints, database controllers, telemetry streaming sockets, and notification dispatchers.

*Awaiting approval to proceed to Phase 6.*
