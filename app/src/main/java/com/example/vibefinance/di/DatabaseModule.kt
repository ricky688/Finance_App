package com.example.vibefinance.di

import android.content.Context
import androidx.room.Room
import com.example.vibefinance.data.VibeFinanceDatabase
import com.example.vibefinance.data.dao.AccountDao
import com.example.vibefinance.data.dao.BudgetDao
import com.example.vibefinance.data.dao.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): VibeFinanceDatabase {
        return Room.databaseBuilder(
            context,
            VibeFinanceDatabase::class.java,
            "vibefinance_db"
        ).addMigrations(object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN customIcon TEXT")
            }
        }, object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE budgets ADD COLUMN estimatedIncome REAL")
            }
        }, object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE budgets ADD COLUMN categoryBudgetsJson TEXT NOT NULL DEFAULT '{}'")
            }
        }, object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN statementCycleOffset INTEGER")
            }
        }, object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN notificationPackage TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN notificationTitle TEXT")
                db.execSQL("ALTER TABLE transactions ADD COLUMN notificationText TEXT")
            }
        }, object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN receiptImagePath TEXT")
            }
        }).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideAccountDao(db: VibeFinanceDatabase): AccountDao {
        return db.accountDao()
    }

    @Provides
    fun provideTransactionDao(db: VibeFinanceDatabase): TransactionDao {
        return db.transactionDao()
    }

    @Provides
    fun provideBudgetDao(db: VibeFinanceDatabase): BudgetDao {
        return db.budgetDao()
    }
}
