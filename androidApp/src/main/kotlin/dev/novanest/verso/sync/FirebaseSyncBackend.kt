package dev.novanest.verso.sync

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.functions.FirebaseFunctions
import dev.novanest.verso.domain.Capture
import dev.novanest.verso.domain.CaptureState
import dev.novanest.verso.domain.SourceType
import dev.novanest.verso.domain.SyncState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirebaseSyncBackend(
    private val region: String = "us-central1",
) : SyncBackend {
    override val available: Boolean = true

    private val auth get() = FirebaseAuth.getInstance()
    private val firestore get() = FirebaseFirestore.getInstance()
    private val functions get() = FirebaseFunctions.getInstance(region)

    override suspend fun currentUid(): String? = auth.currentUser?.uid

    override suspend fun ensureAnonymousAccount(): String {
        auth.currentUser?.uid?.let { return it }
        val result = auth.signInAnonymously().awaitResult()
        return result.user?.uid ?: error("Anonymous sign-in returned no user")
    }

    override suspend fun createPairingCode(): PairingCode {
        ensureAnonymousAccount()
        val raw = functions.getHttpsCallable("createPairingCode").call().awaitResult().data
        val map = raw as? Map<*, *> ?: error("Pairing code response was empty")
        val code = map["code"]?.toString().orEmpty()
        val expiresAt = (map["expiresAt"] as? Number)?.toLong() ?: 0L
        if (!code.matches(Regex("^\\d{6}$"))) {
            error("Pairing code was not 6 digits")
        }
        return PairingCode(code, expiresAt)
    }

    override suspend fun pushCapture(capture: Capture) {
        val uid = currentUid() ?: return
        captures(uid).document(capture.id).set(capture.toCloudMap()).awaitResult()
    }

    override suspend fun pullCaptures(): List<Capture> {
        val uid = currentUid() ?: return emptyList()
        val snap = captures(uid).get().awaitResult()
        return snap.documents.mapNotNull { it.toCapture() }
    }

    override fun observeRemoteCaptures(): Flow<List<Capture>> = callbackFlow {
        val uid = currentUid()
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration: ListenerRegistration = captures(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snap?.documents.orEmpty().mapNotNull { it.toCapture() })
        }
        awaitClose { registration.remove() }
    }

    override suspend fun deleteAll() {
        val uid = currentUid() ?: return
        val snap = captures(uid).get().awaitResult()
        for (doc in snap.documents) {
            doc.reference.delete().awaitResult()
        }
    }

    private fun captures(uid: String) =
        firestore.collection("users").document(uid).collection("captures")
}

private fun Capture.toCloudMap(): Map<String, Any?> = mapOf(
    "id" to id,
    "text" to text,
    "title" to title,
    "url" to url,
    "sourceType" to sourceType.name,
    "state" to state.name,
    "createdAt" to createdAt,
    "updatedAt" to updatedAt,
    "syncState" to SyncState.SYNCED.name,
)

private fun DocumentSnapshot.toCapture(): Capture? {
    val text = getString("text")?.takeIf { it.isNotBlank() } ?: return null
    val source = runCatching { SourceType.valueOf(getString("sourceType") ?: "EXTENSION") }
        .getOrDefault(SourceType.EXTENSION)
    val state = runCatching { CaptureState.valueOf(getString("state") ?: "NEW") }
        .getOrDefault(CaptureState.NEW)
    return Capture(
        id = getString("id") ?: id,
        text = text,
        title = getString("title"),
        url = getString("url"),
        sourceType = source,
        state = state,
        createdAt = getLong("createdAt") ?: 0L,
        updatedAt = getLong("updatedAt") ?: 0L,
        syncState = SyncState.SYNCED,
    )
}
