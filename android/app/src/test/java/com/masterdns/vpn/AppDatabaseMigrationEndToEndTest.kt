package com.masterdns.vpn

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.masterdns.vpn.data.local.AppDatabase
import com.masterdns.vpn.data.local.ProfileMigrations
import com.masterdns.vpn.data.local.SubscriptionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end Room migration tests that open real SQLite database files through
 * [AppDatabase] so Room executes its full schema validation (`onValidateSchema`),
 * migration chaining (1 -> 2 -> 3 and 2 -> 3), and DAO queries.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AppDatabaseMigrationEndToEndTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val createdDbNames = mutableListOf<String>()

    @Before
    fun setUp() {
        cleanUpBackups()
    }

    @After
    fun tearDown() {
        createdDbNames.forEach { context.deleteDatabase(it) }
        createdDbNames.clear()
        cleanUpBackups()
    }

    private fun cleanUpBackups() {
        context.noBackupFilesDir
            .listFiles { f -> f.name.startsWith("profiles_backup_") }
            ?.forEach { it.delete() }
    }

    private fun createRawDb(name: String, version: Int, onCreateSql: (SupportSQLiteDatabase) -> Unit) {
        createdDbNames.add(name)
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        onCreateSql(db)
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        helper.writableDatabase.close()
        helper.close()
    }

    private fun openMigratedRoomDb(name: String): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(*ProfileMigrations.all(context))
            .fallbackToDestructiveMigrationOnDowngrade()
            .allowMainThreadQueries()
            .build()
    }

    @Test
    fun upgradeV1ToV3_validatesSchema_preservesProfiles_andMigratesLegacyStrategies() = runTest {
        val dbName = "test_upgrade_v1_to_v3.db"
        createRawDb(dbName, version = 1) { db ->
            // Exact v1 schema shipped in v1.0.1 .. v1.2.4
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS profiles (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    domains TEXT NOT NULL,
                    encryptionMethod INTEGER NOT NULL,
                    encryptionKey TEXT NOT NULL,
                    protocolType TEXT NOT NULL,
                    listenPort INTEGER NOT NULL,
                    resolvers TEXT NOT NULL,
                    resolverBalancingStrategy INTEGER NOT NULL,
                    packetDuplicationCount INTEGER NOT NULL,
                    setupPacketDuplicationCount INTEGER NOT NULL,
                    uploadCompression INTEGER NOT NULL,
                    downloadCompression INTEGER NOT NULL,
                    logLevel TEXT NOT NULL,
                    isSelected INTEGER NOT NULL,
                    advancedJson TEXT NOT NULL,
                    createdAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO profiles (
                    name, domains, encryptionMethod, encryptionKey, protocolType,
                    listenPort, resolvers, resolverBalancingStrategy, packetDuplicationCount,
                    setupPacketDuplicationCount, uploadCompression, downloadCompression, logLevel,
                    isSelected, advancedJson, createdAt
                ) VALUES
                    ('FromV1_0_1', '["a.example.com"]', 1, 'k0', 'SOCKS5', 18000, '8.8.8.8', 0, 2, 2, 0, 0, 'INFO', 0, '{"OLD_OBSOLETE_KEY":"1"}', 100),
                    ('FromV1_0_4', '["b.example.com"]', 2, 'k2', 'SOCKS5', 18000, '1.1.1.1', 2, 2, 2, 0, 0, 'INFO', 0, '{}', 200),
                    ('FromV1_2_4', '["c.example.com"]', 1, 'k3', 'TCP', 18001, '9.9.9.9', 3, 3, 4, 1, 2, 'DEBUG', 1, '{"MAX_UPLOAD_MTU":"120"}', 300),
                    ('CustomStrat', '["d.example.com"]', 3, 'k6', 'SOCKS5', 18002, '4.2.2.4', 6, 3, 4, 0, 0, 'INFO', 0, '{}', 400)
                """.trimIndent()
            )
        }

        val roomDb = openMigratedRoomDb(dbName)
        try {
            val profiles = roomDb.profileDao().getAllProfiles().first().associateBy { it.name }
            assertThat(profiles).hasSize(4)

            // v1.0.1 legacy invalid strategy 0 -> migrated to 9
            assertThat(profiles["FromV1_0_1"]!!.resolverBalancingStrategy).isEqualTo(9)
            assertThat(profiles["FromV1_0_1"]!!.subscriptionId).isNull()

            // v1.0.4 valid Round-Robin strategy 2 -> preserved
            assertThat(profiles["FromV1_0_4"]!!.resolverBalancingStrategy).isEqualTo(2)

            // v1.2.4 old default strategy 3 -> migrated to 9; all other fields preserved
            val p124 = profiles["FromV1_2_4"]!!
            assertThat(p124.resolverBalancingStrategy).isEqualTo(9)
            assertThat(p124.isSelected).isTrue()
            assertThat(p124.protocolType).isEqualTo("TCP")
            assertThat(p124.listenPort).isEqualTo(18001)
            assertThat(p124.advancedJson).isEqualTo("""{"MAX_UPLOAD_MTU":"120"}""")
            assertThat(p124.subscriptionId).isNull()

            // Custom strategy 6 -> preserved
            assertThat(profiles["CustomStrat"]!!.resolverBalancingStrategy).isEqualTo(6)

            // Subscriptions table is live and usable after migration
            val subId = roomDb.subscriptionDao().insertSubscription(
                SubscriptionEntity(name = "MySub", url = "https://example.com/sub", lastUpdated = 500L)
            )
            assertThat(subId).isGreaterThan(0L)
            val subs = roomDb.subscriptionDao().getAllSubscriptions().first()
            assertThat(subs).hasSize(1)
            assertThat(subs.first().name).isEqualTo("MySub")

            // Both safety export backups were created (within MAX_KEPT_BACKUPS = 2)
            val backups = context.noBackupFilesDir
                .listFiles { f -> f.name.startsWith("profiles_backup_") }
                ?.map { it.name }
                ?: emptyList()
            assertThat(backups).hasSize(2)
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun upgradeV2ToV3_validatesSchema_preservesProfilesAndSubscriptions() = runTest {
        val dbName = "test_upgrade_v2_to_v3.db"
        createRawDb(dbName, version = 2) { db ->
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS profiles (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    domains TEXT NOT NULL,
                    encryptionMethod INTEGER NOT NULL,
                    encryptionKey TEXT NOT NULL,
                    protocolType TEXT NOT NULL,
                    listenPort INTEGER NOT NULL,
                    resolvers TEXT NOT NULL,
                    resolverBalancingStrategy INTEGER NOT NULL,
                    packetDuplicationCount INTEGER NOT NULL,
                    setupPacketDuplicationCount INTEGER NOT NULL,
                    uploadCompression INTEGER NOT NULL,
                    downloadCompression INTEGER NOT NULL,
                    logLevel TEXT NOT NULL,
                    isSelected INTEGER NOT NULL,
                    advancedJson TEXT NOT NULL,
                    createdAt INTEGER NOT NULL,
                    subscriptionId INTEGER
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS subscriptions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    url TEXT NOT NULL,
                    lastUpdated INTEGER NOT NULL,
                    profileCount INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO subscriptions (id, name, url, lastUpdated, profileCount)
                VALUES (10, 'TeamSub', 'https://example.com/team', 12345, 1)
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO profiles (
                    name, domains, encryptionMethod, encryptionKey, protocolType,
                    listenPort, resolvers, resolverBalancingStrategy, packetDuplicationCount,
                    setupPacketDuplicationCount, uploadCompression, downloadCompression, logLevel,
                    isSelected, advancedJson, createdAt, subscriptionId
                ) VALUES
                    ('SubNode', '["sub.example.com"]', 1, 'ksub', 'SOCKS5', 18000, '8.8.8.8', 3, 3, 4, 0, 0, 'INFO', 1, '{}', 1000, 10),
                    ('ManualNode', '["man.example.com"]', 1, 'kman', 'SOCKS5', 18000, '1.1.1.1', 7, 3, 4, 0, 0, 'INFO', 0, '{}', 2000, NULL)
                """.trimIndent()
            )
        }

        val roomDb = openMigratedRoomDb(dbName)
        try {
            val profiles = roomDb.profileDao().getAllProfiles().first().associateBy { it.name }
            assertThat(profiles).hasSize(2)
            assertThat(profiles["SubNode"]!!.resolverBalancingStrategy).isEqualTo(9)
            assertThat(profiles["SubNode"]!!.subscriptionId).isEqualTo(10L)
            assertThat(profiles["ManualNode"]!!.resolverBalancingStrategy).isEqualTo(7)
            assertThat(profiles["ManualNode"]!!.subscriptionId).isNull()

            val subs = roomDb.subscriptionDao().getAllSubscriptions().first()
            assertThat(subs).hasSize(1)
            assertThat(subs.first().id).isEqualTo(10L)
            assertThat(subs.first().name).isEqualTo("TeamSub")
            assertThat(subs.first().profileCount).isEqualTo(1)
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun downgradeFromFutureV4ToV3_doesNotCrash() = runTest {
        val dbName = "test_downgrade_v4_to_v3.db"
        createRawDb(dbName, version = 4) { db ->
            db.execSQL("CREATE TABLE IF NOT EXISTS future_table (id INTEGER PRIMARY KEY NOT NULL)")
        }

        val roomDb = openMigratedRoomDb(dbName)
        try {
            // Destructive downgrade recreates clean v3 tables without crashing
            assertThat(roomDb.profileDao().getAllProfiles().first()).isEmpty()
            assertThat(roomDb.subscriptionDao().getAllSubscriptions().first()).isEmpty()
        } finally {
            roomDb.close()
        }
    }
}
