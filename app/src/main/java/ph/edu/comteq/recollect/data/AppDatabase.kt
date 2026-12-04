package ph.edu.comteq.recollect.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Deck::class, Flashcard::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun recollectDao(): RecollectDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Runs only once, when the database file is first created
        private val sampleDataCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    val dao = INSTANCE?.recollectDao() ?: return@launch
                    sampleDecks.forEach { dao.insertDeck(it) }
                    sampleCards.forEach { dao.insertCard(it) }
                }
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "recollect.db"
                )
                    .addCallback(sampleDataCallback)
                    .build()
                    .also {
                        INSTANCE = it
                    }
            }
        }
    }
}
