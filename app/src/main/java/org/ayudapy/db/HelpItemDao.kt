package org.ayudapy.db

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface HelpItemDao {

    @Insert
    suspend fun insert(item: HelpItem)

    @Query("SELECT * FROM helpitem")
    suspend fun getAll(): List<HelpItem>

    @Query("SELECT * FROM helpitem")
    fun observeAll(): LiveData<List<HelpItem>>

    @Query("SELECT * FROM helpitem WHERE id = :id")
    fun observe(id: Int): LiveData<HelpItem?>

    @Update
    suspend fun update(item: HelpItem)

    @Delete
    suspend fun delete(item: HelpItem)

}