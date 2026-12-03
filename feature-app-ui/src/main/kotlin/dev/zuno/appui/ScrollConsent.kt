package dev.zuno.appui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.zuno.brain.Mood
import dev.zuno.overlay.ZunoPrefs
import dev.zuno.signals.ScrollTracking

@Composable
fun ScrollConsent(ui: UiState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(ZunoIcons.Back, stringResource(R.string.consent_back), tint = ZunoColors.Ink)
            }
            Text(stringResource(R.string.consent_h1), style = display(28))
        }
        PetImage(moodArt(Mood.Normal), 120, stringResource(R.string.alt_buddy), modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(stringResource(R.string.consent_intro, ui.name), style = body(15, 400, ZunoColors.Muted))
        Card { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.consent_does_title), style = body(15, 700))
            Text(stringResource(R.string.consent_does_1), style = body(14))
            Text(stringResource(R.string.consent_does_2), style = body(14))
            Text(stringResource(R.string.consent_does_3), style = body(14))
            Text(stringResource(R.string.consent_does_4), style = body(14))
        } }
        Card { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.consent_never_title), style = body(15, 700))
            Text(stringResource(R.string.consent_never_1), style = body(14))
            Text(stringResource(R.string.consent_never_2), style = body(14))
            Text(stringResource(R.string.consent_never_3), style = body(14))
        } }
        Text(stringResource(R.string.consent_how), style = body(14, 400, ZunoColors.Muted))
        Text(stringResource(R.string.consent_restricted), style = body(12, 400, ZunoColors.Muted2))
        Text(
            stringResource(if (ui.scrollOn) R.string.consent_status_on else R.string.consent_status_off),
            style = body(14, 700, ZunoColors.Accent),
        )
        PrimaryButton(stringResource(R.string.consent_turn_on), {
            ZunoPrefs.setScrollConsent(ctx)
            PermissionLinks.openAccessibility(ctx)
        })
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.consent_not_now), style = body(16, 700, ZunoColors.Primary))
        }
    }
}
