package app.billing.feature.guide

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private enum class Section(@param:StringRes val title: Int, @param:StringRes val text: Int) {
    CARD(R.string.guide_card_title, R.string.guide_card_text),
    TEMPLATE(R.string.guide_template_title, R.string.guide_template_text),
    SCAN(R.string.guide_scan_title, R.string.guide_scan_text),
    SEND(R.string.guide_send_title, R.string.guide_send_text),
    AUTO(R.string.guide_auto_title, R.string.guide_auto_text),
    DETAILS(R.string.guide_details_title, R.string.guide_details_text),
    PROBLEMS(R.string.guide_problems_title, R.string.guide_problems_text),
    PRIVACY(R.string.guide_privacy_title, R.string.guide_privacy_text),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideRoute(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.guide_title)) },
                actions = { TextButton(onClick = onBack) { Text(stringResource(R.string.guide_back)) } },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Section.entries.forEach { section ->
                Text(
                    text = stringResource(section.title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
                Text(stringResource(section.text))
            }
        }
    }
}
