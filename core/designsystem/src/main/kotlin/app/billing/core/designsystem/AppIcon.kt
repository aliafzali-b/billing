package app.billing.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource

enum class AppIcon(@param:DrawableRes internal val resource: Int) {
    HOME(R.drawable.ic_home),
    LIST(R.drawable.ic_list),
    BACK(R.drawable.ic_back),
    ADD(R.drawable.ic_add),
    INCOMING(R.drawable.ic_incoming),
    OUTGOING(R.drawable.ic_outgoing),
    CALENDAR(R.drawable.ic_calendar),
    CARD(R.drawable.ic_card),
    HELP(R.drawable.ic_help),
    EXPAND(R.drawable.ic_expand),
}

/** [description] is read aloud by screen readers. Use null when a text next to the icon says the same. */
@Composable
fun AppIcon(
    icon: AppIcon,
    description: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) = Icon(painterResource(icon.resource), description, modifier, tint)
