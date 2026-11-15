package me.mudkip.moememos.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import me.mudkip.moememos.data.model.DailyUsageStat
import me.mudkip.moememos.ui.theme.brandHeatmapAccent
import java.time.LocalDate

@Composable
fun HeatmapStat(day: DailyUsageStat) {
    val borderWidth = if (day.date == LocalDate.now()) 1.dp else 0.dp
    // Empty days are the neutral surface; busier days step toward the theme accent, so the scale reads darker on
    // light themes and brighter on dark ones.
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val accent = brandHeatmapAccent() ?: MaterialTheme.colorScheme.primary
    val color = when (day.count) {
        0 -> empty
        1 -> lerp(empty, accent, 0.3f)
        2 -> lerp(empty, accent, 0.55f)
        in 3..4 -> lerp(empty, accent, 0.8f)
        else -> accent
    }
    var modifier = Modifier
        .fillMaxSize()
        .aspectRatio(1F, true)
        .clip(RoundedCornerShape(2.dp))
        .background(color = color)
    if (day.date == LocalDate.now()) {
        modifier = modifier.border(
            borderWidth,
            MaterialTheme.colorScheme.onBackground,
            shape = RoundedCornerShape(2.dp)
        )
    }

    Box(modifier = modifier)
}