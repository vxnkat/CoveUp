package com.vxnkat.coveup.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Files
import com.adamglin.phosphoricons.regular.Gear
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.Plus
import com.vxnkat.coveup.AppState

// The "Premium" look: deep navy (or soft blue-white), a glow in the top-left corner,
// rounded cards with a thin edge, blue accent chips and a floating pill navigation bar.

/** Screen background: the theme colour with a soft glow of the accent colour in the top-left corner. */
@Composable
fun Modifier.appBackground(): Modifier {
    val bg = MaterialTheme.colorScheme.background
    val glow = MaterialTheme.colorScheme.primary
    val dark = bg.red < 0.5f
    val strength = if (dark) 0.30f else 0.13f
    return this
        .background(bg)
        .drawBehind {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = strength), Color.Transparent),
                    center = Offset(0f, 0f),
                    radius = size.maxDimension * 0.75f,
                ),
            )
        }
}

/** A rounded card with a thin edge and a very soft top-to-bottom shade. */
@Composable
fun Modifier.card(radius: Dp = 22.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    val top = MaterialTheme.colorScheme.surface
    val dark = MaterialTheme.colorScheme.background.red < 0.5f
    val bottom = if (dark) lerp(top, MaterialTheme.colorScheme.background, 0.45f) else top
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(top, bottom)), shape)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
}

/** Small blue pill like "+ Add" or "+ New". */
@Composable
fun AccentChip(label: String, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = accent)
    }
}

/** Section title with an optional blue chip on the right. */
@Composable
fun SectionHeader(title: String, chip: String? = null, onChip: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (chip != null) AccentChip(chip, onChip)
    }
}

/** A small rounded label such as "20 items". */
@Composable
fun InfoChip(text: String) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Round button with a thin edge (like the bell and grid buttons in the design). */
@Composable
fun CircleButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Outlined pill with a round blue arrow button, like "Get Started". */
@Composable
fun PillArrowButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(32.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            .border(1.dp, accent.copy(alpha = 0.5f), shape)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(start = 28.dp))
        Box(
            Modifier
                .padding(6.dp)
                .size(50.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center,
        ) { Icon(PhosphorIcons.Regular.CaretRight, null, Modifier.size(22.dp), tint = Color.White) }
    }
}

/** The floating pill with Home, Files and Settings, and the round + button next to it. */
@Composable
fun PremiumNavBar(s: AppState) {
    val accent = MaterialTheme.colorScheme.primary
    val pill = RoundedCornerShape(32.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier
                .weight(1f)
                .height(62.dp)
                .shadow(10.dp, pill)
                .clip(pill)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, pill),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavSlot(s.tab == 0, { s.tab = 0 }) { tint -> Icon(PhosphorIcons.Regular.House, "Home", Modifier.size(24.dp), tint = tint) }
            NavSlot(s.tab == 1, { s.tab = 1 }) { tint -> Icon(PhosphorIcons.Regular.Files, "Files", Modifier.size(24.dp), tint = tint) }
            NavSlot(s.tab == 2, { s.tab = 2 }) { tint -> Icon(PhosphorIcons.Regular.Gear, "Settings", Modifier.size(24.dp), tint = tint) }
        }
        if (s.tab != 2 && !s.selecting) {
            Box(
                Modifier
                    .size(62.dp)
                    .shadow(12.dp, CircleShape)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable {
                        s.addSheetFolder = null
                        s.addSheetOpen = true
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(PhosphorIcons.Regular.Plus, "Add", Modifier.size(28.dp), tint = Color.White) }
        }
    }
}

@Composable
private fun NavSlot(selected: Boolean, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier
            .width(76.dp)
            .height(62.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        icon(tint)
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) accent else Color.Transparent),
        )
    }
}
