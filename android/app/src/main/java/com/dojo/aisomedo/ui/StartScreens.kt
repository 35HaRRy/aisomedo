package com.dojo.aisomedo.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.dojo.aisomedo.*
import com.dojo.aisomedo.R
import com.dojo.aisomedo.api.ApiConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Mobile version of web/src/promotion/LandingPage.tsx; its button leads to pairing. */
@Composable fun IntroScreen(state: AppUiState, model: AppViewModel, openUrl: (String) -> Unit) {
    val connect = @Composable { Button(onClick = { model.submitOrigin(ApiConfig.BASE_URL) }, enabled = !state.busy,
        modifier = Modifier.fillMaxWidth().testTag("connect-organization")) { IconLabel(Icons.Default.ArrowForward, stringResource(R.string.connect_organization)) } }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppLogo(40.dp); Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
        }
        Text(buildAnnotatedString {
            append(stringResource(R.string.intro_title)); append("\n")
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append(stringResource(R.string.intro_title_accent)) }
        }, style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.intro_text), style = MaterialTheme.typography.bodyLarge, color = muted)
        connect()
        Text(stringResource(R.string.intro_note), style = MaterialTheme.typography.bodySmall, color = muted)

        IntroHeading(R.string.intro_benefits_title)
        listOf(Triple(Icons.Default.Home, R.string.intro_benefit_1_title, R.string.intro_benefit_1_text),
            Triple(Icons.Default.Edit, R.string.intro_benefit_2_title, R.string.intro_benefit_2_text),
            Triple(Icons.Default.CheckCircle, R.string.intro_benefit_3_title, R.string.intro_benefit_3_text)).forEach { (icon, title, text) ->
            IntroCard {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(text), color = muted)
            }
        }

        IntroHeading(R.string.intro_workflow_title)
        val steps = listOf(R.string.intro_step_1_title to R.string.intro_step_1_text, R.string.intro_step_2_title to R.string.intro_step_2_text,
            R.string.intro_step_3_title to R.string.intro_step_3_text, R.string.intro_step_4_title to R.string.intro_step_4_text)
        steps.forEachIndexed { index, (title, text) ->
            IntroCard {
                Text(stringResource(R.string.intro_step_count, index + 1, steps.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(text), color = muted)
            }
        }

        IntroHeading(R.string.intro_android_title)
        Text(stringResource(R.string.intro_android_text), color = muted)
        Text(stringResource(R.string.intro_android_note), style = MaterialTheme.typography.bodySmall, color = muted)

        IntroHeading(R.string.intro_close_title)
        Text(stringResource(R.string.intro_close_text), color = muted)
        connect()
        HorizontalDivider()
        SocialLinks(openUrl)
    }
}

@Composable fun PairingScreen(state: AppUiState, model: AppViewModel, openUrl: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var logo by remember { mutableStateOf<ImageBitmap?>(null) }
    val trimmed = code.trim()
    // Same as the web form: look the organization up once a full 8 character code settles.
    LaunchedEffect(trimmed) {
        logo = null
        if (trimmed.length != 8) return@LaunchedEffect
        delay(350)
        val bytes = model.pairingLogo(trimmed) ?: return@LaunchedEffect
        logo = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AppLogo(96.dp, logo)
        Text(stringResource(R.string.pair_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.pair_help), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.device_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(code, { code = it }, label = { Text(stringResource(R.string.pair_code)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) EyeOff else Eye, contentDescription = stringResource(if (visible) R.string.pair_code_hide else R.string.pair_code_show))
            } })
        Button(onClick = { model.pair(code, name); code = "" }, enabled = !state.busy && name.isNotBlank() && code.isNotBlank(),
            modifier = Modifier.align(Alignment.End)) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.size(ButtonDefaults.IconSpacing)); Text(stringResource(R.string.pair))
        }
        HorizontalDivider()
        SocialLinks(openUrl)
    }
}

@Composable private fun AppLogo(size: androidx.compose.ui.unit.Dp, organization: ImageBitmap? = null) {
    Image(organization?.let(::BitmapPainter) ?: painterResource(R.drawable.logo), contentDescription = stringResource(R.string.app_logo),
        contentScale = ContentScale.Fit, modifier = Modifier.size(size).clip(MaterialTheme.shapes.medium).testTag("app-logo"))
}

@Composable private fun IntroHeading(label: Int) {
    Text(stringResource(label), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 12.dp).semantics { heading() })
}

@Composable private fun IntroCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

/** Single row of footer links, same set as web/src/components/SocialLinks.tsx. */
@Composable fun SocialLinks(openUrl: (String) -> Unit) {
    val links = listOf(
        Triple("https://hayrihabip.com/", stringResource(R.string.social_website), Globe),
        Triple("https://github.com/35HaRRy/aisomedo", "GitHub", icon(GITHUB)),
        Triple("https://www.linkedin.com/in/hayri-habip/", "LinkedIn", icon(LINKEDIN)),
        Triple("https://x.com/35_HaRRy", "X", icon(X)),
        Triple("https://www.instagram.com/hayrihabip/", "Instagram", icon(INSTAGRAM)),
    )
    Row(Modifier.fillMaxWidth().testTag("social-links"), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
        links.forEach { (href, label, vector) ->
            IconButton(onClick = { openUrl(href) }) { Icon(vector, contentDescription = label, modifier = Modifier.size(20.dp)) }
        }
    }
}

internal fun icon(path: String, stroke: Boolean = false) = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    .addPath(addPathNodes(path), fill = if (stroke) null else SolidColor(Color.Black), stroke = if (stroke) SolidColor(Color.Black) else null,
        strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()

internal val InstagramIcon = icon(INSTAGRAM)
internal val Globe = icon("M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0M3.6 9h16.8M3.6 15h16.8M12 3a15 15 0 0 1 0 18a15 15 0 0 1 0-18", stroke = true)
// Material Symbols "visibility" / "visibility_off" (Apache 2.0); material-icons-core does not ship them.
private val Eye = icon("M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z")
private val EyeOff = icon("M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.43-4.75-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46C3.08 8.3 1.78 10.02 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zM7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2zm4.31-.78l3.15 3.15.02-.16c0-1.66-1.34-3-3-3l-.17.01z")
// Brand paths copied from web/src/components/SocialLinks.tsx; keep both in sync.
private const val GITHUB = "M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61-.546-1.387-1.333-1.756-1.333-1.756-1.089-.745.083-.729.083-.729 1.205.084 1.839 1.237 1.839 1.237 1.07 1.834 2.807 1.304 3.492.997.107-.775.418-1.305.762-1.604-2.665-.305-5.467-1.334-5.467-5.930 0-1.31.465-2.38 1.235-3.220-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.910 1.23 3.220 0 4.610-2.805 5.625-5.475 5.920.42.36.81 1.096.81 2.220 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"
private const val LINKEDIN = "M20.447 20.452h-3.554v-5.569c0-1.328-.027-3.037-1.852-3.037-1.853 0-2.136 1.445-2.136 2.939v5.667H9.351V9h3.414v1.561h.046c.477-.9 1.637-1.85 3.37-1.85 3.601 0 4.267 2.37 4.267 5.455v6.286zM5.337 7.433a2.062 2.062 0 0 1-2.063-2.065 2.064 2.064 0 1 1 2.063 2.065zm1.782 13.019H3.555V9h3.564v11.452zM22.225 0H1.771C.792 0 0 .774 0 1.729v20.542C0 23.227.792 24 1.771 24h20.451C23.200 24 24 23.227 24 22.271V1.729C24 .774 23.200 0 22.222 0h.003z"
private const val X = "M18.901 1.153h3.68l-8.04 9.19L24 22.846h-7.406l-5.8-7.584-6.638 7.584H.474l8.6-9.83L0 1.154h7.594l5.243 6.932ZM17.61 20.644h2.039L6.486 3.24H4.298Z"
private const val INSTAGRAM = "M12 0C8.74 0 8.333.015 7.053.072 5.775.132 4.905.333 4.14.63c-.789.306-1.459.717-2.126 1.384S.935 3.35.63 4.14C.333 4.905.131 5.775.072 7.053.012 8.333 0 8.74 0 12s.015 3.667.072 4.947c.06 1.277.261 2.148.558 2.913.306.788.717 1.459 1.384 2.126.667.666 1.336 1.079 2.126 1.384.766.296 1.636.499 2.913.558C8.333 23.988 8.74 24 12 24s3.667-.015 4.947-.072c1.277-.06 2.148-.262 2.913-.558.788-.306 1.459-.718 2.126-1.384.666-.667 1.079-1.335 1.384-2.126.296-.765.499-1.636.558-2.913.06-1.28.072-1.687.072-4.947s-.015-3.667-.072-4.947c-.06-1.277-.262-2.149-.558-2.913-.306-.789-.718-1.459-1.384-2.126C21.319 1.347 20.651.935 19.86.63c-.765-.297-1.636-.499-2.913-.558C15.667.012 15.26 0 12 0zm0 2.16c3.203 0 3.585.016 4.85.071 1.17.055 1.805.249 2.227.415.562.217.96.477 1.382.896.419.42.679.819.896 1.381.164.422.36 1.057.413 2.227.057 1.266.07 1.646.07 4.85s-.015 3.585-.074 4.85c-.061 1.17-.256 1.805-.421 2.227-.224.562-.479.96-.899 1.382-.419.419-.824.679-1.38.896-.42.164-1.065.36-2.235.413-1.274.057-1.649.07-4.859.07-3.211 0-3.586-.015-4.859-.074-1.171-.061-1.816-.256-2.236-.421-.569-.224-.96-.479-1.379-.899-.421-.419-.69-.824-.9-1.38-.165-.42-.359-1.065-.42-2.235-.045-1.26-.061-1.649-.061-4.844 0-3.196.016-3.586.061-4.861.061-1.17.255-1.814.42-2.234.21-.57.479-.96.9-1.381.419-.419.81-.689 1.379-.898.42-.166 1.051-.361 2.221-.421 1.275-.045 1.65-.06 4.859-.06l.045.03zm0 3.678a6.162 6.162 0 1 0 0 12.324 6.162 6.162 0 0 0 0-12.324zM12 16c-2.21 0-4-1.790-4-4s1.790-4 4-4 4 1.790 4 4-1.790 4-4 4zm7.846-10.405a1.436 1.436 0 0 1-2.872 0 1.436 1.436 0 0 1 2.872 0z"
