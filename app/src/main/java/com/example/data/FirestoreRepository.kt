package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Lesson
import com.example.model.LessonContentType
import com.example.model.LessonProgress
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class FirestoreRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
  constructor(
    context: Context
  ) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun isBootstrappedAdmin(user: FirebaseUser?): Boolean {
    if (user == null) return false
    return user.isEmailVerified && user.email?.equals(ADMIN_EMAIL, ignoreCase = true) == true
  }

  fun observeIsAdmin(user: FirebaseUser?): Flow<Boolean> = flow {
    if (user == null) {
      emit(false)
      return@flow
    }
    if (isBootstrappedAdmin(user)) {
      emit(true)
      return@flow
    }
    val docPath = "admins/${user.uid}"
    emitAll(
      db.collection("admins")
        .document(user.uid)
        .snapshots()
        .map { snapshot -> snapshot.exists() }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == user.uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docPath)
          }
          emit(false)
        }
    )
  }

  fun observePublishedLessons(): Flow<List<Lesson>> = flow {
    val uid = requireUserId()
    val path = "lessons"
    emitAll(
      db.collection(path)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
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

  fun observeLessonById(lessonId: String): Flow<Lesson?> = flow {
    val uid = requireUserId()
    require(lessonId.isNotBlank() && lessonId.length <= 128 && LESSON_ID_REGEX.matches(lessonId)) {
      "Invalid lesson identifier."
    }
    val path = "lessons/$lessonId"
    emitAll(
      db.collection("lessons")
        .document(lessonId)
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) null
          else
            snapshot.toObject(
              Lesson::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeUserProgress(userId: String): Flow<Map<String, Boolean>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
    val path = "users/$uid/progress"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection("progress")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              LessonProgress::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .associate { it.lessonId to it.completed }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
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

  suspend fun publishLesson(
    trackId: String,
    subjectId: String,
    title: String,
    description: String,
    contentType: LessonContentType,
    resourceUrl: String,
  ): Result<Unit> {
    var docPath = "lessons"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim()
      val cleanDesc = description.trim()
      val cleanUrl = resourceUrl.trim()

      require(trackId in com.example.model.FoundationTracks.all.map { it.id }) {
        "Invalid course level selected."
      }
      require(subjectId in com.example.model.FoundationalSubjects.all.map { it.id }) {
        "Invalid subject selected."
      }
      require(cleanTitle.isNotEmpty() && cleanTitle.length <= 160) {
        "Lesson title must be between 1 and 160 characters."
      }
      require(cleanDesc.length <= 4000) {
        "Description must be 4000 characters or fewer."
      }
      require(cleanUrl.length <= 2000) { "Link URL is too long." }
      if (contentType != LessonContentType.NOTE || cleanUrl.isNotEmpty()) {
        require(com.example.security.UrlSecurityValidator.isSafeHttpsUrl(cleanUrl)) {
          "Please enter a valid public https:// link (no http:// or local addresses)."
        }
      }

      val docRef = db.collection("lessons").document()
      docPath = docRef.path

      val payload =
        mapOf(
          "trackId" to trackId,
          "subjectId" to subjectId,
          "title" to cleanTitle,
          "description" to cleanDesc,
          "contentType" to contentType.value,
          "resourceUrl" to cleanUrl,
          "published" to true,
          "authorId" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteLesson(lessonId: String): Result<Unit> {
    val docPath = "lessons/$lessonId"
    return try {
      requireUserId()
      require(lessonId.isNotBlank() && lessonId.length <= 128 && LESSON_ID_REGEX.matches(lessonId)) {
        "Invalid lesson identifier."
      }
      db.collection("lessons").document(lessonId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun setLessonCompleted(
    userId: String,
    lessonId: String,
    completed: Boolean,
  ): Result<Unit> {
    val docPath = "users/$userId/progress/$lessonId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(lessonId.isNotBlank() && lessonId.length <= 128 && LESSON_ID_REGEX.matches(lessonId)) {
        "Invalid lesson identifier."
      }

      val payload =
        mapOf(
          "completed" to completed,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("users")
        .document(uid)
        .collection("progress")
        .document(lessonId)
        .set(payload)
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  companion object {
    const val ADMIN_EMAIL = "Hemant1188para@gmail.com"
    private val LESSON_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
  }
}
