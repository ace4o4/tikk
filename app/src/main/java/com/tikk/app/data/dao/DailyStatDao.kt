package com.tikk.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tikk.app.data.entities.DailyStat
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DailyStatDao {
    @Query("SELECT * FROM daily_stats WHERE date >= :fromDate ORDER BY date ASC")
    fun observeFrom(fromDate: LocalDate): Flow<List<DailyStat>>

    @Query("SELECT * FROM daily_stats ORDER BY date DESC")
    fun observeAllDesc(): Flow<List<DailyStat>>

    @Query("SELECT * FROM daily_stats ORDER BY date ASC")
    suspend fun getAll(): List<DailyStat>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(stat: DailyStat)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stats: List<DailyStat>)

    @Query("DELETE FROM daily_stats")
    suspend fun deleteAll()
}

