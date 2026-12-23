package app.billing.shared.database

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import androidx.room3.Relation

@Entity(tableName = "installment_plans")
data class InstallmentPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val title: String,
    val amountMinorUnits: Long,
    val currencyCode: String,
    val firstDueEpochDay: Long,
    val count: Int,
    val reminderDays: Int,
    val cardName: String,
    val category: String,
    @ColumnInfo(defaultValue = "0") val isIncome: Boolean = false,
)

@Entity(
    tableName = "installment_payments",
    primaryKeys = ["planId", "number"],
    foreignKeys = [
        ForeignKey(
            entity = InstallmentPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class InstallmentPaymentEntity(
    val planId: Long,
    val number: Int,
    /** Blank when the user marked the installment by hand. */
    val billId: String,
)

/** A bill the user said does not belong to the plan. */
@Entity(
    tableName = "installment_rejections",
    primaryKeys = ["planId", "billId"],
    foreignKeys = [
        ForeignKey(
            entity = InstallmentPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class InstallmentRejectionEntity(val planId: Long, val billId: String)

data class InstallmentPlanWithPayments(
    @Embedded val plan: InstallmentPlanEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["planId"])
    val payments: List<InstallmentPaymentEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["planId"])
    val rejections: List<InstallmentRejectionEntity>,
)
