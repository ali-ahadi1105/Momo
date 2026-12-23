package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

private const val FIRESTORE_DB_ID = "ai-studio-android-4f0710ae-0e8d-41b9-93b2-b8466c5e0504"

@Keep
@IgnoreExtraProperties
data class CoFocusMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Friend",
    val equippedAccessory: String = "SPROUT",
    val status: String = "FOCUSING",
    val remainingMinutes: Long = 25L,
    val waveNonce: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Manages real-time silent Co-Focus room presence in Firestore under coFocusRooms/{roomCode}/members/{userId}.
 * Strictly no chat, no fake bot users — only real signed-in companions sharing calm ambient presence.
 */
class CoFocusRepository {
    private val db by lazy { Firebase.firestore(FIRESTORE_DB_ID) }

    fun normalizeRoomCode(raw: String): String =
        raw.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(8)

    fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet[(Math.random() * alphabet.length).toInt().coerceIn(0, alphabet.lastIndex)])
            }
        }
    }

    fun observeRoomMembers(roomCode: String): Flow<List<CoFocusMember>> = callbackFlow {
        val clean = normalizeRoomCode(roomCode)
        if (clean.length < 4) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = db.collection("coFocusRooms")
            .document(clean)
            .collection("members")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents
                    ?.mapNotNull { it.toObject(CoFocusMember::class.java) }
                    ?.sortedBy { it.displayName.lowercase(Locale.US) }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun joinOrUpdateMember(
        roomCode: String,
        userId: String,
        displayName: String,
        equippedAccessory: String,
        isRunning: Boolean,
        remainingMinutes: Int,
        waveNonce: Long = System.currentTimeMillis(),
    ): Result<Unit> {
        val clean = normalizeRoomCode(roomCode)
        if (clean.length < 4) return Result.failure(IllegalArgumentException("Enter a 4-8 character room code."))
        return try {
            val payload = mapOf(
                "userId" to userId,
                "displayName" to displayName.trim().ifBlank { "Friend" }.take(32),
                "equippedAccessory" to equippedAccessory,
                "status" to if (isRunning) "FOCUSING" else "READY",
                "remainingMinutes" to remainingMinutes.coerceIn(0, 180),
                "waveNonce" to waveNonce,
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
            )
            db.collection("coFocusRooms")
                .document(clean)
                .collection("members")
                .document(userId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomCode: String, userId: String): Result<Unit> {
        val clean = normalizeRoomCode(roomCode)
        if (clean.length < 4) return Result.success(Unit)
        return try {
            db.collection("coFocusRooms")
                .document(clean)
                .collection("members")
                .document(userId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
