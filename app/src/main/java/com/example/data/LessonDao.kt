package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.model.LessonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonDao {
  @Query("SELECT * FROM lessons ORDER BY createdAtMillis DESC")
  fun getAllLessons(): Flow<List<LessonEntity>>

  @Query(
    "SELECT * FROM lessons WHERE trackId = :trackId AND subjectId = :subjectId ORDER BY createdAtMillis DESC"
  )
  fun getLessonsByTrackAndSubject(trackId: String, subjectId: String): Flow<List<LessonEntity>>

  @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
  fun getLessonById(id: Long): Flow<LessonEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLesson(lesson: LessonEntity): Long

  @Query("UPDATE lessons SET isCompleted = :completed WHERE id = :id")
  suspend fun updateCompleted(id: Long, completed: Boolean)

  @Delete
  suspend fun deleteLesson(lesson: LessonEntity)
}
