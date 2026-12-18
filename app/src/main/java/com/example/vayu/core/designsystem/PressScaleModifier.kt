package com.example.vayu.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Pure scale target calculation for press feedback.
 * Returns [pressedScale] only when actively pressed, enabled, and reduced motion is off.
 */
internal fun resolvePressScaleTarget(
    isPressed: Boolean,
    enabled: Boolean,
    reducedMotion: Boolean,
    pressedScale: Float = VayuMotion.PRESS_SCALE,
): Float = if (isPressed && isPressScaleActive(enabled = enabled, reducedMotion = reducedMotion)) {
    pressedScale
} else {
    1f
}

internal fun isPressScaleActive(
    enabled: Boolean,
    reducedMotion: Boolean,
): Boolean = enabled && !reducedMotion

private val QuickPressSpringIn: FiniteAnimationSpec<Float> = spring(
    dampingRatio = VayuMotion.QUICK_PRESS_DAMPING_RATIO,
    stiffness = VayuMotion.QUICK_PRESS_STIFFNESS,
)

private val QuickPressSpringOut: FiniteAnimationSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = VayuMotion.QUICK_PRESS_STIFFNESS,
)

internal fun resolvePressScaleSpec(
    isPressed: Boolean,
    useQuickPressSpring: Boolean = false,
): FiniteAnimationSpec<Float> = if (useQuickPressSpring) {
    if (isPressed) QuickPressSpringIn else QuickPressSpringOut
} else if (isPressed) {
    VayuMotion.PressInTween
} else {
    VayuMotion.SpringFloat
}

/**
 * Applies tactile press-scale feedback (0.96f on press in ~105ms, shared spring back on release)
 * strictly in the graphics-layer phase without triggering composition or layout changes.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = VayuMotion.PRESS_SCALE,
    useQuickPressSpring: Boolean = false,
): Modifier = this then PressScaleElement(
    interactionSource = interactionSource,
    enabled = enabled,
    pressedScale = pressedScale,
    useQuickPressSpring = useQuickPressSpring,
)

private data class PressScaleElement(
    private val interactionSource: InteractionSource,
    private val enabled: Boolean,
    private val pressedScale: Float,
    private val useQuickPressSpring: Boolean,
) : ModifierNodeElement<PressScaleNode>() {
    override fun create(): PressScaleNode = PressScaleNode(
        interactionSource = interactionSource,
        enabled = enabled,
        pressedScale = pressedScale,
        useQuickPressSpring = useQuickPressSpring,
    )

    override fun update(node: PressScaleNode) {
        node.update(
            interactionSource = interactionSource,
            enabled = enabled,
            pressedScale = pressedScale,
            useQuickPressSpring = useQuickPressSpring,
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "pressScale"
        properties["interactionSource"] = interactionSource
        properties["enabled"] = enabled
        properties["pressedScale"] = pressedScale
        properties["useQuickPressSpring"] = useQuickPressSpring
    }
}

private class PressScaleNode(
    private var interactionSource: InteractionSource,
    private var enabled: Boolean,
    private var pressedScale: Float,
    private var useQuickPressSpring: Boolean,
) : Modifier.Node(),
    LayoutModifierNode,
    CompositionLocalConsumerModifierNode,
    ObserverModifierNode {

    override val shouldAutoInvalidate: Boolean = false

    private val scaleAnimatable = Animatable(1f)
    private var reducedMotion: Boolean = false
    private var collectorJob: Job? = null
    private var animationJob: Job? = null

    override fun onAttach() {
        refreshReducedMotion()
        restartCollection()
    }

    override fun onObservedReadsChanged() {
        val previousReducedMotion = reducedMotion
        refreshReducedMotion()
        if (previousReducedMotion != reducedMotion) {
            restartCollection()
        }
    }

    override fun onDetach() {
        collectorJob?.cancel()
        collectorJob = null
        animationJob?.cancel()
        animationJob = null
    }

    fun update(
        interactionSource: InteractionSource,
        enabled: Boolean,
        pressedScale: Float,
        useQuickPressSpring: Boolean,
    ) {
        val changed = this.interactionSource != interactionSource ||
            this.enabled != enabled ||
            this.pressedScale != pressedScale ||
            this.useQuickPressSpring != useQuickPressSpring
        this.interactionSource = interactionSource
        this.enabled = enabled
        this.pressedScale = pressedScale
        this.useQuickPressSpring = useQuickPressSpring
        if (changed && isAttached) {
            restartCollection()
        }
    }

    private fun refreshReducedMotion() {
        observeReads {
            reducedMotion = currentValueOf(LocalVayuMotion).reducedMotion
        }
    }

    private fun restartCollection() {
        collectorJob?.cancel()
        collectorJob = null
        animationJob?.cancel()
        animationJob = null

        if (!isPressScaleActive(enabled = enabled, reducedMotion = reducedMotion)) {
            if (scaleAnimatable.value != 1f || scaleAnimatable.targetValue != 1f) {
                coroutineScope.launch {
                    scaleAnimatable.snapTo(1f)
                }
            }
            return
        }

        val currentSource = interactionSource
        collectorJob = coroutineScope.launch {
            val activePresses = mutableSetOf<PressInteraction.Press>()
            currentSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePresses.add(interaction)
                    is PressInteraction.Release -> activePresses.remove(interaction.press)
                    is PressInteraction.Cancel -> activePresses.remove(interaction.press)
                }
                val isPressed = activePresses.isNotEmpty()
                val target = resolvePressScaleTarget(
                    isPressed = isPressed,
                    enabled = enabled,
                    reducedMotion = reducedMotion,
                    pressedScale = pressedScale,
                )
                if (scaleAnimatable.targetValue != target || scaleAnimatable.value != target) {
                    animationJob?.cancel()
                    animationJob = launch {
                        scaleAnimatable.animateTo(
                            targetValue = target,
                            animationSpec = resolvePressScaleSpec(
                                isPressed = isPressed,
                                useQuickPressSpring = useQuickPressSpring,
                            ),
                        )
                    }
                }
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val scale = if (isPressScaleActive(enabled = enabled, reducedMotion = reducedMotion)) {
                    scaleAnimatable.value
                } else {
                    1f
                }
                scaleX = scale
                scaleY = scale
            }
        }
    }
}
