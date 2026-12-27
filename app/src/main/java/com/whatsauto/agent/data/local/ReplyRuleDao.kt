package com.whatsauto.agent.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReplyRuleDao {

    @Query("SELECT * FROM reply_rules ORDER BY priority ASC, id ASC")
    fun observeAll(): Flow<List<ReplyRuleEntity>>

    @Query("SELECT * FROM reply_rules WHERE isEnabled = 1 ORDER BY priority ASC, id ASC")
    suspend fun getActiveRules(): List<ReplyRuleEntity>

    @Query("SELECT COUNT(*) FROM reply_rules")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM reply_rules WHERE matchType = :matchType")
    suspend fun countByMatchType(matchType: MatchType): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: ReplyRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<ReplyRuleEntity>)

    @Update
    suspend fun update(rule: ReplyRuleEntity)

    @Delete
    suspend fun delete(rule: ReplyRuleEntity)

    @Query("DELETE FROM reply_rules")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(rules: List<ReplyRuleEntity>) {
        deleteAll()
        insertAll(rules)
    }

    @Query("UPDATE reply_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)
}
