package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "dispatch_logs")
data class DispatchLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val address: String,
    val routeName: String,
    val riders: String,
    val source: String, // "TEXT" or "VOICE" or "IMAGE"
    val textResult: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface DispatchLogDao {
    @Query("SELECT * FROM dispatch_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<DispatchLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: DispatchLog)

    @Query("DELETE FROM dispatch_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)

    @Query("DELETE FROM dispatch_logs")
    suspend fun clearAllLogs()
}

@Entity(tableName = "dynamic_routes")
data class DbCourierRoute(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val codRider: String,
    val expressRider: String,
    val areasCsv: String
)

@Entity(tableName = "dynamic_riders")
data class DbRider(
    @PrimaryKey val name: String,
    val type: String,
    val phoneNumber: String?
)

@Dao
interface CourierRouteDao {
    @Query("SELECT * FROM dynamic_routes ORDER BY name ASC")
    fun getAllRoutes(): Flow<List<DbCourierRoute>>

    @Query("SELECT * FROM dynamic_routes")
    suspend fun getAllRoutesSnapshot(): List<DbCourierRoute>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoute(route: DbCourierRoute)

    @Update
    suspend fun updateRoute(route: DbCourierRoute)

    @Query("DELETE FROM dynamic_routes WHERE id = :id")
    suspend fun deleteRouteById(id: Int)

    @Query("DELETE FROM dynamic_routes")
    suspend fun clearAllRoutes()
}

@Dao
interface RiderDao {
    @Query("SELECT * FROM dynamic_riders ORDER BY name ASC")
    fun getAllRiders(): Flow<List<DbRider>>

    @Query("SELECT * FROM dynamic_riders")
    suspend fun getAllRidersSnapshot(): List<DbRider>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRider(rider: DbRider)

    @Update
    suspend fun updateRider(rider: DbRider)

    @Query("DELETE FROM dynamic_riders WHERE name = :name")
    suspend fun deleteRiderByName(name: String)

    @Query("DELETE FROM dynamic_riders")
    suspend fun clearAllRiders()
}

@Database(entities = [DispatchLog::class, DbCourierRoute::class, DbRider::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dispatchLogDao(): DispatchLogDao
    abstract fun courierRouteDao(): CourierRouteDao
    abstract fun riderDao(): RiderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "courier_assist_db"
                )
                .fallbackToDestructiveMigration(true)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
