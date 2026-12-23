package app.billing.feature.guide

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.billing.core.designsystem.AppScreen
import app.billing.core.designsystem.Section

private enum class Topic(@param:StringRes val title: Int, @param:StringRes val text: Int) {
    DASHBOARD(R.string.guide_dashboard_title, R.string.guide_dashboard_text),
    CARD(R.string.guide_card_title, R.string.guide_card_text),
    TEMPLATE(R.string.guide_template_title, R.string.guide_template_text),
    SCAN(R.string.guide_scan_title, R.string.guide_scan_text),
    SEND(R.string.guide_send_title, R.string.guide_send_text),
    AUTO(R.string.guide_auto_title, R.string.guide_auto_text),
    DETAILS(R.string.guide_details_title, R.string.guide_details_text),
    INSTALLMENTS(R.string.guide_installments_title, R.string.guide_installments_text),
    PROBLEMS(R.string.guide_problems_title, R.string.guide_problems_text),
    PRIVACY(R.string.guide_privacy_title, R.string.guide_privacy_text),
}

@Composable
fun GuideRoute(onBack: () -> Unit) {
    AppScreen(title = stringResource(R.string.guide_title), onBack = onBack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Topic.entries.forEach { topic ->
                Section(stringResource(topic.title)) { Text(stringResource(topic.text)) }
            }
        }
    }
}
