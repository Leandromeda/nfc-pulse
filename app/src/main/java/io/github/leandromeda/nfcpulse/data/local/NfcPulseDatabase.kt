package io.github.leandromeda.nfcpulse.data.local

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

@Entity(tableName = "tag_history")
data class TagHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uidHex: String,
    val chipModel: String,
    val manufacturer: String,
    val summary: String,
    val tagInfoJson: String,
    val isFavorite: Boolean = false,
    val note: String = "",
    val scannedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ndef_templates")
data class NdefTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val draftsJson: String,
    val recordCount: Int,
    val estimatedBytes: Int,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val triggerUid: String,
    val enabled: Boolean,
    val ruleJson: String,
    val runCount: Int,
    val createdAtMillis: Long
)

@Entity(tableName = "hce_profiles")
data class HceProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val profileJson: String,
    val isActive: Boolean
)

@Entity(tableName = "chameleon_cards")
data class ChameleonCardEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tagTypeCode: Int,
    val uidHex: String,
    val cardJson: String,
    val createdAtMillis: Long
)

@Dao
interface TagHistoryDao {
    @Query("SELECT * FROM tag_history ORDER BY scannedAtMillis DESC LIMIT 200")
    fun observeAll(): Flow<List<TagHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TagHistoryEntity): Long

    @Query("UPDATE tag_history SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE tag_history SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String)

    @Query("DELETE FROM tag_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tag_history")
    suspend fun clearAll()
}

@Dao
interface NdefTemplateDao {
    @Query("SELECT * FROM ndef_templates ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<NdefTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NdefTemplateEntity): Long

    @Query("UPDATE ndef_templates SET name = :name, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, name: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM ndef_templates WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AutomationRuleDao {
    @Query("SELECT * FROM automation_rules ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules WHERE enabled = 1 AND UPPER(triggerUid) = UPPER(:uid)")
    suspend fun findByUid(uid: String): List<AutomationRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AutomationRuleEntity)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface HceProfileDao {
    @Query("SELECT * FROM hce_profiles ORDER BY isActive DESC, name ASC")
    fun observeAll(): Flow<List<HceProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HceProfileEntity)

    @Query("UPDATE hce_profiles SET isActive = 0")
    suspend fun deactivateAll()

    @Query("UPDATE hce_profiles SET isActive = 1 WHERE id = :id")
    suspend fun activate(id: String)

    @Query("DELETE FROM hce_profiles WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ChameleonCardDao {
    @Query("SELECT * FROM chameleon_cards ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ChameleonCardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ChameleonCardEntity)

    @Query("DELETE FROM chameleon_cards WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [
        TagHistoryEntity::class,
        NdefTemplateEntity::class,
        AutomationRuleEntity::class,
        HceProfileEntity::class,
        ChameleonCardEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class NfcPulseDatabase : RoomDatabase() {
    abstract fun tagHistoryDao(): TagHistoryDao
    abstract fun ndefTemplateDao(): NdefTemplateDao
    abstract fun automationRuleDao(): AutomationRuleDao
    abstract fun hceProfileDao(): HceProfileDao
    abstract fun chameleonCardDao(): ChameleonCardDao

    companion object {
        @Volatile
        private var INSTANCE: NfcPulseDatabase? = null

        fun getInstance(context: Context): NfcPulseDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NfcPulseDatabase::class.java,
                    "nfc_pulse.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
