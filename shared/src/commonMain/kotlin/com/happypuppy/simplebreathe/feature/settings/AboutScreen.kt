package com.happypuppy.simplebreathe.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happypuppy.simplebreathe.core.platform.AppVersionProvider
import com.happypuppy.simplebreathe.core.platform.PlatformInfo
import com.happypuppy.simplebreathe.core.platform.StoreReviewOpener
import com.happypuppy.simplebreathe.core.ui.components.SettingsActionRow
import com.happypuppy.simplebreathe.resources.Res
import com.happypuppy.simplebreathe.resources.about_license_body
import com.happypuppy.simplebreathe.resources.about_license_title
import com.happypuppy.simplebreathe.resources.about_privacy_body
import com.happypuppy.simplebreathe.resources.about_privacy_body_ios
import com.happypuppy.simplebreathe.resources.about_privacy_title
import com.happypuppy.simplebreathe.resources.about_studio_brand
import com.happypuppy.simplebreathe.resources.about_version_format
import com.happypuppy.simplebreathe.resources.app_name
import com.happypuppy.simplebreathe.resources.cd_back
import com.happypuppy.simplebreathe.resources.error_open_store
import com.happypuppy.simplebreathe.resources.happy_puppy_logo_badge
import com.happypuppy.simplebreathe.resources.settings_rate_app
import com.happypuppy.simplebreathe.resources.settings_rate_app_desc
import com.happypuppy.simplebreathe.resources.settings_rate_app_desc_ios
import com.happypuppy.simplebreathe.resources.settings_rate_app_ios
import com.happypuppy.simplebreathe.resources.title_about
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    val appVersionProvider: AppVersionProvider = koinInject()
    val storeReviewOpener: StoreReviewOpener = koinInject()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val storeErrorMsg = stringResource(Res.string.error_open_store)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.title_about)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(Res.string.cd_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = stringResource(Res.string.about_version_format, appVersionProvider.versionName),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.about_privacy_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            if (PlatformInfo.isIos) Res.string.about_privacy_body_ios else Res.string.about_privacy_body,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.about_license_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(Res.string.about_license_body),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                SettingsActionRow(
                    title = stringResource(
                        if (PlatformInfo.isIos) Res.string.settings_rate_app_ios else Res.string.settings_rate_app,
                    ),
                    subtitle = stringResource(
                        if (PlatformInfo.isIos) Res.string.settings_rate_app_desc_ios else Res.string.settings_rate_app_desc,
                    ),
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        storeReviewOpener.openStoreReview {
                            scope.launch {
                                snackbarHostState.showSnackbar(storeErrorMsg)
                            }
                        }
                    },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.happy_puppy_logo_badge),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(72.dp),
                )
                Text(
                    text = stringResource(Res.string.about_studio_brand),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
