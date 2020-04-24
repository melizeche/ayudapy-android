package org.ayudapy.db

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface HelpItemDao {

    @Query("SELECT * FROM helpitem")
    fun getHelpItems(): LiveData<List<HelpItem>>

    @Query("SELECT * FROM helpitem WHERE id = :id")
    fun getHelpItem(id: Int): LiveData<HelpItem?>

    @Insert
    suspend fun insert(item: HelpItem)

    @Update
    suspend fun update(item: HelpItem)

    @Delete
    suspend fun delete(item: HelpItem)

    @Query("SELECT * FROM completeditem")
    fun getCompletedItems(): LiveData<List<CompletedItem>>

    @Query("SELECT * FROM completeditem WHERE id = :id")
    fun getCompletedItem(id: Int): LiveData<CompletedItem?>

    @Insert
    suspend fun insert(item: CompletedItem)

    @Delete
    suspend fun delete(item: CompletedItem)

}