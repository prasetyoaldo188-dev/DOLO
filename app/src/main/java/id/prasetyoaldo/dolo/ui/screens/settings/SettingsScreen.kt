package id.prasetyoaldo.dolo.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.prasetyoaldo.dolo.BuildConfig
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.domain.model.ThemeMode
import id.prasetyoaldo.dolo.ui.components.DoloActionRow
import id.prasetyoaldo.dolo.ui.components.DoloCard
import id.prasetyoaldo.dolo.ui.components.DoloScreen
import id.prasetyoaldo.dolo.ui.components.DoloSectionHeader
import id.prasetyoaldo.dolo.ui.theme.DoloTheme

private enum class SettingsDialog {
    PRIVACY,
    PERMISSIONS,
    HELP,
    ABOUT,
}

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dialogName by rememberSaveable { mutableStateOf<String?>(null) }
    val dialog = dialogName?.let(SettingsDialog::valueOf)

    DoloScreen(modifier = modifier) {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.settings_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.size(28.dp))
        DoloSectionHeader(
            title = stringResource(R.string.settings_appearance_title),
            description = stringResource(R.string.settings_appearance_desc),
        )
        Spacer(modifier = Modifier.size(12.dp))
        DoloCard(contentPadding = PaddingValues(0.dp)) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                ThemeModeRow(
                    mode = mode,
                    selected = themeMode == mode,
                    onClick = { onThemeModeChange(mode) },
                )
                if (index != ThemeMode.entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.size(28.dp))
        DoloSectionHeader(title = stringResource(R.string.settings_privacy_title))
        Spacer(modifier = Modifier.size(12.dp))
        DoloCard(contentPadding = PaddingValues(0.dp)) {
            DoloActionRow(
                iconRes = R.drawable.ic_shield,
                title = stringResource(R.string.settings_privacy),
                description = stringResource(R.string.settings_privacy_description),
                onClick = { dialogName = SettingsDialog.PRIVACY.name },
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            DoloActionRow(
                iconRes = R.drawable.ic_info,
                title = stringResource(R.string.settings_permissions),
                description = stringResource(R.string.settings_permissions_description),
                onClick = { dialogName = SettingsDialog.PERMISSIONS.name },
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            DoloActionRow(
                iconRes = R.drawable.ic_help,
                title = stringResource(R.string.settings_help),
                description = stringResource(R.string.settings_help_description),
                onClick = { dialogName = SettingsDialog.HELP.name },
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            DoloActionRow(
                iconRes = R.drawable.ic_info,
                title = stringResource(R.string.settings_about),
                description = stringResource(R.string.settings_about_description),
                onClick = { dialogName = SettingsDialog.ABOUT.name },
            )
        }

        Spacer(modifier = Modifier.size(24.dp))
        Text(
            text = stringResource(R.string.settings_version_format, BuildConfig.VERSION_NAME),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.size(8.dp))
    }

    when (dialog) {
        SettingsDialog.PRIVACY -> DoloInfoDialog(
            title = stringResource(R.string.settings_privacy_dialog_title),
            body = stringResource(R.string.settings_privacy_dialog_body),
            onClose = { dialogName = null },
        )

        SettingsDialog.PERMISSIONS -> DoloInfoDialog(
            title = stringResource(R.string.settings_permissions_dialog_title),
            body = stringResource(R.string.settings_permissions_dialog_body),
            onClose = { dialogName = null },
        )

        SettingsDialog.HELP -> DoloInfoDialog(
            title = stringResource(R.string.settings_help_dialog_title),
            body = stringResource(R.string.settings_help_dialog_body),
            onClose = { dialogName = null },
        )

        SettingsDialog.ABOUT -> DoloInfoDialog(
            title = stringResource(R.string.settings_about_dialog_title),
            body = stringResource(R.string.settings_about_dialog_body, BuildConfig.VERSION_NAME),
            onClose = { dialogName = null },
        )

        null -> Unit
    }
}

@Composable
private fun ThemeModeRow(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme-mode-${mode.storageValue}")
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = stringResource(mode.labelRes()),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.size(2.dp))
            Text(
                text = stringResource(mode.descriptionRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

@StringRes
private fun ThemeMode.descriptionRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system_desc
    ThemeMode.LIGHT -> R.string.settings_theme_light_desc
    ThemeMode.DARK -> R.string.settings_theme_dark_desc
}

@Composable
private fun DoloInfoDialog(
    title: String,
    body: String,
    onClose: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.dialog_close))
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        shape = MaterialTheme.shapes.large,
    )
}

@Preview(name = "Pengaturan Terang", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SettingsScreenLightPreview() {
    DoloTheme(themeMode = ThemeMode.LIGHT) {
        SettingsScreen(
            themeMode = ThemeMode.LIGHT,
            onThemeModeChange = {},
        )
    }
}

@Preview(name = "Pengaturan Gelap", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun SettingsScreenDarkPreview() {
    DoloTheme(themeMode = ThemeMode.DARK) {
        SettingsScreen(
            themeMode = ThemeMode.DARK,
            onThemeModeChange = {},
        )
    }
}
