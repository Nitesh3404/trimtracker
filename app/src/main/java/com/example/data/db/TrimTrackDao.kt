package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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
import kotlinx.coroutines.flow.Flow

@Dao
interface TrimTrackDao {
    // Users
    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    // Salons
    @Query("SELECT * FROM salons ORDER BY distanceKm ASC")
    fun observeSalons(): Flow<List<SalonEntity>>

    @Query("SELECT * FROM salons WHERE id = :id LIMIT 1")
    suspend fun getSalonById(id: Long): SalonEntity?

    @Query("SELECT * FROM salons WHERE ownerUserId = :ownerId LIMIT 1")
    suspend fun getSalonByOwner(ownerId: Long): SalonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalon(salon: SalonEntity): Long

    @Update
    suspend fun updateSalon(salon: SalonEntity)

    // Services
    @Query("SELECT * FROM services ORDER BY salonId ASC, priceInr ASC")
    fun observeAllServices(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM services WHERE salonId = :salonId AND isActive = 1 ORDER BY priceInr ASC")
    fun observeServicesBySalon(salonId: Long): Flow<List<ServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertService(service: ServiceEntity): Long

    @Update
    suspend fun updateService(service: ServiceEntity)

    @Query("DELETE FROM services WHERE id = :serviceId")
    suspend fun deleteService(serviceId: Long)

    // Customers
    @Query("SELECT * FROM customer_profiles ORDER BY name ASC")
    fun observeAllCustomers(): Flow<List<CustomerProfileEntity>>

    @Query("SELECT * FROM customer_profiles WHERE salonId = :salonId ORDER BY name ASC")
    fun observeCustomersBySalon(salonId: Long): Flow<List<CustomerProfileEntity>>

    @Query("SELECT * FROM customer_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getCustomerByUserId(userId: Long): CustomerProfileEntity?

    @Query("SELECT * FROM customer_profiles WHERE phone = :phone AND salonId = :salonId LIMIT 1")
    suspend fun getCustomerByPhoneAndSalon(phone: String, salonId: Long): CustomerProfileEntity?

    @Query("SELECT * FROM customer_profiles WHERE phone = :phone AND isLinked = 0")
    suspend fun getUnlinkedProfilesByPhone(phone: String): List<CustomerProfileEntity>

    @Query("SELECT * FROM customer_profiles WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerProfileEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerProfileEntity)

    // Appointments
    @Query("SELECT * FROM appointments ORDER BY dateEpochDay ASC, startMinuteOfDay ASC")
    fun observeAllAppointments(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE id = :id LIMIT 1")
    suspend fun getAppointmentById(id: Long): AppointmentEntity?

    @Query(
        """
        SELECT COUNT(*) FROM appointments
        WHERE salonId = :salonId
          AND barberName = :barberName
          AND dateEpochDay = :dateEpochDay
          AND status NOT IN ('CANCELLED', 'NO_SHOW', 'COMPLETED')
          AND id != :excludeAppointmentId
          AND (:startMin < endMinuteOfDay AND :endMin > startMinuteOfDay)
        """
    )
    suspend fun countOverlappingAppointments(
        salonId: Long,
        barberName: String,
        dateEpochDay: Long,
        startMin: Int,
        endMin: Int,
        excludeAppointmentId: Long = -1
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long

    @Update
    suspend fun updateAppointment(appointment: AppointmentEntity)

    // Blocked slots
    @Query("SELECT * FROM blocked_slots ORDER BY dateEpochDay ASC, startMinuteOfDay ASC")
    fun observeAllBlockedSlots(): Flow<List<BlockedSlotEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM blocked_slots
        WHERE salonId = :salonId
          AND (barberName = :barberName OR barberName = 'All Barbers')
          AND dateEpochDay = :dateEpochDay
          AND (:startMin < endMinuteOfDay AND :endMin > startMinuteOfDay)
        """
    )
    suspend fun countOverlappingBlockedSlots(
        salonId: Long,
        barberName: String,
        dateEpochDay: Long,
        startMin: Int,
        endMin: Int
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlockedSlot(slot: BlockedSlotEntity): Long

    @Query("DELETE FROM blocked_slots WHERE id = :id")
    suspend fun deleteBlockedSlot(id: Long)

    // Haircut History
    @Query("SELECT * FROM haircut_history ORDER BY haircutEpochDay DESC")
    fun observeAllHistory(): Flow<List<HaircutHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: HaircutHistoryEntity): Long

    @Update
    suspend fun updateHistory(history: HaircutHistoryEntity)

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY createdAt DESC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Query("UPDATE reminders SET isRead = 1 WHERE id = :id")
    suspend fun markReminderRead(id: Long)

    @Query("UPDATE reminders SET isRead = 1 WHERE customerUserId = :userId")
    suspend fun markAllUserRemindersRead(userId: Long)

    // Payments
    @Query("SELECT * FROM payments ORDER BY createdAt DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    // Reviews
    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun observeAllReviews(): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity): Long

    @Update
    suspend fun updateReview(review: ReviewEntity)

    @Query("DELETE FROM reviews WHERE id = :id")
    suspend fun deleteReview(id: Long)

    // Rewards
    @Query("SELECT * FROM reward_offers ORDER BY pointsRequired ASC")
    fun observeAllRewards(): Flow<List<RewardOfferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReward(reward: RewardOfferEntity): Long

    // Notification Prefs
    @Query("SELECT * FROM notification_prefs WHERE userId = :userId LIMIT 1")
    fun observeNotificationPrefs(userId: Long): Flow<NotificationPrefsEntity?>

    @Query("SELECT * FROM notification_prefs WHERE userId = :userId LIMIT 1")
    suspend fun getNotificationPrefs(userId: Long): NotificationPrefsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationPrefs(prefs: NotificationPrefsEntity)

    // Favorites
    @Query("SELECT * FROM favorite_salons WHERE userId = :userId")
    fun observeFavoriteSalons(userId: Long): Flow<List<FavoriteSalonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(fav: FavoriteSalonEntity)

    @Query("DELETE FROM favorite_salons WHERE userId = :userId AND salonId = :salonId")
    suspend fun removeFavorite(userId: Long, salonId: Long)

    // Admin
    @Query("SELECT * FROM complaints ORDER BY createdAt DESC")
    fun observeComplaints(): Flow<List<ComplaintEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComplaint(complaint: ComplaintEntity): Long

    @Update
    suspend fun updateComplaint(complaint: ComplaintEntity)

    @Query("SELECT * FROM admin_logs ORDER BY createdAt DESC")
    fun observeAdminLogs(): Flow<List<AdminLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdminLog(log: AdminLogEntity): Long

    // Account & Personal Data Deletion (Google Play Data Safety compliance)
    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)

    @Query("DELETE FROM notification_prefs WHERE userId = :userId")
    suspend fun deleteNotificationPrefs(userId: Long)

    @Query("DELETE FROM favorite_salons WHERE userId = :userId")
    suspend fun deleteFavoritesByUser(userId: Long)

    @Query("DELETE FROM customer_profiles WHERE userId = :userId OR phone = :phone")
    suspend fun deleteCustomersByUser(userId: Long, phone: String)

    @Query("DELETE FROM appointments WHERE customerUserId = :userId OR customerPhone = :phone")
    suspend fun deleteAppointmentsByCustomer(userId: Long, phone: String)

    @Query("DELETE FROM haircut_history WHERE customerUserId = :userId")
    suspend fun deleteHistoryByUser(userId: Long)

    @Query("DELETE FROM reminders WHERE customerUserId = :userId OR customerPhone = :phone")
    suspend fun deleteRemindersByCustomer(userId: Long, phone: String)

    @Query("DELETE FROM payments WHERE customerUserId = :userId")
    suspend fun deletePaymentsByUser(userId: Long)

    @Query("DELETE FROM reviews WHERE customerUserId = :userId")
    suspend fun deleteReviewsByUser(userId: Long)

    @Query("DELETE FROM salons WHERE id = :salonId")
    suspend fun deleteSalonById(salonId: Long)

    @Query("DELETE FROM services WHERE salonId = :salonId")
    suspend fun deleteServicesBySalon(salonId: Long)

    @Query("DELETE FROM customer_profiles WHERE salonId = :salonId")
    suspend fun deleteCustomersBySalon(salonId: Long)

    @Query("DELETE FROM appointments WHERE salonId = :salonId")
    suspend fun deleteAppointmentsBySalon(salonId: Long)

    @Query("DELETE FROM haircut_history WHERE salonId = :salonId")
    suspend fun deleteHistoryBySalon(salonId: Long)

    @Query("DELETE FROM reminders WHERE salonId = :salonId")
    suspend fun deleteRemindersBySalon(salonId: Long)

    @Query("DELETE FROM payments WHERE salonId = :salonId")
    suspend fun deletePaymentsBySalon(salonId: Long)

    @Query("DELETE FROM reviews WHERE salonId = :salonId")
    suspend fun deleteReviewsBySalon(salonId: Long)

    @Query("DELETE FROM blocked_slots WHERE salonId = :salonId")
    suspend fun deleteBlockedSlotsBySalon(salonId: Long)

    @Query("DELETE FROM reward_offers WHERE salonId = :salonId")
    suspend fun deleteRewardsBySalon(salonId: Long)

    @Query("DELETE FROM favorite_salons WHERE salonId = :salonId")
    suspend fun deleteFavoritesBySalon(salonId: Long)
}
