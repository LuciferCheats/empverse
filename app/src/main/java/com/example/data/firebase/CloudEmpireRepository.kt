package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.core.models.CloudBusinessDoc
import com.example.core.models.CloudEmployeeDoc
import com.example.core.models.CloudProfileDoc
import com.example.core.models.CloudTransactionDoc
import com.example.core.models.EmpireGameState
import com.example.core.models.Employee
import com.example.core.models.EmployeeRole
import com.example.core.models.IndustryType
import com.example.core.models.OwnedBusiness
import com.example.core.models.TransactionEntry
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutFromCloud(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

class CloudEmpireRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<CloudProfileDoc?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(userId)
        emitAll(
            docRef.snapshots()
                .map { snap -> snap.toObject(CloudProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeBusinesses(userId: String): Flow<List<OwnedBusiness>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(userId).collection("businesses")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(CloudBusinessDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc -> doc.toDomain() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeEmployees(userId: String): Flow<List<Employee>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(userId).collection("employees")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(CloudEmployeeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc -> doc.toDomain() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<TransactionEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(userId).collection("transactions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(CloudTransactionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { doc -> doc.toDomain() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users/$userId/transactions")
                    }
                    throw error
                }
        )
    }

    suspend fun syncFullState(userId: String, state: EmpireGameState): Result<Unit> {
        val profilePath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val profileRef = db.collection("users").document(userId)
            val existing = profileRef.get().await()
            val email = auth.currentUser?.email?.take(120)

            val profilePayload = buildMap<String, Any> {
                put("userId", uid)
                put("ceoName", state.ceoName.ifBlank { "Founder" }.take(40))
                put("companyName", state.companyName.ifBlank { "Apex Global" }.take(50))
                if (!email.isNullOrBlank()) put("email", email)
                put("level", state.level.coerceIn(1, 1000).toLong())
                put("xp", state.xp.coerceAtLeast(0).toLong())
                put("reputation", state.reputation.coerceIn(0, 100).toLong())
                put("cash", state.cash.coerceAtLeast(0.0))
                put("gold", state.gold.coerceAtLeast(0).toLong())
                put("netWorth", state.netWorth.coerceAtLeast(0.0))
                put("hqLevel", state.hqLevel.coerceIn(1, 6).toLong())
                put("activeCityId", state.activeCityId.ifBlank { "dubai" }.take(32))
                put("loanBalance", state.loanBalance.coerceAtLeast(0.0))
                put("unlockedCities", state.unlockedCities.take(12))
                put("unlockedAchievements", state.unlockedAchievements.take(40))
                put("ownedLuxuryIds", state.ownedLuxuryIds.take(40))
                put("ownedPropertyIds", state.ownedPropertyIds.take(40))
                put("updatedAt", FieldValue.serverTimestamp())
            }

            if (existing.exists()) {
                val updateMap = profilePayload.toMutableMap().apply { remove("userId") }
                profileRef.update(updateMap).await()
            } else {
                val createMap = profilePayload.toMutableMap().apply {
                    put("createdAt", FieldValue.serverTimestamp())
                }
                profileRef.set(createMap).await()
            }

            state.businesses.forEach { biz ->
                val bizId = sanitizeId(biz.id)
                val bizRef = profileRef.collection("businesses").document(bizId)
                val bizExists = bizRef.get().await().exists()
                val bizMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("name", biz.name.ifBlank { "Enterprise" }.take(60))
                    put("industry", biz.industry.name.take(32))
                    put("typeId", biz.typeId.take(40))
                    put("cityId", biz.cityId.take(32))
                    put("plotId", biz.plotId.take(32))
                    put("level", biz.level.coerceIn(1, 20).toLong())
                    put("priceMultiplier", biz.priceMultiplier.coerceIn(0.5, 2.5))
                    put("inventory", biz.inventory.coerceIn(0, 100000).toLong())
                    put("maxInventory", biz.maxInventory.coerceIn(1, 100000).toLong())
                    put("customerSatisfaction", biz.customerSatisfaction.coerceIn(0, 100).toLong())
                    put("productivity", biz.productivity.coerceIn(0.1, 5.0))
                    put("purchasePrice", biz.purchasePrice.coerceAtLeast(0.0))
                    put("valuation", biz.valuation.coerceAtLeast(0.0))
                    put("revenuePerHour", biz.revenuePerHour.coerceAtLeast(0.0))
                    put("expensePerHour", biz.expensePerHour.coerceAtLeast(0.0))
                    put("open24Hours", biz.open24Hours)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                if (bizExists) {
                    val u = bizMap.toMutableMap().apply {
                        remove("userId")
                        remove("industry")
                        remove("typeId")
                        remove("cityId")
                        remove("plotId")
                        remove("purchasePrice")
                    }
                    bizRef.update(u).await()
                } else {
                    bizRef.set(bizMap + ("createdAt" to FieldValue.serverTimestamp())).await()
                }
            }

            state.employees.forEach { emp ->
                val empId = sanitizeId(emp.id)
                val empRef = profileRef.collection("employees").document(empId)
                val empExists = empRef.get().await().exists()
                val empMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("name", emp.name.ifBlank { "Specialist" }.take(50))
                    put("role", emp.role.name.take(40))
                    put("businessId", emp.businessId.take(64))
                    put("salaryPerHour", emp.salaryPerHour.coerceAtLeast(0.0))
                    put("skill", emp.skill.coerceIn(1, 100).toLong())
                    put("productivity", emp.productivity.coerceIn(1, 100).toLong())
                    put("experience", emp.experience.coerceIn(0, 100).toLong())
                    put("performance", emp.performance.coerceIn(1, 100).toLong())
                    put("satisfaction", emp.satisfaction.coerceIn(0, 100).toLong())
                    put("level", emp.level.coerceIn(1, 10).toLong())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                if (empExists) {
                    val u = empMap.toMutableMap().apply {
                        remove("userId")
                        remove("name")
                    }
                    empRef.update(u).await()
                } else {
                    empRef.set(empMap + ("createdAt" to FieldValue.serverTimestamp())).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profilePath)
            Result.failure(e)
        }
    }

    suspend fun recordTransaction(userId: String, entry: TransactionEntry): Result<Unit> {
        val txId = sanitizeId(entry.id)
        val path = "users/$userId/transactions/$txId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val payload = mapOf(
                "userId" to uid,
                "title" to entry.title.ifBlank { "Transaction" }.take(80),
                "category" to entry.category.ifBlank { "GENERAL" }.take(32),
                "amount" to entry.amount.coerceAtLeast(0.0),
                "income" to entry.income,
                "cityId" to entry.cityId.ifBlank { "dubai" }.take(32),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId)
                .collection("transactions").document(txId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userDoc = db.collection("users").document(userId)
            userDoc.collection("businesses").get().await().documents.forEach { it.reference.delete().await() }
            userDoc.collection("employees").get().await().documents.forEach { it.reference.delete().await() }
            userDoc.collection("transactions").get().await().documents.forEach { it.reference.delete().await() }
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "doc_${System.currentTimeMillis()}" }.take(120)

    private fun CloudBusinessDoc.toDomain(): OwnedBusiness {
        val ind = IndustryType.entries.firstOrNull { it.name == industry } ?: IndustryType.RETAIL
        return OwnedBusiness(
            id = id,
            name = name,
            industry = ind,
            typeId = typeId,
            cityId = cityId,
            plotId = plotId,
            level = level.toInt().coerceIn(1, 20),
            priceMultiplier = priceMultiplier,
            inventory = inventory.toInt(),
            maxInventory = maxInventory.toInt().coerceAtLeast(1),
            customerSatisfaction = customerSatisfaction.toInt(),
            productivity = productivity,
            purchasePrice = purchasePrice,
            valuation = valuation,
            revenuePerHour = revenuePerHour,
            expensePerHour = expensePerHour,
            open24Hours = open24Hours,
            createdEpochMs = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    private fun CloudEmployeeDoc.toDomain(): Employee {
        val empRole = EmployeeRole.entries.firstOrNull { it.name == role } ?: EmployeeRole.SALES_EXECUTIVE
        return Employee(
            id = id,
            name = name,
            role = empRole,
            businessId = businessId,
            salaryPerHour = salaryPerHour,
            skill = skill.toInt(),
            productivity = productivity.toInt(),
            experience = experience.toInt(),
            performance = performance.toInt(),
            satisfaction = satisfaction.toInt(),
            level = level.toInt().coerceIn(1, 10)
        )
    }

    private fun CloudTransactionDoc.toDomain(): TransactionEntry {
        return TransactionEntry(
            id = id,
            title = title,
            category = category,
            amount = amount,
            income = income,
            cityId = cityId,
            timestampMs = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        )
    }
}
