package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.WhatsAppCampaignEntity
import com.example.data.model.WhatsAppConsentEntity
import com.example.data.model.WhatsAppInboxMessageEntity
import com.example.data.model.WhatsAppMessageLogEntity
import com.example.data.model.WhatsAppSettingsEntity
import com.example.data.model.WhatsAppTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WhatsAppDao {
    // Settings
    @Query("SELECT * FROM whatsapp_settings")
    fun observeAllSettings(): Flow<List<WhatsAppSettingsEntity>>

    @Query("SELECT * FROM whatsapp_settings WHERE salonId = :salonId LIMIT 1")
    fun observeSettingsForSalon(salonId: Long): Flow<WhatsAppSettingsEntity?>

    @Query("SELECT * FROM whatsapp_settings WHERE salonId = :salonId LIMIT 1")
    suspend fun getSettingsForSalon(salonId: Long): WhatsAppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: WhatsAppSettingsEntity)

    // Templates
    @Query("SELECT * FROM whatsapp_templates ORDER BY updatedAt DESC")
    fun observeAllTemplates(): Flow<List<WhatsAppTemplateEntity>>

    @Query("SELECT COUNT(*) FROM whatsapp_templates WHERE salonId = :salonId")
    suspend fun countTemplatesForSalon(salonId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: WhatsAppTemplateEntity): Long

    @Update
    suspend fun updateTemplate(template: WhatsAppTemplateEntity)

    @Query("DELETE FROM whatsapp_templates WHERE id = :id")
    suspend fun deleteTemplate(id: Long)

    // Campaigns
    @Query("SELECT * FROM whatsapp_campaigns ORDER BY createdAt DESC")
    fun observeAllCampaigns(): Flow<List<WhatsAppCampaignEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampaign(campaign: WhatsAppCampaignEntity): Long

    @Update
    suspend fun updateCampaign(campaign: WhatsAppCampaignEntity)

    @Query("DELETE FROM whatsapp_campaigns WHERE id = :id")
    suspend fun deleteCampaign(id: Long)

    // Message Logs / Queue
    @Query("SELECT * FROM whatsapp_message_logs ORDER BY createdAt DESC")
    fun observeAllMessageLogs(): Flow<List<WhatsAppMessageLogEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessageLog(log: WhatsAppMessageLogEntity): Long

    @Update
    suspend fun updateMessageLog(log: WhatsAppMessageLogEntity)

    @Query(
        """
        UPDATE whatsapp_message_logs
        SET status = 'CANCELLED', errorReason = :reason
        WHERE salonId = :salonId
          AND customerPhone = :phone
          AND triggerEvent LIKE 'HAIRCUT_%'
          AND status IN ('SCHEDULED', 'BLOCKED_NOT_CONNECTED', 'BLOCKED_QUIET_HOURS')
        """
    )
    suspend fun cancelPendingHaircutReminders(salonId: Long, phone: String, reason: String)

    // Consents
    @Query("SELECT * FROM whatsapp_consents ORDER BY updatedAt DESC")
    fun observeAllConsents(): Flow<List<WhatsAppConsentEntity>>

    @Query("SELECT * FROM whatsapp_consents WHERE salonId = :salonId AND phone = :phone LIMIT 1")
    suspend fun getConsent(salonId: Long, phone: String): WhatsAppConsentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConsent(consent: WhatsAppConsentEntity)

    @Query(
        """
        UPDATE whatsapp_consents
        SET waPromotionalOffers = 0, waBirthdayFestival = 0, unsubscribedAll = 1, consentSource = :source, updatedAt = :ts
        WHERE phone = :phone
        """
    )
    suspend fun optOutAllByPhone(phone: String, source: String, ts: Long = System.currentTimeMillis())

    // Inbox
    @Query("SELECT * FROM whatsapp_inbox_messages ORDER BY createdAt DESC")
    fun observeAllInboxMessages(): Flow<List<WhatsAppInboxMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInboxMessage(msg: WhatsAppInboxMessageEntity): Long

    // Data deletion
    @Query("DELETE FROM whatsapp_consents WHERE phone = :phone")
    suspend fun deleteConsentsByPhone(phone: String)

    @Query("DELETE FROM whatsapp_message_logs WHERE customerPhone = :phone")
    suspend fun deleteLogsByPhone(phone: String)

    @Query("DELETE FROM whatsapp_inbox_messages WHERE customerPhone = :phone")
    suspend fun deleteInboxByPhone(phone: String)

    @Query("DELETE FROM whatsapp_settings WHERE salonId = :salonId")
    suspend fun deleteSettingsBySalon(salonId: Long)

    @Query("DELETE FROM whatsapp_templates WHERE salonId = :salonId")
    suspend fun deleteTemplatesBySalon(salonId: Long)

    @Query("DELETE FROM whatsapp_campaigns WHERE salonId = :salonId")
    suspend fun deleteCampaignsBySalon(salonId: Long)

    @Query("DELETE FROM whatsapp_message_logs WHERE salonId = :salonId")
    suspend fun deleteLogsBySalon(salonId: Long)

    @Query("DELETE FROM whatsapp_consents WHERE salonId = :salonId")
    suspend fun deleteConsentsBySalon(salonId: Long)

    @Query("DELETE FROM whatsapp_inbox_messages WHERE salonId = :salonId")
    suspend fun deleteInboxBySalon(salonId: Long)
}
