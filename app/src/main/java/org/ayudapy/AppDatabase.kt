package org.ayudapy

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.room.*

@Database(entities = [HelpItem::class], version = 1)
abstract class AppDatabase : RoomDatabase() {

    companion object {
        private lateinit var database: AppDatabase

        fun init(context: Context) {
            database = Room.databaseBuilder(context, AppDatabase::class.java, "database")
                .fallbackToDestructiveMigration()
                .build()
        }

        fun get(): AppDatabase {
            return database
        }
    }

    abstract fun helpItemDao(): HelpItemDao
}

@Entity
data class HelpItem(
    @PrimaryKey var id: Int,
    var title: String,
    var message: String,
    var name: String,
    var phone: String,
    var address: String,
    var city: String,
    var latitude: Double,
    var longitud: Double,
    var active: Boolean,
    var added: String,
    var completed: Boolean
)

@Dao
interface HelpItemDao {

    @Insert
    suspend fun insert(item: HelpItem)

    @Query("SELECT * FROM helpitem")
    fun getAll(): LiveData<List<HelpItem>>

    @Query("SELECT * FROM helpitem WHERE id = :id")
    fun get(id: Int): LiveData<HelpItem?>

    @Update
    suspend fun update(item: HelpItem)

    @Delete
    suspend fun delete(item: HelpItem)

}