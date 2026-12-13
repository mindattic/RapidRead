package com.mindattic.rapidread.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.mindattic.rapidread.engine.Chunker
import com.mindattic.rapidread.ui.theme.RsvpWordStyle

/**
 * The flashed chunk, split around its Optimal Recognition Point so the pivot letter stays fixed
 * at the same spot on screen word after word - the eye never has to re-aim (see [Chunker.orpIndex]).
 */
@Composable
fun RsvpWordDisplay(text: String, modifier: Modifier = Modifier) {
    val orp = Chunker.orpIndex(text)
    val before = text.substring(0, orp)
    val pivot = text.substring(orp, orp + 1)
    val after = text.substring(orp + 1)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = before,
            style = RsvpWordStyle,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = pivot,
            style = RsvpWordStyle,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = after,
            style = RsvpWordStyle,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f),
        )
    }
}
