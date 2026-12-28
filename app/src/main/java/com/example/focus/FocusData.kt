package com.example.focus

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "focus_tasks")
data class FocusTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val completed: Boolean = false,
    val createdAt: Long = 0,
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long? = null,
    val taskTitle: String,
    val mode: String,
    val startedAt: Long,
    val completedAt: Long,
    val durationSeconds: Int,
)

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_tasks ORDER BY completed ASC, createdAt DESC")
    fun observeTasks(): Flow<List<FocusTaskEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC")
    fun observeSessions(): Flow<List<FocusSessionEntity>>

    @Insert
    suspend fun insertTask(task: FocusTaskEntity): Long

    @Query("UPDATE focus_tasks SET completed = :completed WHERE id = :id")
    suspend fun setTaskCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM focus_tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)

    @Query("DELETE FROM focus_tasks WHERE completed = 1")
    suspend fun deleteCompletedTasks()

    @Insert
    suspend fun insertSession(session: FocusSessionEntity)
}

@Database(
    entities = [FocusTaskEntity::class, FocusSessionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun focusDao(): FocusDao

    companion object {
        @Volatile
        private var INSTANCE: FocusDatabase? = null

        fun getInstance(context: Context): FocusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusDatabase::class.java,
                    "ritim_focus.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class FocusRepository(context: Context) {
    private val dao = FocusDatabase.getInstance(context).focusDao()

    val tasks: Flow<List<FocusTaskEntity>> = dao.observeTasks()
    val sessions: Flow<List<FocusSessionEntity>> = dao.observeSessions()

    suspend fun addTask(title: String): Long {
        return dao.insertTask(
            FocusTaskEntity(
                title = title,
                createdAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun setTaskCompleted(id: Long, completed: Boolean) {
        dao.setTaskCompleted(id, completed)
    }

    suspend fun deleteTask(id: Long) {
        dao.deleteTask(id)
    }

    suspend fun deleteCompletedTasks() {
        dao.deleteCompletedTasks()
    }

    suspend fun addSession(session: FocusSessionEntity) {
        dao.insertSession(session)
    }
}
