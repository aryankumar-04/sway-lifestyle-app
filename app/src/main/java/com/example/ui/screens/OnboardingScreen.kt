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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.Layout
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
import androidx.compose.ui.unit.Constraints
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
    systemBarsPadding: PaddingValues,
    imeVisible: Boolean,
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SwayTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val imeInsets = WindowInsets.ime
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

    val navBottomPx = with(density) { systemBarsPadding.calculateBottomPadding().roundToPx() }
    val imeFieldGapPx = with(density) { 16.dp.roundToPx() }

    // Container uses ONLY system-bar padding (never IME), so its bounds and the "Get Started"
    // button position never shift when the keyboard opens. The keyboard slides over the button.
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
                top = systemBarsPadding.calculateTopPadding(),
                bottom = systemBarsPadding.calculateBottomPadding(),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        val verticalPadding = ((maxHeight - 360.dp) * 0.08f).coerceIn(12.dp, 28.dp)
        val sectionGap = ((maxHeight - 360.dp) * 0.05f).coerceIn(8.dp, 16.dp)
        val contentWidth = (maxWidth - 48.dp).coerceIn(0.dp, 412.dp)
        val naturalHeroHeight = (contentWidth * 0.75f).coerceAtLeast(0.dp)
        val verticalPaddingPx = with(density) { verticalPadding.roundToPx() }
        val buttonGapPx = with(density) { (sectionGap * 1.25f).roundToPx() }

        // Remember resting Y coordinate of the button (for current screen height) so it never moves.
        val restButtonY = remember(maxHeight) { mutableIntStateOf(-1) }
        val restUpperBottomY = remember(maxHeight) { mutableIntStateOf(-1) }

        Layout(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            content = {
                // Child 0: Upper content (hero, title, subtitle, name field).
                // Shrinks hero smoothly in the exact same layout pass as IME insets.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(sectionGap, Alignment.Bottom),
                ) {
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
                }

                // Child 1: Fixed "Get Started" button (never moves, fades, or shifts with IME).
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
            },
        ) { measurables, constraints ->
            val maxW = constraints.maxWidth
            val maxH = constraints.maxHeight
            val imeAboveNavPx = (imeInsets.getBottom(this) - navBottomPx).coerceAtLeast(0)

            val buttonPlaceable = measurables[1].measure(
                Constraints(minWidth = maxW, maxWidth = maxW, minHeight = 0, maxHeight = maxH),
            )

            // Establish the exact resting positions once (or whenever keyboard is closed).
            if (imeAboveNavPx == 0 || restButtonY.intValue < 0) {
                val availableForRestUpper = (maxH - verticalPaddingPx * 2 - buttonGapPx - buttonPlaceable.height)
                    .coerceAtLeast(0)
                val restUpper = measurables[0].measure(
                    Constraints(minWidth = maxW, maxWidth = maxW, minHeight = 0, maxHeight = availableForRestUpper),
                )
                val totalGroupH = restUpper.height + buttonGapPx + buttonPlaceable.height
                val groupTopY = ((maxH - totalGroupH) / 2).coerceAtLeast(verticalPaddingPx)
                restUpperBottomY.intValue = groupTopY + restUpper.height
                restButtonY.intValue = (restUpperBottomY.intValue + buttonGapPx)
                    .coerceAtMost((maxH - verticalPaddingPx - buttonPlaceable.height).coerceAtLeast(0))

                layout(maxW, maxH) {
                    buttonPlaceable.placeRelative(0, restButtonY.intValue)
                    restUpper.placeRelative(0, (restUpperBottomY.intValue - restUpper.height).coerceAtLeast(0))
                }
            } else {
                // Keyboard is open or animating: keep button locked at restButtonY.intValue.
                // Only adjust the upper content's bottom boundary so the name field always clears the keyboard.
                val imeTopY = maxH - imeAboveNavPx
                val upperBottomY = minOf(restUpperBottomY.intValue, imeTopY - imeFieldGapPx)
                val upperMaxH = (upperBottomY - verticalPaddingPx).coerceAtLeast(0)
                val upperPlaceable = measurables[0].measure(
                    Constraints(minWidth = maxW, maxWidth = maxW, minHeight = 0, maxHeight = upperMaxH),
                )
                val upperY = (upperBottomY - upperPlaceable.height).coerceAtLeast(0)

                layout(maxW, maxH) {
                    buttonPlaceable.placeRelative(0, restButtonY.intValue)
                    upperPlaceable.placeRelative(0, upperY)
                }
            }
        }
    }
}
