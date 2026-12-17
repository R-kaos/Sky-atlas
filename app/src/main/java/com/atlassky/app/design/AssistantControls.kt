package com.atlassky.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import com.atlassky.core.AssistantMode

/** Survives rotation, never persisted in a Bundle, backup or database. */
internal class ConversationController : ViewModel() {
    var mode by mutableStateOf(AssistantMode.CHAT)
    var draft by mutableStateOf("")
    val lines = mutableStateListOf<AtlasChatLine>()
    val sessions = mutableStateListOf<AtlasSession>()
    val library = mutableStateListOf<AtlasSaved>()
    var nextId = 1
}

@Composable
internal fun AssistantControls(mode: AssistantMode, palette: AtlasPalette,
                               enabled: Boolean, onChange: (AssistantMode) -> Unit) {
    Row(Modifier.padding(horizontal = 15.dp).widthIn(max = 680.dp).fillMaxWidth()
        .clip(RoundedCornerShape(19.dp)).background(palette.surface).padding(4.dp)
        .selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
        AssistantMode.entries.forEach { item ->
            val selected = mode == item
            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp))
                .background(if (selected) palette.accent else palette.surface)
                .selectable(selected, enabled = enabled, role = Role.Tab) { onChange(item) }
                .padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                Text(item.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    color = if (selected) palette.onAccent else if (enabled) palette.text else palette.subtle)
            }
        }
    }
}
