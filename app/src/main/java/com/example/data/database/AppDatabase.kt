package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.DeckDao
import com.example.data.dao.FlashcardDao
import com.example.data.dao.ReviewLogDao
import com.example.data.model.CardStatus
import com.example.data.model.DeckEntity
import com.example.data.model.FlashcardEntity
import com.example.data.model.ReviewLogEntity
import com.example.data.model.SystemDeckType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DeckEntity::class, FlashcardEntity::class, ReviewLogEntity::class],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun deckDao(): DeckDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun reviewLogDao(): ReviewLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "german_flashcards_db"
                )
                .addCallback(DatabaseCallback(context.applicationContext))
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(private val context: Context) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    populateSeedData(database)
                }
            }
        }

        private suspend fun populateSeedData(db: AppDatabase) {
            val deckDao = db.deckDao()
            val cardDao = db.flashcardDao()

            // Seed Deck 1: Essential German Vocab A1
            val deck1Id = deckDao.insertDeck(
                DeckEntity(name = "Essential Vocab A1")
            )

            val deck1Cards = listOf(
                FlashcardEntity(
                    deckId = deck1Id,
                    germanQuestion = "Hallo, wie geht es dir?",
                    englishQuestion = "Hello, how are you?",
                    germanAnswer = "Mir geht es gut, danke!",
                    englishAnswer = "I am doing well, thank you!"
                ),
                FlashcardEntity(
                    deckId = deck1Id,
                    germanQuestion = "Wie heißen Sie?",
                    englishQuestion = "What is your name? (formal)",
                    germanAnswer = "Ich heiße Anna.",
                    englishAnswer = "My name is Anna."
                ),
                FlashcardEntity(
                    deckId = deck1Id,
                    germanQuestion = "Woher kommen Sie?",
                    englishQuestion = "Where are you from?",
                    germanAnswer = "Ich komme aus Deutschland.",
                    englishAnswer = "I come from Germany."
                ),
                FlashcardEntity(
                    deckId = deck1Id,
                    germanQuestion = "Sprechen Sie Englisch?",
                    englishQuestion = "Do you speak English?",
                    germanAnswer = "Ja, ein bisschen.",
                    englishAnswer = "Yes, a little bit."
                ),
                FlashcardEntity(
                    deckId = deck1Id,
                    germanQuestion = "Entschuldigung, wo ist die Toilette?",
                    englishQuestion = "Excuse me, where is the restroom?",
                    germanAnswer = "Die Toilette ist dort drüben.",
                    englishAnswer = "The restroom is over there."
                ),
                FlashcardEntity(
                    deckId = deck1Id,
                    germanQuestion = "Was kostet das?",
                    englishQuestion = "How much does that cost?",
                    germanAnswer = "Das kostet fünf Euro.",
                    englishAnswer = "That costs five euros."
                ),
                FlashcardEntity(
                    deckId = deck1Id,
                    germanQuestion = "Ich hätte gerne einen Kaffee.",
                    englishQuestion = "I would like a coffee.",
                    germanAnswer = "Sehr gerne, kommt sofort!",
                    englishAnswer = "With pleasure, coming right up!"
                ),
                FlashcardEntity(
                    deckId = deck1Id,
                    germanQuestion = "Können Sie mir bitte helfen?",
                    englishQuestion = "Can you please help me?",
                    germanAnswer = "Ja natürlich, wie kann ich helfen?",
                    englishAnswer = "Yes of course, how can I help?"
                )
            )
            cardDao.insertCards(deck1Cards)

            // Seed Deck 2: Common Travel & Dining B1
            val deck2Id = deckDao.insertDeck(
                DeckEntity(name = "Travel & Dining B1")
            )

            val deck2Cards = listOf(
                FlashcardEntity(
                    deckId = deck2Id,
                    germanQuestion = "Können wir bitte bestellen?",
                    englishQuestion = "Can we order please?",
                    germanAnswer = "Ja, ich komme sofort zu Ihnen.",
                    englishAnswer = "Yes, I'll be right with you."
                ),
                FlashcardEntity(
                    deckId = deck2Id,
                    germanQuestion = "Gibt es hier vegetarische Gerichte?",
                    englishQuestion = "Are there vegetarian dishes here?",
                    germanAnswer = "Ja, unsere Speisekarte hat viele Optionen.",
                    englishAnswer = "Yes, our menu has many options."
                ),
                FlashcardEntity(
                    deckId = deck2Id,
                    germanQuestion = "Wann fährt der nächste Zug nach Berlin?",
                    englishQuestion = "When does the next train to Berlin leave?",
                    germanAnswer = "Der nächste Zug fährt um 14:30 Uhr ab.",
                    englishAnswer = "The next train leaves at 2:30 PM."
                ),
                FlashcardEntity(
                    deckId = deck2Id,
                    germanQuestion = "Kann ich mit Karte bezahlen?",
                    englishQuestion = "Can I pay by card?",
                    germanAnswer = "Ja, Kartenzahlung ist möglich.",
                    englishAnswer = "Yes, card payment is available."
                ),
                FlashcardEntity(
                    deckId = deck2Id,
                    germanQuestion = "Wir möchten bitte bezahlen.",
                    englishQuestion = "We would like to pay, please.",
                    germanAnswer = "Zusammen oder getrennt?",
                    englishAnswer = "Together or separately?"
                )
            )
            cardDao.insertCards(deck2Cards)
        }
    }
}
