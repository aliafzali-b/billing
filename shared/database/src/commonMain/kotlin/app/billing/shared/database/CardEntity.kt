package app.billing.shared.database

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import androidx.room3.Relation

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val name: String,
    val accountNumber: String,
    val currencyCode: String,
    @ColumnInfo(defaultValue = "") val sender: String = "",
    @ColumnInfo(defaultValue = "") val balanceAfter: String = "",
)

@Entity(
    tableName = "templates",
    primaryKeys = ["cardId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class TemplateEntity(
    val cardId: Long,
    val position: Int,
    val containsText: String,
    val amountAfter: String,
    val type: String,
    @ColumnInfo(defaultValue = "") val category: String = "",
)

data class CardWithTemplates(
    @Embedded val card: CardEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["cardId"])
    val templates: List<TemplateEntity>,
)
