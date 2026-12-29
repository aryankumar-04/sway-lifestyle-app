package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.PROFILE_NAME_MAX_LENGTH
import com.example.ui.components.SwayPrimaryButton
import com.example.ui.components.swayAnimatedFieldColors
import com.example.ui.theme.SwayTextStyles
import com.example.ui.theme.SwayTheme

@Composable
fun OnboardingScreen(
    contentPadding: PaddingValues,
    imeVisible: Boolean,
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var name by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var nameFieldFocused by remember { mutableStateOf(false) }

    BackHandler(enabled = imeVisible) {
        focusManager.clearFocus()
        keyboard?.hide()
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_welcome_hero)
    } else {
        null
    }
    val heroRequest = remember(context, density) {
        val w = with(density) { 420.dp.roundToPx() }.coerceAtMost(720)
        val h = (w * 3) / 4
        ImageRequest.Builder(context)
            .data(R.drawable.img_welcome_hero)
            .size(w, h)
            .crossfade(false)
            .build()
    }

    // Single inset application from Scaffold(safeDrawing), which is already synced frame-by-frame
    // with IME insets. No delayed bringIntoView, no verticalScroll fight, no second shift.
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .pointerInput(imeVisible) {
                detectTapGestures {
                    if (imeVisible) {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    }
                }
            }
            .padding(
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding(),
            ),
        contentAlignment = Alignment.Center,
    ) {
        val verticalPadding = ((maxHeight - 360.dp) * 0.08f).coerceIn(12.dp, 28.dp)
        val sectionGap = ((maxHeight - 360.dp) * 0.05f).coerceIn(8.dp, 16.dp)
        val contentWidth = (maxWidth - 48.dp).coerceIn(0.dp, 412.dp)
        val naturalHeroHeight = (contentWidth * 0.75f).coerceAtLeast(0.dp)

        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = verticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(sectionGap, Alignment.CenterVertically),
        ) {
            // Shrinks smoothly in the exact same layout pass as IME insets so the name field
            // and "Get Started" button always remain fully visible above the keyboard.
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .height(naturalHeroHeight)
                    .clip(RoundedCornerShape(28.dp)),
            ) {
                AsyncImage(
                    model = heroRequest,
                    contentDescription = "Sway welcome illustration",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sectionGap * 0.6f),
            ) {
                Text(
                    text = stringResource(R.string.welcome_title),
                    style = SwayTextStyles.statLg,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = SwayTextStyles.bodyLg,
                    color = colors.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.welcome_name_label),
                    style = SwayTextStyles.labelLg,
                    color = colors.onSurface,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(PROFILE_NAME_MAX_LENGTH) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.welcome_name_placeholder),
                            style = SwayTextStyles.bodyMd,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                        },
                    ),
                    colors = swayAnimatedFieldColors(isFocused = nameFieldFocused),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { nameFieldFocused = it.isFocused }
                        .testTag("onboarding_name_input"),
                )
            }

            Spacer(modifier = Modifier.height((sectionGap * 0.25f).coerceAtLeast(0.dp)))

            SwayPrimaryButton(
                text = stringResource(R.string.welcome_cta),
                enabled = name.trim().isNotEmpty(),
                isSaving = submitted,
                onClick = {
                    if (!submitted && name.trim().isNotEmpty()) {
                        submitted = true
                        focusManager.clearFocus()
                        keyboard?.hide()
                        onComplete(name)
                    }
                },
                testTag = "onboarding_submit_button",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
