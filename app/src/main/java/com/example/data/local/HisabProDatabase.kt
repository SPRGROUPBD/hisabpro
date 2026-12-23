package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        WalletEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        BudgetAlertEntity::class,
        SavingsGoalEntity::class,
        SavingsAllocationEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        RecurringRuleEntity::class,
        SyncQueueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HisabProDatabase : RoomDatabase() {
    abstract fun dao(): HisabProDao

    companion object {
        @Volatile
        private var INSTANCE: HisabProDatabase? = null

        fun getInstance(context: Context): HisabProDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HisabProDatabase::class.java,
                    "hisabpro_local.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
