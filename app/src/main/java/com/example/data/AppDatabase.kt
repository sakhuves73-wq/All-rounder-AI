package com.example.data

import android.content.Context
import androidx.room.*
import com.example.model.ChatEntity
import com.example.model.TransactionEntity
import com.example.model.MediaEntity
import com.example.model.AutomationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_history ORDER BY timestamp ASC")
    fun getChatHistory(): Flow<List<ChatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatEntity)

    @Query("DELETE FROM chat_history")
    suspend fun clearChat()
}

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallet_transactions ORDER BY timestamp DESC")
    fun getTransactions(): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Query("SELECT SUM(coins) FROM wallet_transactions WHERE status = 'COMPLETED'")
    fun getTotalCoinsFlow(): Flow<Int?>
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items ORDER BY timestamp DESC")
    fun getMediaItems(): Flow<List<MediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedia(media: MediaEntity)

    @Delete
    suspend fun deleteMedia(media: MediaEntity)

    @Query("UPDATE media_items SET isDownloaded = 1 WHERE id = :id")
    suspend fun markAsDownloaded(id: Int)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_tasks ORDER BY timestamp DESC")
    fun getAutomationTasks(): Flow<List<AutomationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: AutomationEntity)

    @Query("UPDATE automation_tasks SET isEnabled = :enabled WHERE id = :id")
    suspend fun toggleTask(id: Int, enabled: Boolean)

    @Delete
    suspend fun deleteTask(task: AutomationEntity)
}

@Database(
    entities = [ChatEntity::class, TransactionEntity::class, MediaEntity::class, AutomationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun walletDao(): WalletDao
    abstract fun mediaDao(): MediaDao
    abstract fun automationDao(): AutomationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "omni_ai_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class OmniRepository(private val db: AppDatabase) {
    val chatHistory: Flow<List<ChatEntity>> = db.chatDao().getChatHistory()
    val transactions: Flow<List<TransactionEntity>> = db.walletDao().getTransactions()
    val totalCoins: Flow<Int?> = db.walletDao().getTotalCoinsFlow()
    val mediaItems: Flow<List<MediaEntity>> = db.mediaDao().getMediaItems()
    val automationTasks: Flow<List<AutomationEntity>> = db.automationDao().getAutomationTasks()

    // Chat
    suspend fun insertMessage(message: ChatEntity) = db.chatDao().insertMessage(message)
    suspend fun clearChat() = db.chatDao().clearChat()

    // Wallet
    suspend fun addTransaction(transaction: TransactionEntity) = db.walletDao().insertTransaction(transaction)

    // Media
    suspend fun addMedia(media: MediaEntity) = db.mediaDao().insertMedia(media)
    suspend fun deleteMedia(media: MediaEntity) = db.mediaDao().deleteMedia(media)
    suspend fun downloadMedia(id: Int) = db.mediaDao().markAsDownloaded(id)

    // Automation
    suspend fun addTask(task: AutomationEntity) = db.automationDao().insertTask(task)
    suspend fun toggleTask(id: Int, enabled: Boolean) = db.automationDao().toggleTask(id, enabled)
    suspend fun deleteTask(task: AutomationEntity) = db.automationDao().deleteTask(task)
}
