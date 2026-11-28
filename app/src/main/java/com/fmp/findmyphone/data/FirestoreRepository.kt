package com.fmp.findmyphone.data

import android.content.Context
import android.util.Log
import com.fmp.findmyphone.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await

class FirestoreRepository(context: Context) {
    private val databaseId = try {
        context.getString(R.string.firestore_database_id)
    } catch (e: Exception) {
        "(default)"
    }

    private val db: FirebaseFirestore = try {
        FirebaseFirestore.getInstance(databaseId)
    } catch (e: Exception) {
        FirebaseFirestore.getInstance()
    }

    suspend fun createPairingLink(code: String, userId: String): Result<Unit> {
        return try {
            val linkData = hashMapOf(
                "id" to code,
                "userId" to userId,
                "pairedUserId" to "",
                "pairedDeviceName" to "",
                "lastPing" to FieldValue.serverTimestamp()
            )
            db.collection("pairing_links").document(code).set(linkData).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Error creating pairing link", e)
            Result.failure(e)
        }
    }

    suspend fun joinPairingLink(code: String, userId: String, deviceName: String): Result<String> {
        return try {
            val docRef = db.collection("pairing_links").document(code)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(Exception("Pairing code not found"))
            }
            val ownerUserId = snapshot.getString("userId") ?: ""
            if (ownerUserId == userId) {
                return Result.failure(Exception("Cannot pair with your own device"))
            }

            docRef.update(
                mapOf(
                    "pairedUserId" to userId,
                    "pairedDeviceName" to deviceName,
                    "lastPing" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(ownerUserId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Error joining pairing link", e)
            Result.failure(e)
        }
    }

    suspend fun sendRemoteRingCommand(targetUserId: String, senderUserId: String): Result<Unit> {
        return try {
            val cmdData = hashMapOf(
                "id" to java.util.UUID.randomUUID().toString(),
                "targetUserId" to targetUserId,
                "senderUserId" to senderUserId,
                "command" to "RING",
                "timestamp" to FieldValue.serverTimestamp(),
                "status" to "PENDING"
            )
            db.collection("remote_commands").add(cmdData).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Error sending remote ring", e)
            Result.failure(e)
        }
    }
}
