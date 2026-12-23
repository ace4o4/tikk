package com.tikk.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tikk.app.data.entities.RecurrenceException
import com.tikk.app.data.entities.RecurrenceSeries
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurrenceDao {
    @Query("SELECT * FROM recurrence_series WHERE isActive = 1")
    suspend fun getActiveSeries(): List<RecurrenceSeries>

    @Query("SELECT * FROM recurrence_series")
    suspend fun getAllSeries(): List<RecurrenceSeries>

    @Query("SELECT * FROM recurrence_series")
    fun observeAllSeries(): Flow<List<RecurrenceSeries>>

    @Query("SELECT * FROM recurrence_series WHERE id = :id")
    suspend fun getSeriesById(id: Long): RecurrenceSeries?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeries(series: RecurrenceSeries): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSeries(series: List<RecurrenceSeries>)

    @Update
    suspend fun updateSeries(series: RecurrenceSeries)

    @Query("DELETE FROM recurrence_series WHERE id = :id")
    suspend fun deleteSeriesById(id: Long)

    @Query("DELETE FROM recurrence_series")
    suspend fun deleteAllSeries()

    @Query("SELECT * FROM recurrence_exceptions")
    suspend fun getAllExceptions(): List<RecurrenceException>

    @Query("SELECT * FROM recurrence_exceptions WHERE seriesId = :seriesId")
    suspend fun getExceptionsForSeries(seriesId: Long): List<RecurrenceException>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertException(exception: RecurrenceException): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllExceptions(exceptions: List<RecurrenceException>)

    @Query("DELETE FROM recurrence_exceptions")
    suspend fun deleteAllExceptions()
}

