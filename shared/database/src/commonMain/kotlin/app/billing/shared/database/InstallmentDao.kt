package app.billing.shared.database

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface InstallmentDao {
    @Transaction
    @Query("SELECT * FROM installment_plans ORDER BY id")
    fun observeAll(): Flow<List<InstallmentPlanWithPayments>>

    /** Adds the plan when its ID is 0. The payments' own plan IDs are ignored. */
    @Transaction
    suspend fun save(plan: InstallmentPlanEntity, payments: List<InstallmentPaymentEntity>) {
        val planId = if (plan.id == 0L) insert(plan) else plan.id.also { update(plan) }
        deletePayments(planId)
        payments.forEach { markPaid(it.copy(planId = planId)) }
    }

    @Insert
    suspend fun insert(plan: InstallmentPlanEntity): Long

    @Update
    suspend fun update(plan: InstallmentPlanEntity)

    @Upsert
    suspend fun markPaid(payment: InstallmentPaymentEntity)

    @Upsert
    suspend fun reject(rejection: InstallmentRejectionEntity)

    @Query("DELETE FROM installment_payments WHERE planId = :planId")
    suspend fun deletePayments(planId: Long)

    @Query("DELETE FROM installment_plans WHERE id = :planId")
    suspend fun delete(planId: Long)
}
