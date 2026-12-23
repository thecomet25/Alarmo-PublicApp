package com.alarmo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.alarmo.alarm.MathProblems
import com.alarmo.data.Difficulty
import com.alarmo.data.MathMission
import kotlin.random.Random

private val countLabels = (1..10).map { it.toString() }

/** Settings for the math mission, shown as a sheet over the editor. */
@Composable
fun MathMissionSheet(
    initial: MathMission,
    onClose: () -> Unit,
    onComplete: (MathMission) -> Unit,
    onPreview: (MathMission) -> Unit,
) {
    var mission by remember { mutableStateOf(initial) }
    // A fixed seed per setting keeps the example steady while you look at it.
    val example = remember(mission.difficulty, mission.subtraction) {
        MathProblems.generate(mission, Random(mission.difficulty.ordinal * 7 + if (mission.subtraction) 3 else 0))
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(AppColors.Scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 40.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(AppColors.Background),
        ) {
            Box(Modifier.fillMaxWidth().height(60.dp)) {
                IconButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = AppColors.TextPrimary)
                }
                Text("Math", color = AppColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Center))
                IconButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(Icons.Outlined.Close, "Close", tint = AppColors.TextPrimary)
                }
            }
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Example", color = AppColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Text(
                    example.text, color = AppColors.TextPrimary, style = ClockStyle, fontSize = 44.sp,
                    fontWeight = FontWeight.Normal, modifier = Modifier.padding(top = 6.dp),
                )
                Row(
                    Modifier
                        .padding(top = 12.dp, bottom = 28.dp)
                        .fillMaxWidth(0.7f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(AppColors.Card)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Check, null, tint = AppColors.Success, modifier = Modifier.size(20.dp))
                    Text(
                        example.answer.toString(), color = AppColors.TextPrimary, style = ClockStyle, fontSize = 34.sp,
                        fontWeight = FontWeight.Normal, textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }

                SectionCard {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                        Text("Difficulty", color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Segmented(
                            options = Difficulty.entries.map { it.label },
                            selected = mission.difficulty.ordinal,
                            onSelect = { mission = mission.copy(difficulty = Difficulty.entries[it]) },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        Text(
                            mission.difficulty.description, color = AppColors.TextSecondary, fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
                Gap(12)
                SectionCard {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Problems", color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        StepButton(Icons.Outlined.Remove, "Fewer", enabled = mission.count > 1) { mission = mission.copy(count = mission.count - 1) }
                        Text(
                            mission.count.toString(), color = AppColors.TextPrimary, style = ClockStyle, fontSize = 22.sp,
                            fontWeight = FontWeight.Normal, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.width(44.dp),
                        )
                        StepButton(Icons.Outlined.Add, "More", enabled = mission.count < 10) { mission = mission.copy(count = mission.count + 1) }
                    }
                    Divider()
                    SettingRow(
                        "Include subtraction",
                        subtitle = "e.g. 14 \u2212 6",
                        checked = mission.subtraction,
                        onClick = { mission = mission.copy(subtraction = !mission.subtraction) },
                    )
                }
                Gap(110)
            }
        }
        BottomFade(Modifier.align(Alignment.BottomCenter)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionButton("Preview", Modifier.weight(0.38f), color = AppColors.CardRaised, textColor = AppColors.TextPrimary) { onPreview(mission) }
            ActionButton("Done", Modifier.weight(0.62f)) { onComplete(mission) }
        }
        }
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(AppColors.CardRaised)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = if (enabled) AppColors.TextPrimary else AppColors.TextDisabled, modifier = Modifier.size(20.dp))
    }
}

/** Two-or-more option toggle: equal-width segments, the chosen one filled. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.CardRaised)
            .padding(3.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (on) AppColors.AccentFill else androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Transparent))
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) AppColors.OnAction else AppColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
