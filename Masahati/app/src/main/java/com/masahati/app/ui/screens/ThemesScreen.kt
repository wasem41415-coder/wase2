package com.masahati.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.prefs.AppPrefs
import com.masahati.app.data.prefs.ThemeMode
import com.masahati.app.ui.components.GhostButton
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.components.smallShape
import com.masahati.app.ui.theme.MasahatiThemes
import com.masahati.app.ui.theme.ThemeMeta
import kotlinx.coroutines.launch

class ThemesViewModel(private val container: AppContainer) : ViewModel() {
    val prefs = container.prefs.prefs

    fun pickTheme(id: String, isDark: Boolean) =
        viewModelScope.launch { container.prefs.setTheme(id, isDark) }

    fun setMode(mode: String) = viewModelScope.launch { container.prefs.setThemeMode(mode) }
    fun setPower(on: Boolean) = viewModelScope.launch { container.prefs.setPowerSave(on) }
    fun reset() = viewModelScope.launch { container.prefs.resetTheme() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesScreen(container: AppContainer) {
    val vm: ThemesViewModel = appViewModel { ThemesViewModel(container) }
    val prefs by vm.prefs.collectAsState(initial = AppPrefs())
    val c = com.masahati.app.ui.theme.MasahatiTheme.colors
    var expanded by remember { mutableStateOf(false) }

    val modeOptions = listOf(
        ThemeMode.MANUAL to "يدوي — النمط الذي أختاره",
        ThemeMode.AUTO to "تلقائي — حسب مظهر النظام",
        ThemeMode.POWER to "توفير الطاقة — داكن عند التفعيل وفاتح عند الإيقاف"
    )
    val activeId = MasahatiThemes.effectiveId(
        prefs.themeId, prefs.themeMode, prefs.powerSave,
        prefs.lastDarkTheme, prefs.lastLightTheme,
        systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Text("تخصيص المظهر", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                "اختر نمط الواجهة الذي يناسب طريقة استخدامك. يتغير التصميم العام فوراً مع الاحتفاظ بملاحظاتك وبياناتك.",
                color = c.muted, fontSize = 13.sp
            )
        }

        item {
            MasahatiCard {
                Column {
                    Text("طريقة التبديل", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("طريقة تحديد النمط", color = c.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        TextField(
                            value = modeOptions.firstOrNull { it.first == prefs.themeMode }?.second ?: "",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = smallShape(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = c.surface2, unfocusedContainerColor = c.surface2,
                                focusedIndicatorColor = c.primary, unfocusedIndicatorColor = c.line,
                                focusedTextColor = c.text, unfocusedTextColor = c.text
                            )
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            modeOptions.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = { vm.setMode(key); expanded = false }
                                )
                            }
                        }
                    }
                    Text(
                        "يمكنك الاختيار من 20 ثيمًا متوازنًا: 10 داكنة و10 فاتحة.",
                        color = c.faint, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "تفعيل وضع توفير الطاقة (تحويل الواجهة إلى نمط داكن)",
                                color = c.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "عند التفعيل يُستخدم آخر نمط داكن اخترته، وعند الإيقاف آخر نمط فاتح.",
                                color = c.muted, fontSize = 12.sp
                            )
                        }
                        Switch(checked = prefs.powerSave, onCheckedChange = { vm.setPower(it) })
                    }
                }
            }
        }

        item {
            Text("أنماط الواجهة العشرين", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "20 هوية بصرية متوازنة: 10 ثيمات داكنة و10 فاتحة، ولكل منها ألوانه وخاماته وزخارفه الخاصة.",
                color = c.faint, fontSize = 12.sp
            )
        }

        items(MasahatiThemes.ALL, key = { it.id }) { theme ->
            ThemeCard(
                theme = theme,
                isCurrent = theme.id == activeId,
                onPick = { vm.pickTheme(theme.id, theme.colors.isDark) }
            )
        }

        item {
            val info = MasahatiThemes.byId(activeId)
            MasahatiCard {
                Column {
                    Text("معلومات النمط الحالي: ${info.name}", color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(info.info, color = c.muted, fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(info.colors.bg, info.colors.surface, info.colors.primary, info.colors.accent, info.colors.text).forEach { col ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(1.dp, c.line2, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        item {
            GhostButton("↺ استعادة إعدادات المظهر الافتراضية", onClick = { vm.reset() })
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun ThemeCard(theme: ThemeMeta, isCurrent: Boolean, onPick: () -> Unit) {
    val c = com.masahati.app.ui.theme.MasahatiTheme.colors
    val tc = theme.colors
    MasahatiCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                if (isCurrent) 2.dp else 0.dp,
                c.primary, RoundedCornerShape(tc.corner.dp)
            ),
        onClick = onPick
    ) {
        Column {
            // Live preview strip using the theme's own palette.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tc.bg)
                    .border(1.dp, tc.line2, RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(tc.primary)
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(tc.accent)
                    )
                    Spacer(Modifier.weight(1f))
                    if (isCurrent) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tc.primary)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Check, null, tint = tc.onPrimary, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("الحالي", color = tc.onPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tc.surface)
                            .border(1.dp, tc.line, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Column {
                            Box(Modifier.fillMaxWidth(0.7f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(tc.primary))
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.fillMaxWidth(0.5f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(tc.text.copy(alpha = 0.4f)))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tc.surface)
                            .border(1.dp, tc.line, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Column {
                            Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(tc.accent))
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.fillMaxWidth(0.45f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(tc.text.copy(alpha = 0.4f)))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(theme.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                if (theme.isNew) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(c.accent.copy(alpha = 0.15f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) { Text("جديد", color = c.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    if (theme.colors.isDark) "داكن" else "فاتح",
                    color = c.muted, fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(theme.desc, color = c.muted, fontSize = 12.5.sp)
        }
    }
}
