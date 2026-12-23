package app.billing.shared.database

import androidx.room3.Entity

/** Two bills the user said are not a transfer between their own cards. */
@Entity(tableName = "transfer_rejections", primaryKeys = ["withdrawalId", "depositId"])
data class TransferRejectionEntity(val withdrawalId: String, val depositId: String)
