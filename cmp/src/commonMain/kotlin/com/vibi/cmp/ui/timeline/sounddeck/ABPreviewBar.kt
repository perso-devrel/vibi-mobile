package com.vibi.cmp.ui.timeline.sounddeck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.vibi.cmp.theme.LocalVibiColors
import com.vibi.cmp.theme.LocalVibiTypography
import com.vibi.cmp.theme.VibiShape
import com.vibi.cmp.theme.VibiSpacing
import com.vibi.shared.ui.timeline.PreviewMode

/** 타임라인과 전체 화면에서 같은 재생 위치의 원본·편집 소리를 비교한다. */
@Composable
fun ABPreviewBar(
    mode: PreviewMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalVibiColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(horizontal = VibiSpacing.sm, vertical = VibiSpacing.xxs)
            .clip(VibiShape.pill)
            .background(tokens.panelBg)
            .border(width = 1.dp, color = tokens.hairline, shape = VibiShape.pill)
            .padding(VibiSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(VibiSpacing.xxs),
    ) {
        SegmentChip(
            label = "원본 소리",
            selected = mode == PreviewMode.ORIGINAL,
            onClick = { if (mode != PreviewMode.ORIGINAL) onToggle() },
            modifier = Modifier.weight(1f),
        )
        SegmentChip(
            label = "편집한 소리",
            selected = mode == PreviewMode.MIX,
            onClick = { if (mode != PreviewMode.MIX) onToggle() },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SegmentChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalVibiColors.current
    val typo = LocalVibiTypography.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(VibiShape.pill)
            .background(if (selected) tokens.accent else tokens.panelBg)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) tokens.backgroundPrimary else tokens.onBackgroundPrimary,
            style = typo.bodySm,
        )
    }
}
