package com.whatsauto.agent.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class MatchTypeConverters {
    @TypeConverter
    fun fromMatchType(value: MatchType): String = value.name

    @TypeConverter
    fun toMatchType(value: String): MatchType =
        runCatching { MatchType.valueOf(value) }.getOrDefault(MatchType.KEYWORDS_ANY)
}

@Database(
    entities = [ReplyRuleEntity::class, ReplyLogEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(MatchTypeConverters::class)
abstract class WhatsAutoDatabase : RoomDatabase() {

    abstract fun replyRuleDao(): ReplyRuleDao
    abstract fun replyLogDao(): ReplyLogDao

    companion object {
        private const val DB_NAME = "whatsauto_agent.db"

        fun create(context: Context): WhatsAutoDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                WhatsAutoDatabase::class.java,
                DB_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
