package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities =
    [
      TenantEntity::class,
      DiscountEntity::class,
      PendingOperationEntity::class,
      DashboardSnapshotEntity::class,
    ],
  version = 2,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun tenantDao(): TenantDao

  abstract fun discountDao(): DiscountDao

  abstract fun pendingOperationDao(): PendingOperationDao

  abstract fun dashboardSnapshotDao(): DashboardSnapshotDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `dashboard_snapshot` (
              `id` INTEGER NOT NULL,
              `totalRentAmount` REAL NOT NULL,
              `totalTenantsCount` INTEGER NOT NULL,
              `paidRentAmount` REAL NOT NULL,
              `paidTenantsCount` INTEGER NOT NULL,
              `unpaidRentAmount` REAL NOT NULL,
              `unpaidTenantsCount` INTEGER NOT NULL,
              `totalDiscountsAmount` REAL NOT NULL,
              `discountsCount` INTEGER NOT NULL,
              `netRevenue` REAL NOT NULL,
              `updatedAtMillis` INTEGER NOT NULL,
              PRIMARY KEY(`id`)
            )
            """.trimIndent()
          )
        }
      }

    fun getInstance(context: Context): AppDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "tenant_manager_offline.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { instance = it }
        }
  }
}
