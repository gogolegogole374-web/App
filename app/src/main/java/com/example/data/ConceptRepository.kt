package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ConceptStatus
import com.example.model.ViralConcept
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ConceptRepository(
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

    fun observeConcepts(userId: String): Flow<List<ViralConcept>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user observation." }
        val path = "users/$uid/concepts"
        emitAll(
            db.collection("users").document(uid).collection("concepts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ViralConcept::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveConcept(concept: ViralConcept): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/concepts"
        return try {
            val uid = requireUserId()
            val topic = concept.topic.trim().take(200)
            val niche = concept.niche.trim().take(60).ifBlank { "General" }
            val platform = concept.platform.trim().take(40).ifBlank { "YouTube Long" }
            val tone = concept.tone.trim().take(40).ifBlank { "High-Energy" }
            require(topic.isNotEmpty()) { "Topic cannot be empty." }

            val docRef = db.collection("users").document(uid).collection("concepts").document()
            docPath = docRef.path

            val hooksMaps = concept.hooks.take(10).map { hook ->
                mapOf(
                    "category" to hook.category.take(60),
                    "spokenLine" to hook.spokenLine.take(500),
                    "visualCue" to hook.visualCue.take(400),
                    "retentionScore" to hook.retentionScore.coerceIn(0L, 100L)
                )
            }
            val titlesMaps = concept.titles.take(10).map { title ->
                mapOf(
                    "title" to title.title.take(200),
                    "ctrTrigger" to title.ctrTrigger.take(80),
                    "predictedCtr" to title.predictedCtr.coerceIn(0L, 100L)
                )
            }
            val thumbsMaps = concept.thumbnailConcepts.take(6).map { thumb ->
                mapOf(
                    "conceptName" to thumb.conceptName.take(100),
                    "composition" to thumb.composition.take(500),
                    "overlayText" to thumb.overlayText.take(60),
                    "colorHexes" to thumb.colorHexes.take(5),
                    "eyeTrackTip" to thumb.eyeTrackTip.take(300)
                )
            }

            val payload = mapOf(
                "userId" to uid,
                "topic" to topic,
                "niche" to niche,
                "platform" to platform,
                "tone" to tone,
                "status" to ConceptStatus.fromRaw(concept.status).name,
                "notes" to concept.notes.take(1000),
                "viralScore" to concept.viralScore.coerceIn(0L, 100L),
                "selectedHook" to concept.selectedHook.take(500),
                "selectedTitle" to concept.selectedTitle.take(200),
                "hooks" to hooksMaps,
                "titles" to titlesMaps,
                "thumbnailConcepts" to thumbsMaps,
                "scriptOutline" to concept.scriptOutline.take(3000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateConceptMeta(
        conceptId: String,
        status: ConceptStatus,
        notes: String,
        selectedHook: String,
        selectedTitle: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/concepts/$conceptId"
        return try {
            val uid = requireUserId()
            require(conceptId.isNotBlank()) { "Concept ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("concepts").document(conceptId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "status" to status.name,
                    "notes" to notes.take(1000),
                    "selectedHook" to selectedHook.take(500),
                    "selectedTitle" to selectedTitle.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteConcept(conceptId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/concepts/$conceptId"
        return try {
            val uid = requireUserId()
            require(conceptId.isNotBlank()) { "Concept ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("concepts").document(conceptId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
