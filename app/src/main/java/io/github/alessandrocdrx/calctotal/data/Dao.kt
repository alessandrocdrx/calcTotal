package io.github.alessandrocdrx.calctotal.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CalcDao {
    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun session(id: Long): SessionEntity?

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    fun sessionsFlow(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY startedAt DESC")
    suspend fun sessions(): List<SessionEntity>

    @Insert
    suspend fun insertAnswer(answer: AnswerEntity): Long

    @Query("UPDATE answers SET recognitionIssue = 1 WHERE id = :id")
    suspend fun markRecognitionIssue(id: Long)

    @Query("SELECT * FROM answers ORDER BY timestamp")
    fun answersFlow(): Flow<List<AnswerEntity>>

    @Query("SELECT * FROM answers ORDER BY timestamp")
    suspend fun answers(): List<AnswerEntity>

    @Query("SELECT * FROM answers WHERE sessionId = :sessionId ORDER BY timestamp")
    suspend fun answersForSession(sessionId: Long): List<AnswerEntity>

    @Query("DELETE FROM answers")
    suspend fun clearAnswers()

    @Query("DELETE FROM sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM sessions WHERE answered = 0 AND endedAt IS NOT NULL")
    suspend fun deleteEmptySessions()
}
