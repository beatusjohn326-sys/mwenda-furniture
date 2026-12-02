package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        FurnitureEntity::class,
        LocalCartItemEntity::class,
        LocalWishlistEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FurnitureDatabase : RoomDatabase() {

    abstract fun furnitureDao(): FurnitureDao
    abstract fun localCartDao(): LocalCartDao
    abstract fun localWishlistDao(): LocalWishlistDao

    companion object {
        @Volatile
        private var INSTANCE: FurnitureDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE furniture_products ADD COLUMN stockQuantity INTEGER NOT NULL DEFAULT 8")
                db.execSQL("ALTER TABLE furniture_products ADD COLUMN originalPrice INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE furniture_products ADD COLUMN isFeatured INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE furniture_products ADD COLUMN soldCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE furniture_products ADD COLUMN averageRating REAL NOT NULL DEFAULT 4.8")
                db.execSQL("ALTER TABLE furniture_products ADD COLUMN reviewCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `local_cart_items` (`productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `category` TEXT NOT NULL, `unitPrice` INTEGER NOT NULL, `quantity` INTEGER NOT NULL, `imagePath` TEXT NOT NULL, `iconEmoji` TEXT NOT NULL, `woodType` TEXT NOT NULL, `dimensions` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`productId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `local_wishlist_items` (`productId` INTEGER NOT NULL, `productName` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`productId`))"
                )
            }
        }

        fun getDatabase(context: Context, scope: CoroutineScope): FurnitureDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FurnitureDatabase::class.java,
                    "mwenda_furniture_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(FurnitureDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class FurnitureDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        seedDefaultCatalog(database.furnitureDao())
                    }
                }
            }
        }

        fun getDefault40Products(): List<FurnitureEntity> = listOf(
            // --- VITANDA (BEDS) ---
            FurnitureEntity(
                id = 1L,
                name = "Kitanda cha Kisasa",
                category = "Vitanda",
                price = 300000L,
                description = "Kitanda imara cha mbao ngumu ya mninga, kimechongwa kwa ustadi wa hali ya juu na kung'arishwa kwa varnish ya kuzuia unyevu na wadudu. Kinadumu miaka mingi.",
                woodType = "Mbao ya Mninga",
                dimensions = "6 x 6 ft (King Size)",
                iconEmoji = "🛏️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 2L,
                name = "Kitanda cha Watoto (Bunk Bed)",
                category = "Vitanda",
                price = 380000L,
                description = "Kitanda cha ghorofa mbili kwa ajili ya watoto chenye ngazi imara, kingo salama za kuzuia kuanguka, na droo mbili chini kwa ajili ya kuhifadhi.",
                woodType = "Mbao ya Mkongo / Pine",
                dimensions = "3 x 6 ft (Double Deck)",
                iconEmoji = "🛏️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 3L,
                name = "Kitanda cha Queen Size (5x6 ft)",
                category = "Vitanda",
                price = 400000L,
                description = "Kitanda cha ukubwa wa wastani kinachofaa vyumba vingi vya kulala, mbao imara iliyonyooka bila fundo zenye kasoro.",
                woodType = "Mbao ya Mninga",
                dimensions = "5 x 6 ft (Queen Size)",
                iconEmoji = "🛏️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 4L,
                name = "Kitanda cha Kifahari cha Nakshi (Executive)",
                category = "Vitanda",
                price = 650000L,
                description = "Kitanda cha hadhi ya juu chenye kichwa kirefu chenye nakshi za kipekee na kitambaa cha ngozi cha kuvutia.",
                woodType = "Mbao ya Mkongo",
                dimensions = "6 x 6 ft",
                iconEmoji = "👑",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 5L,
                name = "Kitanda cha Single (3x6 ft)",
                category = "Vitanda",
                price = 220000L,
                description = "Kitanda kimoja cha kijana au mgeni, imara na kisichopiga kelele kikiwa kimetengenezwa kwa mbao iliyokaushwa.",
                woodType = "Mninga / Mkongo",
                dimensions = "3 x 6 ft",
                iconEmoji = "🛏️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 6L,
                name = "Kitanda chenye Droo za Chini (Storage Bed)",
                category = "Vitanda",
                price = 480000L,
                description = "Kitanda cha kisasa chenye nafasi kubwa ya droo mbili kubwa chini kwa kuhifadhia mashuka na nguo.",
                woodType = "Mbao ya Mninga",
                dimensions = "5 x 6 ft",
                iconEmoji = "🛏️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 7L,
                name = "Kitanda cha Sofa kinachofunguka (Sofa Bed)",
                category = "Vitanda",
                price = 520000L,
                description = "Samani ya matumizi mawili: sofa ya kukalia mchana na kitanda cha kulala usiku, inafaa sana vyumba vyenye nafasi ndogo.",
                woodType = "Fremu ya Mninga + Sponji Nzito",
                dimensions = "Upana 150cm (Inapofunguliwa)",
                iconEmoji = "🛋️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 8L,
                name = "Kitanda cha Nguzo 4 (Poster Bed 6x6 ft)",
                category = "Vitanda",
                price = 750000L,
                description = "Kitanda cha asili cha nguzo nne za kuning'iniza chandarua cha kifalme, muundo maridadi wa kitamaduni.",
                woodType = "Mninga Asilia",
                dimensions = "6 x 6 ft",
                iconEmoji = "🛏️",
                imagePath = ""
            ),

            // --- MAKABATI (WARDROBES & CUPBOARDS) ---
            FurnitureEntity(
                id = 9L,
                name = "Kabati la Nguo (Milango 3)",
                category = "Makabati",
                price = 550000L,
                description = "Kabati kubwa la kisasa lenye sehemu 3 za kuning'iniza nguo, droo 4 za siri zenye kufuli, na kioo kirefu cha kujiangalia.",
                woodType = "Mbao Ngumu + Plywood Imara",
                dimensions = "Upana 1.8m x Urefu 2.1m",
                iconEmoji = "🚪",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 10L,
                name = "Kabati Kubwa la Familia (Milango 4)",
                category = "Makabati",
                price = 850000L,
                description = "Kabati kubwa la nguo lenye sehemu nne, droo sita zenye kufuli, vioo viwili vikubwa na sehemu maalum ya mikoba.",
                woodType = "Mbao Ngumu + Marine Board",
                dimensions = "Upana 2.4m x Urefu 2.2m",
                iconEmoji = "🚪",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 11L,
                name = "Kabati la Nguo Milango Miwili",
                category = "Makabati",
                price = 230000L,
                description = "Kabati nadhifu linalotoshea chumba kidogo cha watoto au wageni, lenye sehemu ya kuning'iniza na rafu 3.",
                woodType = "Mninga & Plywood",
                dimensions = "Upana 1.2m x Urefu 1.9m",
                iconEmoji = "🚪",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 12L,
                name = "Kabati la Vyombo vya Jikoni (Kitchen Cabinet)",
                category = "Makabati",
                price = 480000L,
                description = "Kabati la jikoni la kisasa lenye sehemu ya kuwekea sahani na vikombe, pamoja na droo za vijiko na meza ya juu.",
                woodType = "Mbao Isiyoingiza Maji",
                dimensions = "Urefu 2.0m x Kimo 90cm",
                iconEmoji = "🍽️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 13L,
                name = "Kabati la Vioo la Sebuleni (Showcase Cabinet)",
                category = "Makabati",
                price = 580000L,
                description = "Kabati la vioo vya kisasa la kuonyeshea zawadi, vikombe na mapambo ya sebuleni lenye mbao nzito zilizong'arishwa.",
                woodType = "Mninga & Vioo Vizito",
                dimensions = "Upana 1.5m x Urefu 2.0m",
                iconEmoji = "🏆",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 14L,
                name = "Kabati la Vitabu na Nyaraka (Bookshelf Library)",
                category = "Makabati",
                price = 340000L,
                description = "Rafu imara ya vitabu na mafaili ya ofisi au maktaba ya nyumbani yenye sehemu tano za kuhifadhia.",
                woodType = "Mbao ya Mninga",
                dimensions = "Upana 1.0m x Urefu 1.9m",
                iconEmoji = "📚",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 15L,
                name = "Kabati la Viatu (Shoe Rack Milango 3)",
                category = "Makabati",
                price = 180000L,
                description = "Kabati zuri la kuweka viatu ukumbini linalozuia harufu na vumbi, lenye uwezo wa jozi 18 za viatu.",
                woodType = "Mbao ya Asili",
                dimensions = "Upana 90cm x Urefu 100cm",
                iconEmoji = "👞",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 16L,
                name = "Kabati la Kuteleza la Nguo (Sliding Wardrobe)",
                category = "Makabati",
                price = 920000L,
                description = "Kabati la kisasa milango ya kuteleza kwenye reli za aluminium isiyochukua nafasi ya kufungukia chumbani.",
                woodType = "Mninga & Formica",
                dimensions = "Upana 2.0m x Urefu 2.2m",
                iconEmoji = "🚪",
                imagePath = ""
            ),

            // --- SOFA & SEBULENI (LIVING ROOM) ---
            FurnitureEntity(
                id = 17L,
                name = "Sofa Seti ya Sebuleni (L-Shape)",
                category = "Sofa",
                price = 780000L,
                description = "Sofa ya kisasa ya kitambaa kigumu cha velvet kisichoingiza vumbi haraka, na sponji ya density ya juu inayokaa muda mrefu bila kubonyea.",
                woodType = "Fremu ya Mkongo Imara",
                dimensions = "Seti ya Watu 7 (Modular L-Shape)",
                iconEmoji = "🛋️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 18L,
                name = "Sofa Seti Kamili (Watu 5: 3+1+1)",
                category = "Sofa",
                price = 850000L,
                description = "Seti ya sofa tatu: moja ya watu 3 na mbili za mtu mmoja mmoja, kitambaa kigumu na mito minene ya mgongo.",
                woodType = "Fremu ya Mkongo",
                dimensions = "Seti ya Watu 5",
                iconEmoji = "🛋️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 19L,
                name = "Sofa Seti ya Ngozi (Leatherette 7-Seater)",
                category = "Sofa",
                price = 1200000L,
                description = "Sofa ya kifahari ya ngozi laini ya leatherette rahisi kusafisha, inafaa sebule ya kisasa au ofisi ya hadhi ya juu.",
                woodType = "Fremu ya Mkongo + Ngozi",
                dimensions = "Seti ya Watu 7",
                iconEmoji = "🛋️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 20L,
                name = "Sofa Ndogo ya Watu Wawili (Loveseat)",
                category = "Sofa",
                price = 320000L,
                description = "Sofa fupi ya watu wawili inayotosha vyema kwenye kona ya chumba cha kulala, ofisi au sebule ndogo.",
                woodType = "Mbao ya Mkongo & Velvet",
                dimensions = "Watu 2 (140cm)",
                iconEmoji = "🛋️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 21L,
                name = "Kiti cha Kifalme (Armchair / King Throne)",
                category = "Sofa",
                price = 280000L,
                description = "Kiti kimoja kikubwa cha heshima chenye mikono mipana na mgongo mrefu uliopambwa kwa vifungo vya nakshi.",
                woodType = "Mbao ya Mninga & Velvet",
                dimensions = "Mtu 1 (Kiti cha Heshima)",
                iconEmoji = "👑",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 22L,
                name = "Sofa ya U-Shape ya Familia Kubwa (10-Seater)",
                category = "Sofa",
                price = 1450000L,
                description = "Sofa kubwa inayozunguka sebule nzima kwa muundo wa U, inatosha familia nzima na wageni wengi.",
                woodType = "Fremu Imara ya Mkongo",
                dimensions = "Watu 10 (U-Shape)",
                iconEmoji = "🛋️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 23L,
                name = "Ottoman / Stool ya Sebuleni",
                category = "Sofa",
                price = 120000L,
                description = "Stool laini ya miguu ya sebuleni inayoweza kutumika kukalia au kuweka miguu wakati wa kupumzika.",
                woodType = "Mbao ya Mkongo",
                dimensions = "50cm x 50cm x 45cm",
                iconEmoji = "🪑",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 24L,
                name = "Sofa ya Mbao Wazi (Chesterfield Frame)",
                category = "Sofa",
                price = 950000L,
                description = "Sofa ya mbao zinazoonekana zilizong'arishwa vizuri zikiungana na mito ya kitambaa kizito cha jacquard.",
                woodType = "Mbao ya Mninga Halisi",
                dimensions = "Watu 6 (Seti ya 3+2+1)",
                iconEmoji = "🛋️",
                imagePath = ""
            ),

            // --- MEZA (TABLES & DINING) ---
            FurnitureEntity(
                id = 25L,
                name = "Meza ya Chakula + Viti 6",
                category = "Meza",
                price = 620000L,
                description = "Seti kamili ya meza ya kulia chakula ya mbao ya asili yenye viti sita vya kustarehesha vyenye migongo iliyochongwa vizuri.",
                woodType = "Mbao Halisi ya Mninga",
                dimensions = "Urefu 180cm x Upana 90cm",
                iconEmoji = "🪵",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 26L,
                name = "Meza ya Chakula ya Watu 8 (Family Dining Set)",
                category = "Meza",
                price = 880000L,
                description = "Meza ndefu ya heshima ya wanafamilia nane pamoja na viti 8 imara vya mninga vilivyopambwa vizuri.",
                woodType = "Mninga wa Asili",
                dimensions = "Urefu 220cm x Upana 100cm",
                iconEmoji = "🪵",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 27L,
                name = "Meza ya Chakula ya Watu 4 (Compact Dining)",
                category = "Meza",
                price = 420000L,
                description = "Meza ya duara au mraba yenye viti vinne inayoendana na jiko au eneo dogo la kulia chakula.",
                woodType = "Mbao ya Mninga",
                dimensions = "100cm x 100cm",
                iconEmoji = "🪵",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 28L,
                name = "Meza ya Kahawa ya Sebuleni (Coffee Table)",
                category = "Meza",
                price = 160000L,
                description = "Meza ndogo ya katikati ya sebule yenye kioo kizito cha juu na rafu ya chini ya kuwekea magazeti.",
                woodType = "Mbao ya Mninga & Kioo",
                dimensions = "110cm x 60cm x 45cm",
                iconEmoji = "☕",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 29L,
                name = "Meza ya Runinga ya Kisasa (TV Stand)",
                category = "Meza",
                price = 260000L,
                description = "Meza ya televisheni yenye milango miwili ya vioo, droo ya kati na nafasi ya dekoda na spika.",
                woodType = "Mninga & Plywood",
                dimensions = "Urefu 150cm x Kimo 55cm",
                iconEmoji = "📺",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 30L,
                name = "Meza Kubwa ya Runinga ya Ukutani (Wall TV Unit)",
                category = "Meza",
                price = 450000L,
                description = "Fremu kamili ya ukutani inayoweka TV ya nchi 43 hadi 75, ikiwa na rafu za mapambo na kabati ndogo chini.",
                woodType = "Mninga & Hardwood",
                dimensions = "Urefu 200cm x Kimo 160cm",
                iconEmoji = "📺",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 31L,
                name = "Meza ya Pembeni ya Kitanda (Nightstand)",
                category = "Meza",
                price = 85000L,
                description = "Kimeza kidogo cha pembeni ya kitanda chenye droo moja na nafasi ya taa ya kusomea au simu.",
                woodType = "Mbao ya Mninga",
                dimensions = "45cm x 40cm x 55cm",
                iconEmoji = "🪵",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 32L,
                name = "Meza ya Kujipodoa (Dressing Table + Kiti)",
                category = "Meza",
                price = 360000L,
                description = "Meza ya kioo kirefu na kiti kidogo, yenye droo sita ndogo za vipodozi, vito na manukato.",
                woodType = "Mninga & Kioo",
                dimensions = "Upana 110cm x Urefu 175cm",
                iconEmoji = "🪞",
                imagePath = ""
            ),

            // --- OFISI (OFFICE FURNITURE) ---
            FurnitureEntity(
                id = 33L,
                name = "Meza ya Ofisi / Study Desk",
                category = "Ofisi",
                price = 320000L,
                description = "Meza nadhifu ya kufanyia kazi au masomo nyumbani, yenye droo zenye funguo, nafasi ya CPU na kebo, na kiti cha ergonomic cha mbao.",
                woodType = "Mninga & Hardboard",
                dimensions = "120cm x 60cm x 75cm",
                iconEmoji = "💼",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 34L,
                name = "Meza ya Mkurugenzi (Executive Office Desk)",
                category = "Ofisi",
                price = 680000L,
                description = "Meza kubwa ya kiofisi yenye muundo wa L, droo zenye funguo pande zote, na sehemu ya wateja.",
                woodType = "Mninga Mzito",
                dimensions = "180cm x 140cm x 75cm",
                iconEmoji = "💼",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 35L,
                name = "Kiti cha Ofisi cha Mbao (Office Swivel Chair)",
                category = "Ofisi",
                price = 210000L,
                description = "Kiti cha kufanyia kazi cha mbao ya mninga chenye mito ya kukalia na kuegemea, imara sana.",
                woodType = "Mninga & Mto wa Ngozi",
                dimensions = "Standard Office Height",
                iconEmoji = "🪑",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 36L,
                name = "Meza ya Mikutano (Conference Table Watu 10)",
                category = "Ofisi",
                price = 1100000L,
                description = "Meza ndefu ya mikutano ya bodi au ofisi yenye nafasi ya watu 10 hadi 12 na mifereji ya nyaya.",
                woodType = "Mninga Halisi",
                dimensions = "Urefu 320cm x Upana 120cm",
                iconEmoji = "🏛️",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 37L,
                name = "Meza ya Mapokezi (Reception Counter Desk)",
                category = "Ofisi",
                price = 550000L,
                description = "Meza ya kisasa ya kaunta ya mapokezi ya wageni yenye kioo na nembo ya nakshi ya mbao mbele.",
                woodType = "Mninga & Glass Counter",
                dimensions = "Upana 160cm x Kimo 110cm",
                iconEmoji = "🏢",
                imagePath = ""
            ),

            // --- MILANGO NA VINGINEVYO (DOORS & SPECIALS) ---
            FurnitureEntity(
                id = 38L,
                name = "Mlango Mkuu wa Nakshi (Main Door)",
                category = "Milango",
                price = 290000L,
                description = "Mlango wa mbao nzito iliyokauka vizuri kiwandani, nakshi za kisasa za kiasili zinazodumu miaka mingi bila kupinda wala kupasuka.",
                woodType = "Mninga Imara wa Asili",
                dimensions = "Upana 90cm x Urefu 210cm",
                iconEmoji = "🚪",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 39L,
                name = "Mlango wa Ndani wa Chumba wenye Fremu",
                category = "Milango",
                price = 160000L,
                description = "Mlango wa ndani wa chumba au choo wenye mbao iliyokaushwa vizuri, kuzuia unyevu na kufunga imara.",
                woodType = "Mbao Imara ya Mninga",
                dimensions = "Upana 80cm x Urefu 205cm",
                iconEmoji = "🚪",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 40L,
                name = "Viti vya Kupumzikia (Coffee Chairs)",
                category = "Viti",
                price = 190000L,
                description = "Viti viwili vya pembeni vyenye mito milaini ya kitambaa pamoja na kimeza kidogo cha kahawa kwa ajili ya balcony, ukumbi au veranda.",
                woodType = "Mbao ya Mninga",
                dimensions = "Seti ya Viti 2 + Kimeza",
                iconEmoji = "🪑",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 41L,
                name = "Kiti na Meza vya Kusomea",
                category = "Ofisi",
                price = 35000L,
                description = "Kiti na meza vya mbao imara vya kusomea kwa wanafunzi au matumizi ya nyumbani, vyenye muundo thabiti na unaodumu.",
                woodType = "Mbao Ngumu ya Asili",
                dimensions = "Vipimo vya Kawaida vya Kusomea",
                iconEmoji = "🪑",
                imagePath = ""
            ),
            FurnitureEntity(
                id = 42L,
                name = "Meza ya Gesi",
                category = "Meza",
                price = 40000L,
                description = "Meza imara ya mbao iliyoundwa maalum kwa ajili ya kuwekea mtungi wa gesi na jiko la kupikia jikoni, salama na yenye kimo kinachofaa.",
                woodType = "Mbao Ngumu Isiyoingiza Maji",
                dimensions = "Standard Kitchen Gas Stand",
                iconEmoji = "🪵",
                imagePath = ""
            )
        )

        suspend fun seedDefaultCatalog(dao: FurnitureDao) {
            val defaults = getDefault40Products()
            val existing = dao.getAllProductsList()
            if (existing.isEmpty()) {
                dao.insertAll(defaults)
            } else {
                val existingNames = existing.map { it.name.trim().lowercase() }.toSet()
                val toAdd = defaults.filter { it.name.trim().lowercase() !in existingNames }
                if (toAdd.isNotEmpty()) {
                    dao.insertAll(toAdd)
                }

                // Ensure the 4 specific prices and names are strictly synchronized
                for (item in existing) {
                    when {
                        item.name.contains("Kitanda cha Kisasa", ignoreCase = true) && item.price != 300000L -> {
                            dao.updateProduct(item.copy(name = "Kitanda cha Kisasa", price = 300000L))
                        }
                        (item.name.contains("Kabati Ndogo la Nguo (Milango 2)", ignoreCase = true) ||
                         item.name.contains("Kabati la Nguo Milango Miwili", ignoreCase = true)) && item.price != 230000L -> {
                            dao.updateProduct(item.copy(name = "Kabati la Nguo Milango Miwili", price = 230000L))
                        }
                        item.name.equals("Kiti na Meza vya Kusomea", ignoreCase = true) && item.price != 35000L -> {
                            dao.updateProduct(item.copy(price = 35000L))
                        }
                        item.name.equals("Meza ya Gesi", ignoreCase = true) && item.price != 40000L -> {
                            dao.updateProduct(item.copy(price = 40000L))
                        }
                    }
                }
            }
        }
    }
}
