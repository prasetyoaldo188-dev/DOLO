package id.prasetyoaldo.dolo.ui.screens.home

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.prasetyoaldo.dolo.BuildConfig
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.data.url.UrlDetectionRepositoryImpl
import id.prasetyoaldo.dolo.domain.model.NetworkStatus
import id.prasetyoaldo.dolo.domain.model.ThemeMode
import id.prasetyoaldo.dolo.domain.model.UrlDetectionResult
import id.prasetyoaldo.dolo.domain.repository.UrlDetectionRepository
import id.prasetyoaldo.dolo.ui.components.DoloCard
import id.prasetyoaldo.dolo.ui.components.DoloConnectivityStatus
import id.prasetyoaldo.dolo.ui.components.DoloIconTile
import id.prasetyoaldo.dolo.ui.components.DoloInfoRow
import id.prasetyoaldo.dolo.ui.components.DoloScreen
import id.prasetyoaldo.dolo.ui.components.DoloSectionHeader
import id.prasetyoaldo.dolo.ui.components.DoloStatusTag
import id.prasetyoaldo.dolo.ui.components.DoloUrlResultCard
import id.prasetyoaldo.dolo.ui.theme.DoloTheme

private const val MAX_INPUT_LENGTH = 2_048

@Composable
fun HomeScreen(
    networkStatus: NetworkStatus = NetworkStatus.unknown(),
    urlDetectionRepository: UrlDetectionRepository,
    sharedUrlText: String? = null,
    onSharedUrlConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val clipboard = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }
    var url by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<UrlDetectionResult?>(null) }

    LaunchedEffect(sharedUrlText) {
        val sharedText = sharedUrlText?.trim()
        if (sharedText.isNullOrEmpty()) {
            return@LaunchedEffect
        }
        val detection = urlDetectionRepository.detect(sharedText)
        url = detection.detectedUrl?.normalizedUrl
            ?: detection.candidates.firstOrNull()?.normalizedUrl
            ?: sharedText
        result = detection
        focusManager.clearFocus()
        onSharedUrlConsumed()
    }

    DoloScreen(modifier = modifier) {
        Text(
            text = stringResource(R.string.home_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = stringResource(R.string.home_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.size(12.dp))
        DoloConnectivityStatus(status = networkStatus)
        Spacer(modifier = Modifier.size(24.dp))

        DoloCard {
            OutlinedTextField(
                value = url,
                onValueChange = {
                    url = it.take(MAX_INPUT_LENGTH)
                    result = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home-url-input"),
                label = { Text(stringResource(R.string.home_url_label)) },
                placeholder = { Text(stringResource(R.string.home_url_placeholder)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_link),
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            val clip = clipboard?.primaryClip
                            val pasted = if (clip != null && clip.itemCount > 0) {
                                clip.getItemAt(0).coerceToText(context)?.toString()?.trim()
                            } else {
                                null
                            }
                            if (!pasted.isNullOrEmpty()) {
                                url = pasted.take(MAX_INPUT_LENGTH)
                                result = null
                            }
                            focusManager.clearFocus()
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_paste),
                            contentDescription = stringResource(R.string.home_paste),
                        )
                    }
                },
                supportingText = { Text(stringResource(R.string.home_input_helper)) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        result = urlDetectionRepository.detect(url)
                    },
                ),
            )

            if (url.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            url = ""
                            result = null
                        },
                    ) {
                        Text(stringResource(R.string.home_clear))
                    }
                }
            }

            Spacer(modifier = Modifier.size(12.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    result = urlDetectionRepository.detect(url)
                },
                enabled = url.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("home-analyze-button"),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = stringResource(R.string.home_analyze),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        result?.let { detection ->
            Spacer(modifier = Modifier.size(12.dp))
            DoloUrlResultCard(
                result = detection,
                onSelectCandidate = { candidate ->
                    url = candidate.normalizedUrl
                    result = urlDetectionRepository.detectCandidate(candidate.normalizedUrl)
                    focusManager.clearFocus()
                },
            )
        }

        Spacer(modifier = Modifier.size(16.dp))
        DoloCard {
            DoloInfoRow(
                iconRes = R.drawable.ic_shield,
                title = stringResource(R.string.home_privacy_title),
                description = stringResource(R.string.home_privacy_body),
            )
        }

        Spacer(modifier = Modifier.size(28.dp))
        DoloSectionHeader(
            title = stringResource(R.string.home_preparing_title),
            description = stringResource(R.string.home_preparing_desc),
        )
        Spacer(modifier = Modifier.size(12.dp))

        DoloCard(contentPadding = PaddingValues(0.dp)) {
            FeatureRow(
                iconRes = R.drawable.ic_video,
                title = stringResource(R.string.home_feature_format_title),
                description = stringResource(R.string.home_feature_format_body),
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            FeatureRow(
                iconRes = R.drawable.ic_download,
                title = stringResource(R.string.home_feature_save_title),
                description = stringResource(R.string.home_feature_save_body),
            )
            HorizontalDivider(
                modifier = Modifier.padding(start = 68.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            FeatureRow(
                iconRes = R.drawable.ic_folder,
                title = stringResource(R.string.home_feature_history_title),
                description = stringResource(R.string.home_feature_history_body),
            )
        }

        Spacer(modifier = Modifier.size(24.dp))
        Text(
            text = stringResource(R.string.home_version, BuildConfig.VERSION_NAME),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.size(8.dp))
    }
}

@Composable
private fun FeatureRow(
    iconRes: Int,
    title: String,
    description: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DoloIconTile(iconRes = iconRes)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.width(8.dp))
                DoloStatusTag(text = stringResource(R.string.home_feature_soon))
            }
            Spacer(modifier = Modifier.size(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "Beranda Terang", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenLightPreview() {
    DoloTheme(themeMode = ThemeMode.LIGHT) {
        HomeScreen(urlDetectionRepository = UrlDetectionRepositoryImpl())
    }
}

@Preview(name = "Beranda Gelap", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenDarkPreview() {
    DoloTheme(themeMode = ThemeMode.DARK) {
        HomeScreen(urlDetectionRepository = UrlDetectionRepositoryImpl())
    }
}
