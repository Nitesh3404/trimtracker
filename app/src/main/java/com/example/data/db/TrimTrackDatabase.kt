package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AdminLogEntity
import com.example.data.model.AppointmentEntity
import com.example.data.model.BlockedSlotEntity
import com.example.data.model.ComplaintEntity
import com.example.data.model.CustomerProfileEntity
import com.example.data.model.FavoriteSalonEntity
import com.example.data.model.HaircutHistoryEntity
import com.example.data.model.NotificationPrefsEntity
import com.example.data.model.PaymentEntity
import com.example.data.model.ReminderEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.RewardOfferEntity
import com.example.data.model.SalonEntity
import com.example.data.model.ServiceEntity
import com.example.data.model.UserEntity
import com.example.data.model.WhatsAppCampaignEntity
import com.example.data.model.WhatsAppConsentEntity
import com.example.data.model.WhatsAppInboxMessageEntity
import com.example.data.model.WhatsAppMessageLogEntity
import com.example.data.model.WhatsAppSettingsEntity
import com.example.data.model.WhatsAppTemplateEntity

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `whatsapp_settings` (
                `salonId` INTEGER NOT NULL,
                `connectionStatus` TEXT NOT NULL,
                `verificationStatus` TEXT NOT NULL,
                `businessPhoneNumber` TEXT NOT NULL,
                `businessDisplayName` TEXT NOT NULL,
                `phoneNumberId` TEXT NOT NULL,
                `wabaId` TEXT NOT NULL,
                `backendBaseUrl` TEXT NOT NULL,
                `timezone` TEXT NOT NULL,
                `quietHoursStartHour` INTEGER NOT NULL,
                `quietHoursEndHour` INTEGER NOT NULL,
                `monthlyBudgetInr` REAL NOT NULL,
                `maxCampaignRecipients` INTEGER NOT NULL,
                `maxMessagesPerCustomerPerWeek` INTEGER NOT NULL,
                `costPerUtilityInr` REAL NOT NULL,
                `costPerMarketingInr` REAL NOT NULL,
                `remind7DaysBefore` INTEGER NOT NULL,
                `remind3DaysBefore` INTEGER NOT NULL,
                `remindOnDueDate` INTEGER NOT NULL,
                `remind3DaysAfter` INTEGER NOT NULL,
                `remind7DaysAfter` INTEGER NOT NULL,
                `autoBookingEventsEnabled` INTEGER NOT NULL,
                `autoAppt24hBefore` INTEGER NOT NULL,
                `autoAppt1hBefore` INTEGER NOT NULL,
                `retention30Enabled` INTEGER NOT NULL,
                `retention60Enabled` INTEGER NOT NULL,
                `retention90Enabled` INTEGER NOT NULL,
                `birthdayAutomationEnabled` INTEGER NOT NULL,
                `festivalAutomationEnabled` INTEGER NOT NULL,
                `enabledFestivalsCsv` TEXT NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`salonId`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `whatsapp_templates` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `salonId` INTEGER NOT NULL,
                `templateKey` TEXT NOT NULL,
                `displayName` TEXT NOT NULL,
                `purpose` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `languageCode` TEXT NOT NULL,
                `headerText` TEXT NOT NULL,
                `bodyText` TEXT NOT NULL,
                `footerText` TEXT NOT NULL,
                `buttonsCsv` TEXT NOT NULL,
                `approvalStatus` TEXT NOT NULL,
                `metaTemplateId` TEXT,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `whatsapp_campaigns` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `salonId` INTEGER NOT NULL,
                `campaignType` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `discountLabel` TEXT NOT NULL,
                `couponCode` TEXT NOT NULL,
                `promoPhotoUri` TEXT,
                `startEpochDay` INTEGER NOT NULL,
                `expiryEpochDay` INTEGER NOT NULL,
                `eligibleServicesCsv` TEXT NOT NULL,
                `targetSegment` TEXT NOT NULL,
                `selectedCustomerIdsCsv` TEXT NOT NULL,
                `serviceFilterName` TEXT NOT NULL,
                `templateId` INTEGER,
                `scheduledAtMillis` INTEGER NOT NULL,
                `isRecurring` INTEGER NOT NULL,
                `recurrenceRule` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `recipientCount` INTEGER NOT NULL,
                `estimatedCostInr` REAL NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `whatsapp_message_logs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `salonId` INTEGER NOT NULL,
                `customerProfileId` INTEGER,
                `customerPhone` TEXT NOT NULL,
                `customerName` TEXT NOT NULL,
                `campaignId` INTEGER,
                `templateName` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `triggerEvent` TEXT NOT NULL,
                `renderedBody` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `errorReason` TEXT,
                `metaMessageId` TEXT,
                `estimatedCostInr` REAL NOT NULL,
                `scheduledForMillis` INTEGER NOT NULL,
                `generatedBookingId` INTEGER,
                `dedupKey` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_whatsapp_message_logs_dedupKey` ON `whatsapp_message_logs` (`dedupKey`)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `whatsapp_consents` (
                `salonId` INTEGER NOT NULL,
                `phone` TEXT NOT NULL,
                `userId` INTEGER,
                `customerProfileId` INTEGER,
                `waHaircutReminders` INTEGER NOT NULL,
                `waAppointmentUpdates` INTEGER NOT NULL,
                `waPromotionalOffers` INTEGER NOT NULL,
                `waBirthdayFestival` INTEGER NOT NULL,
                `inAppEnabled` INTEGER NOT NULL,
                `smsEnabled` INTEGER NOT NULL,
                `unsubscribedAll` INTEGER NOT NULL,
                `birthdayDayMonth` TEXT NOT NULL,
                `consentSource` TEXT NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`salonId`, `phone`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `whatsapp_inbox_messages` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `salonId` INTEGER NOT NULL,
                `customerPhone` TEXT NOT NULL,
                `customerName` TEXT NOT NULL,
                `direction` TEXT NOT NULL,
                `body` TEXT NOT NULL,
                `actionType` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [
        UserEntity::class,
        SalonEntity::class,
        ServiceEntity::class,
        CustomerProfileEntity::class,
        AppointmentEntity::class,
        HaircutHistoryEntity::class,
        ReminderEntity::class,
        PaymentEntity::class,
        ReviewEntity::class,
        BlockedSlotEntity::class,
        RewardOfferEntity::class,
        NotificationPrefsEntity::class,
        FavoriteSalonEntity::class,
        ComplaintEntity::class,
        AdminLogEntity::class,
        WhatsAppSettingsEntity::class,
        WhatsAppTemplateEntity::class,
        WhatsAppCampaignEntity::class,
        WhatsAppMessageLogEntity::class,
        WhatsAppConsentEntity::class,
        WhatsAppInboxMessageEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TrimTrackDatabase : RoomDatabase() {
    abstract fun dao(): TrimTrackDao
    abstract fun whatsAppDao(): WhatsAppDao

    companion object {
        @Volatile
        private var INSTANCE: TrimTrackDatabase? = null

        fun getInstance(context: Context): TrimTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrimTrackDatabase::class.java,
                    "trimtrack_db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
