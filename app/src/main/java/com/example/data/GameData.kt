package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chapter_progress")
data class ChapterProgressEntity(
    @PrimaryKey val chapterIndex: Int,
    val unlocked: Boolean = false,
    val completed: Boolean = false,
    val bestScore: Int = 0,
    val bestTimeSeconds: Int = 0,
    val bestHeadshots: Int = 0,
    val stars: Int = 0,
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val lookSensitivity: Float = 1.0f,
    val masterVolume: Float = 0.85f,
    val ambientEnabled: Boolean = true,
    val invertY: Boolean = false,
    val aimAssist: Boolean = true,
    val autoFire: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val graphicsQuality: Int = 2, // 0=Düşük, 1=Orta, 2=Yüksek
    val arenaBestScore: Int = 0,
    val arenaBestWave: Int = 0,
)

@Entity(tableName = "unlocked_lore")
data class UnlockedLoreEntity(
    @PrimaryKey val loreId: String,
    val unlockedAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface GameDao {
    @Query("SELECT * FROM chapter_progress ORDER BY chapterIndex ASC")
    fun observeProgress(): Flow<List<ChapterProgressEntity>>

    @Query("SELECT * FROM chapter_progress ORDER BY chapterIndex ASC")
    suspend fun getProgressOnce(): List<ChapterProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entry: ChapterProgressEntity)

    @Query("DELETE FROM chapter_progress")
    suspend fun clearProgress()

    @Query("SELECT * FROM game_settings WHERE id = 1")
    fun observeSettings(): Flow<GameSettingsEntity?>

    @Query("SELECT * FROM game_settings WHERE id = 1")
    suspend fun getSettingsOnce(): GameSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: GameSettingsEntity)

    @Query("SELECT * FROM unlocked_lore")
    fun observeLore(): Flow<List<UnlockedLoreEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLore(entry: UnlockedLoreEntity)

    @Query("DELETE FROM unlocked_lore")
    suspend fun clearLore()
}

@Database(
    entities = [
        ChapterProgressEntity::class,
        GameSettingsEntity::class,
        UnlockedLoreEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class KaymakDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: KaymakDatabase? = null

        fun getInstance(context: Context): KaymakDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KaymakDatabase::class.java,
                    "kaymak_fps.db",
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}

class GameRepository(context: Context) {
    private val dao = KaymakDatabase.getInstance(context).gameDao()

    val progressFlow: Flow<List<ChapterProgressEntity>> = dao.observeProgress()
    val settingsFlow: Flow<GameSettingsEntity?> = dao.observeSettings()
    val loreFlow: Flow<List<UnlockedLoreEntity>> = dao.observeLore()

    suspend fun ensureDefaults() {
        val current = dao.getProgressOnce()
        if (current.isEmpty()) {
            dao.upsertProgress(ChapterProgressEntity(chapterIndex = 0, unlocked = true))
            for (i in 1 until 8) {
                dao.upsertProgress(ChapterProgressEntity(chapterIndex = i, unlocked = false))
            }
        }
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(GameSettingsEntity())
        }
    }

    suspend fun recordChapterVictory(
        chapterIndex: Int,
        score: Int,
        timeSeconds: Int,
        headshots: Int,
        stars: Int,
    ) {
        val all = dao.getProgressOnce().associateBy { it.chapterIndex }
        val existing = all[chapterIndex] ?: ChapterProgressEntity(chapterIndex, unlocked = true)
        dao.upsertProgress(
            existing.copy(
                unlocked = true,
                completed = true,
                bestScore = maxOf(existing.bestScore, score),
                bestTimeSeconds = if (existing.bestTimeSeconds == 0) timeSeconds else minOf(existing.bestTimeSeconds, timeSeconds),
                bestHeadshots = maxOf(existing.bestHeadshots, headshots),
                stars = maxOf(existing.stars, stars),
            )
        )
        if (chapterIndex + 1 < 8) {
            val next = all[chapterIndex + 1] ?: ChapterProgressEntity(chapterIndex + 1)
            if (!next.unlocked) {
                dao.upsertProgress(next.copy(unlocked = true))
            }
        }
    }

    suspend fun recordArenaResult(score: Int, wave: Int) {
        val s = dao.getSettingsOnce() ?: GameSettingsEntity()
        dao.upsertSettings(
            s.copy(
                arenaBestScore = maxOf(s.arenaBestScore, score),
                arenaBestWave = maxOf(s.arenaBestWave, wave),
            )
        )
    }

    suspend fun saveSettings(settings: GameSettingsEntity) {
        dao.upsertSettings(settings)
    }

    suspend fun unlockLore(loreId: String) {
        dao.insertLore(UnlockedLoreEntity(loreId = loreId))
    }

    suspend fun resetCampaign() {
        dao.clearProgress()
        dao.clearLore()
        ensureDefaults()
    }
}
