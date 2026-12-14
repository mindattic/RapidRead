package com.mindattic.rapidread.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mindattic.rapidread.data.OrpColor
import com.mindattic.rapidread.data.ReaderSettings
import com.mindattic.rapidread.data.WordAlignment
import com.mindattic.rapidread.engine.Chunker
import com.mindattic.rapidread.ui.theme.rsvpWordStyle

/**
 * The flashed chunk. In ORP mode it is split around its Optimal Recognition Point so the focus
 * letter stays at the same spot on screen word after word, and the eye never has to re-aim
 * (see [Chunker.orpIndex]). Long chunks shrink to fit instead of being clipped.
 *
 * When [settings.peripheralWords] is on, the previous and next chunk are shown dimmed in fixed-width
 * strips either side, each masked by the same horizontal gradient regardless of the word's own length —
 * the fade is a property of the strip, not of the text, so it looks identical chunk after chunk and never
 * breaks the reader's flow. Independently, when [settings.scrollTransition] is on, each new chunk
 * scrolls up into place while the old one scrolls up and fades out above it, instead of simply cutting.
 */
@Composable
fun RsvpWordDisplay(
    text: String,
    settings: ReaderSettings,
    previousText: String = "",
    nextText: String = "",
    modifier: Modifier = Modifier,
) {
    val baseStyle = rsvpWordStyle(settings)
    val textColor = MaterialTheme.colorScheme.onBackground
    val highlight = when (settings.orpColor) {
        OrpColor.THEME -> MaterialTheme.colorScheme.primary
        OrpColor.NONE -> textColor
        OrpColor.CUSTOM -> Color(settings.customOrpColorArgb)
        else -> Color(settings.orpColor.argb!!)
    }
    val guideColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.35f)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (settings.peripheralWords) {
            PeripheralWord(previousText, baseStyle, textColor, towardStart = true, modifier = Modifier.weight(0.8f))
        }
        BoxWithConstraints(modifier = Modifier.weight(if (settings.peripheralWords) 2.4f else 1f).clearAndSetSemantics { }) {
            val available = with(density) { maxWidth.toPx() } * 0.94f

            @Composable
            fun WordContent(displayText: String) {
                val orp = if (settings.alignment == WordAlignment.ORP) Chunker.orpIndex(displayText, settings.vowelFocus) else 0
                val before = if (displayText.isEmpty()) "" else displayText.substring(0, orp)
                val pivot = if (displayText.isEmpty()) "" else displayText.substring(orp, orp + 1)
                val after = if (displayText.isEmpty()) "" else displayText.substring(orp + 1)
                val style: TextStyle = remember(displayText, baseStyle, available, settings.alignment, settings.vowelFocus) {
                    val needed = if (settings.alignment == WordAlignment.ORP) {
                        val b = measurer.measure(before, baseStyle).size.width
                        val p = measurer.measure(pivot, baseStyle).size.width
                        val a = measurer.measure(after, baseStyle).size.width
                        2f * maxOf(b, a) + p
                    } else {
                        measurer.measure(displayText, baseStyle).size.width.toFloat()
                    }
                    if (needed <= available || needed <= 0f) baseStyle
                    else baseStyle.copy(fontSize = baseStyle.fontSize * (available / needed))
                }

                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (settings.guideMarks) GuideMark(guideColor)
                    if (settings.alignment == WordAlignment.ORP) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(before, style = style, color = textColor, textAlign = TextAlign.End, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
                            Text(pivot, style = style, color = highlight, maxLines = 1, softWrap = false)
                            Text(after, style = style, color = textColor, textAlign = TextAlign.Start, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
                        }
                    } else {
                        Text(displayText, style = style, color = textColor, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.fillMaxWidth())
                    }
                    if (settings.guideMarks) GuideMark(guideColor)
                }
            }

            if (settings.scrollTransition) {
                AnimatedContent(
                    targetState = text,
                    transitionSpec = {
                        if (settings.reduceMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            (slideInVertically(initialOffsetY = { it }) + fadeIn()) togetherWith
                                (slideOutVertically(targetOffsetY = { -it }) + fadeOut())
                        }
                    },
                    label = "rsvp-word",
                ) { animatedText -> WordContent(animatedText) }
            } else {
                WordContent(text)
            }
        }
        if (settings.peripheralWords) {
            PeripheralWord(nextText, baseStyle, textColor, towardStart = false, modifier = Modifier.weight(0.8f))
        }
    }
}

/**
 * A dimmed, single-line peek at the chunk before or after the one in focus, in a fixed-width strip
 * masked by a gradient that always spans the strip's full width — never the text's — so the fade
 * looks exactly the same regardless of how long or short that word is.
 */
@Composable
private fun PeripheralWord(text: String, baseStyle: TextStyle, textColor: Color, towardStart: Boolean, modifier: Modifier = Modifier) {
    val peripheralStyle = baseStyle.copy(fontSize = baseStyle.fontSize * 0.55f)
    Text(
        text,
        style = peripheralStyle,
        color = textColor.copy(alpha = 0.55f),
        textAlign = if (towardStart) TextAlign.End else TextAlign.Start,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.fillMaxWidth().fadeTowardEdge(towardStart),
    )
}

/** Masks content with a horizontal gradient from fully visible (near the centre) to transparent (at the edge). */
private fun Modifier.fadeTowardEdge(towardStart: Boolean): Modifier = this
    .graphicsLayer(alpha = 0.99f)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.horizontalGradient(
                colors = if (towardStart) listOf(Color.Transparent, Color.Black) else listOf(Color.Black, Color.Transparent),
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/** A short vertical tick above/below the focus point: something fixed for the eye to rest on. */
@Composable
private fun GuideMark(color: Color) {
    Box(modifier = Modifier.padding(vertical = 6.dp).width(2.dp).height(14.dp).background(color))
}
