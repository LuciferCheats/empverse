package com.example.data.local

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

@Entity(tableName = "empire_saves")
data class LocalEmpireSaveEntity(
    @PrimaryKey val saveKey: String,
    val payloadJson: String,
    val updatedAtMs: Long
)

@Dao
interface EmpireSaveDao {
    @Query("SELECT * FROM empire_saves WHERE saveKey = :key LIMIT 1")
    fun observeSave(key: String): Flow<LocalEmpireSaveEntity?>

    @Query("SELECT * FROM empire_saves WHERE saveKey = :key LIMIT 1")
    suspend fun getSave(key: String): LocalEmpireSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(entity: LocalEmpireSaveEntity)

    @Query("DELETE FROM empire_saves WHERE saveKey = :key")
    suspend fun deleteSave(key: String)
}

@Database(entities = [LocalEmpireSaveEntity::class], version = 1, exportSchema = false)
abstract class EmpireDatabase : RoomDatabase() {
    abstract fun empireSaveDao(): EmpireSaveDao

    companion object {
        @Volatile
        private var INSTANCE: EmpireDatabase? = null

        fun getInstance(context: Context): EmpireDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EmpireDatabase::class.java,
                    "empireverse_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
