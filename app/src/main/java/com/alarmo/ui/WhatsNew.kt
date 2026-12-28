package com.alarmo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmo.update.Changelog

/** The changelog: newest first, one bullet per change. */
@Composable
fun WhatsNewDialog(entries: List<Changelog.Entry>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        shape = RoundedCornerShape(24.dp),
        title = { Text("What's new", color = AppColors.TextPrimary) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                entries.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(entry.title, color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        entry.items.forEach { item ->
                            Row {
                                Text("•", color = AppColors.Accent, fontSize = 15.sp, modifier = Modifier.padding(end = 10.dp))
                                Text(item, color = AppColors.TextSecondary, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it", color = AppColors.TextPrimary, fontWeight = FontWeight.SemiBold) } },
    )
}
