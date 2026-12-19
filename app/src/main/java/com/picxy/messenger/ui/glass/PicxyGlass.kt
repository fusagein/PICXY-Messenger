package com.picxy.messenger.ui.glass

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.picxy.messenger.ui.theme.PicxyColors
import com.picxy.messenger.ui.theme.PicxyDimensions
import com.picxy.messenger.ui.theme.PicxyMotion
import com.picxy.messenger.ui.theme.PicxyShapes

/**
 * PICXY Liquid Glass design system.
 *
 * Real Backdrop sampling where a [Backdrop] is available (provided at the app
 * root via [LocalPicxyBackdrop] or passed explicitly); otherwise a solid,
 * fully-functional fallback surface. Every control here is a real control —
 * no decorative-only UI.
 */

val LocalPicxyBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Provides the app-wide backdrop to all glass components below it. */
@Composable
fun ProvideGlassBackdrop(backdrop: Backdrop?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPicxyBackdrop provides backdrop, content = content)
}

/* ------------------------------------------------------------------ */
/* Surfaces                                                            */
/* ------------------------------------------------------------------ */

/**
 * Elevated translucent glass control surface (hierarchy level 2/3).
 * With a backdrop: real refraction (vibrancy + blur + lens) and soft edge
 * highlight. Without: solid [PicxyColors.SurfaceElevated] + hairline border.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = PicxyShapes.md,
    backdrop: Backdrop? = LocalPicxyBackdrop.current,
    alpha: Float = 0.58f,
    tint: Color = PicxyColors.SurfaceElevated,
    bordered: Boolean = true,
    content: @Composable () -> Unit
) {
    val base = modifier.clip(shape)
    val container = if (backdrop != null) {
        base
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(7f.dp.toPx())
                    lens(15f.dp.toPx(), 28f.dp.toPx())
                },
                onDrawSurface = { drawRect(tint.copy(alpha = alpha)) }
            )
            .clip(shape)
    } else {
        base.background(tint)
    }
    val withBorder = if (bordered) {
        container.border(PicxyDimensions.hairline, PicxyColors.SubtleBorder, shape)
    } else container
    Box(modifier = withBorder) { content() }
}

/** Solid content surface (hierarchy level 1) — dense lists stay opaque. */
@Composable
fun SolidSurface(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = PicxyShapes.md,
    color: Color = PicxyColors.SurfaceDark,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.clip(shape).background(color)) { content() }
}

/* ------------------------------------------------------------------ */
/* Buttons                                                             */
/* ------------------------------------------------------------------ */

enum class GlassButtonVariant { Primary, Secondary, Destructive }

/**
 * Primary / secondary / destructive glass action with spring press feedback.
 * Destructive stays monochrome — distinguished by hairline + high-contrast
 * label, never by an unrelated brand color.
 */
@Composable
fun GlassButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: GlassButtonVariant = GlassButtonVariant.Primary,
    enabled: Boolean = true,
    height: Dp = PicxyDimensions.buttonHeight,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    backdrop: Backdrop? = LocalPicxyBackdrop.current
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = PicxyMotion.pressSpring,
        label = "glassPress"
    )
    val shape = PicxyShapes.pill
    val fill: Color = when (variant) {
        GlassButtonVariant.Primary -> PicxyColors.PureWhite
        GlassButtonVariant.Secondary -> Color.Transparent
        GlassButtonVariant.Destructive -> PicxyColors.SurfacePressed
    }
    val fg: Color = when (variant) {
        GlassButtonVariant.Primary -> PicxyColors.PureBlack
        GlassButtonVariant.Secondary -> PicxyColors.PureWhite
        GlassButtonVariant.Destructive -> PicxyColors.PureWhite
    }
    val container = Modifier
        .scale(scale)
        .height(height)
        .clip(shape)
        .let { m ->
            if (variant == GlassButtonVariant.Secondary && backdrop != null) {
                m.drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = { vibrancy(); blur(6f.dp.toPx()); lens(13f.dp.toPx(), 24f.dp.toPx()) },
                    onDrawSurface = { drawRect(PicxyColors.SurfaceElevated.copy(alpha = 0.55f)) }
                ).clip(shape)
            } else m.background(fill)
        }
        .let { m ->
            if (variant != GlassButtonVariant.Primary) {
                m.border(
                    PicxyDimensions.hairline,
                    if (variant == GlassButtonVariant.Destructive) PicxyColors.Hairline else PicxyColors.SubtleBorder,
                    shape
                )
            } else m
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick
        )
        .padding(contentPadding)
        .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
    Box(container, contentAlignment = Alignment.Center) {
        Text(
            label,
            color = fg,
            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center
        )
    }
}

/** Circular glass icon button — 48dp touch target, slot icon. */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    size: Dp = PicxyDimensions.touchTarget,
    contentDescription: String? = null,
    backdrop: Backdrop? = LocalPicxyBackdrop.current,
    icon: @Composable (tint: Color) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.92f else 1f, PicxyMotion.pressSpring, label = "iconPress"
    )
    val shape = CircleShape
    val tint = if (selected) PicxyColors.PureBlack else PicxyColors.PureWhite
    val container = Modifier
        .scale(scale)
        .size(size)
        .clip(shape)
        .let { m ->
            if (backdrop != null && !selected) {
                m.drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = { vibrancy(); blur(6f.dp.toPx()); lens(13f.dp.toPx(), 24f.dp.toPx()) },
                    onDrawSurface = { drawRect(PicxyColors.SurfaceElevated.copy(alpha = 0.55f)) }
                ).clip(shape)
            } else m.background(if (selected) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
        }
        .border(PicxyDimensions.hairline, PicxyColors.SubtleBorder, shape)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick
        )
        .then(
            if (contentDescription != null) Modifier.semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            } else Modifier
        )
        .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
    Box(container, contentAlignment = Alignment.Center) { icon(tint) }
}

/* ------------------------------------------------------------------ */
/* Toggle                                                              */
/* ------------------------------------------------------------------ */

/** Liquid toggle — spring-driven thumb, 48dp effective touch area. */
@Composable
fun GlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
    hapticsEnabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val thumb by animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        animationSpec = PicxyMotion.toggleThumbSpring,
        label = "toggleThumb"
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (pressed) 0.95f else 1f, PicxyMotion.pressSpring, label = "togglePress"
    )
    Box(
        modifier = modifier
            .scale(pressScale)
            .width(50.dp)
            .height(30.dp)
            .clip(PicxyShapes.pill)
            .background(if (checked) PicxyColors.PureWhite else PicxyColors.SurfacePressed)
            .border(PicxyDimensions.hairline, PicxyColors.SubtleBorder, PicxyShapes.pill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            )
            .then(
                if (contentDescription != null) Modifier.semantics {
                    this.contentDescription = contentDescription
                    role = Role.Switch
                } else Modifier
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumb)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) PicxyColors.PureBlack else PicxyColors.TextSecondary)
        )
    }
}

/* ------------------------------------------------------------------ */
/* Chip                                                                */
/* ------------------------------------------------------------------ */

/** Selector chip — filters, sort modes, day pickers. Active = white fill. */
@Composable
fun GlassChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    backdrop: Backdrop? = LocalPicxyBackdrop.current
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.95f else 1f, PicxyMotion.pressSpring, label = "chipPress"
    )
    val shape = PicxyShapes.sm
    val container = Modifier
        .scale(scale)
        .clip(shape)
        .let { m ->
            if (!selected && backdrop != null) {
                m.drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = { vibrancy(); blur(5f.dp.toPx()); lens(11f.dp.toPx(), 20f.dp.toPx()) },
                    onDrawSurface = { drawRect(PicxyColors.SurfaceElevated.copy(alpha = 0.5f)) }
                ).clip(shape)
            } else m.background(if (selected) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
        }
        .border(PicxyDimensions.hairline, PicxyColors.SubtleBorder, shape)
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Tab,
            onClick = onClick
        )
        .padding(horizontal = 14.dp, vertical = 8.dp)
        .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
    Box(container, contentAlignment = Alignment.Center) {
        Text(
            label,
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
            color = if (selected) PicxyColors.PureBlack else PicxyColors.TextSecondary
        )
    }
}

/* ------------------------------------------------------------------ */
/* Progress                                                            */
/* ------------------------------------------------------------------ */

/** Monochrome progress — determinate when [progress] given, else indeterminate. */
@Composable
fun GlassProgress(
    progress: Float?,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp
) {
    val color = PicxyColors.PureWhite
    val track = PicxyColors.SurfacePressed
    if (progress == null) {
        LinearProgressIndicator(
            modifier = modifier.fillMaxWidth().height(height).clip(PicxyShapes.pill),
            color = color,
            trackColor = track,
        )
    } else {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = modifier.fillMaxWidth().height(height).clip(PicxyShapes.pill),
            color = color,
            trackColor = track,
        )
    }
}

/* ------------------------------------------------------------------ */
/* Toolbar                                                             */
/* ------------------------------------------------------------------ */

/** Floating glass toolbar / top bar container. */
@Composable
fun GlassToolbar(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalPicxyBackdrop.current,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .height(PicxyDimensions.toolbarHeight)
            .clip(PicxyShapes.xl)
            .let { m ->
                if (backdrop != null) {
                    m.drawBackdrop(
                        backdrop = backdrop,
                        shape = { PicxyShapes.xl },
                        effects = { vibrancy(); blur(7f.dp.toPx()); lens(15f.dp.toPx(), 28f.dp.toPx()) },
                        onDrawSurface = { drawRect(PicxyColors.SurfaceDark.copy(alpha = 0.55f)) }
                    ).clip(PicxyShapes.xl)
                } else m.background(PicxyColors.SurfaceDark.copy(alpha = 0.92f))
            }
            .border(PicxyDimensions.hairline, PicxyColors.SubtleBorder, PicxyShapes.xl)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/* ------------------------------------------------------------------ */
/* Floating bottom tab bar                                             */
/* ------------------------------------------------------------------ */

@Immutable
data class GlassTab(
    val key: String,
    val label: String,
    val icon: @Composable (selected: Boolean) -> Unit
)

/**
 * Floating liquid bottom navigation. Animated selection pill, real
 * navigation callbacks, navigation-bar insets. Only wire it into apps where
 * bottom navigation genuinely improves the workflow.
 */
@Composable
fun GlassTabBar(
    tabs: List<GlassTab>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalPicxyBackdrop.current
) {
    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .clip(PicxyShapes.xl)
            .let { m ->
                if (backdrop != null) {
                    m.drawBackdrop(
                        backdrop = backdrop,
                        shape = { PicxyShapes.xl },
                        effects = { vibrancy(); blur(8f.dp.toPx()); lens(16f.dp.toPx(), 30f.dp.toPx()) },
                        onDrawSurface = { drawRect(PicxyColors.SurfaceElevated.copy(alpha = 0.6f)) }
                    ).clip(PicxyShapes.xl)
                } else m.background(PicxyColors.SurfaceElevated.copy(alpha = 0.96f))
            }
            .border(PicxyDimensions.hairline, PicxyColors.SubtleBorder, PicxyShapes.xl)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        tabs.forEach { tab ->
            val selected = tab.key == selectedKey
            val pillAlpha by animateFloatAsState(
                if (selected) 1f else 0f, PicxyMotion.fastTween, label = "tabPill"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(PicxyShapes.md)
                    .background(PicxyColors.PureWhite.copy(alpha = 0.12f * pillAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(tab.key) }
                    )
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tab.icon(selected)
                Text(
                    tab.label,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = if (selected) PicxyColors.PureWhite else PicxyColors.TextMuted
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Dialogs & sheets                                                    */
/* ------------------------------------------------------------------ */

/**
 * Application-owned dialog container: compact floating glass panel.
 * (System permission dialogs are intentionally NOT replaced.)
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalPicxyBackdrop.current,
    title: String? = null,
    confirmLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest) {
        val shape = PicxyShapes.lg
        val container = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clip(shape)
            .let { m ->
                if (backdrop != null) {
                    m.drawBackdrop(
                        backdrop = backdrop,
                        shape = { shape },
                        effects = { vibrancy(); blur(8f.dp.toPx()); lens(16f.dp.toPx(), 30f.dp.toPx()) },
                        onDrawSurface = { drawRect(PicxyColors.SurfaceDark.copy(alpha = 0.72f)) }
                    ).clip(shape)
                } else m.background(PicxyColors.SurfaceDark)
            }
            .border(PicxyDimensions.hairline, PicxyColors.SubtleBorder, shape)
            .padding(22.dp)
        Column(modifier = container.then(modifier)) {
            if (title != null) {
                Text(
                    title,
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    color = PicxyColors.PureWhite
                )
                androidx.compose.foundation.layout.Spacer(Modifier.height(10.dp))
            }
            content()
            if (confirmLabel != null || dismissLabel != null) {
                androidx.compose.foundation.layout.Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (dismissLabel != null) {
                        GlassButton(
                            label = dismissLabel,
                            onClick = onDismissRequest,
                            variant = GlassButtonVariant.Secondary,
                            height = PicxyDimensions.controlHeight
                        )
                    }
                    if (confirmLabel != null && onConfirm != null) {
                        GlassButton(
                            label = confirmLabel,
                            onClick = { onConfirm(); onDismissRequest() },
                            height = PicxyDimensions.controlHeight
                        )
                    }
                }
            }
        }
    }
}

/**
 * Modifier helper for application-owned bottom sheets: applies the glass
 * container (backdrop) or solid fallback + top rounding. Combine with your
 * own drag/safe-area handling.
 */
fun Modifier.glassSheet(
    backdrop: Backdrop?,
    alpha: Float = 0.66f
): Modifier {
    val shape = PicxyShapes.xl
    return this
        .fillMaxWidth()
        .clip(shape)
        .let { m ->
            if (backdrop != null) {
                m.drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = { vibrancy(); blur(8f.dp.toPx()); lens(16f.dp.toPx(), 30f.dp.toPx()) },
                    onDrawSurface = { drawRect(PicxyColors.SurfaceElevated.copy(alpha = alpha)) }
                ).clip(shape)
            } else m.background(PicxyColors.SurfaceElevated.copy(alpha = 0.97f))
        }
        .border(PicxyDimensions.hairline, PicxyColors.SubtleBorder, shape)
}

/** Standard dimming scrim behind modal glass content. */
@Composable
fun GlassScrim(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PicxyColors.PureBlack.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    )
}
