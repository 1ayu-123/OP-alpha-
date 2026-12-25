package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.StrategyItemEntity
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.TacticalProgressBar

@Composable
fun VaultScreen(
    items: List<StrategyItemEntity>,
    onToggleItem: (StrategyItemEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    BackHandler { onBack() }

    val grouped = items.groupBy { it.category }
    val done = items.count { it.isChecked }
    val total = items.size.coerceAtLeast(1)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = cs.primary
                        )
                    }
                    Column {
                        Text("MODULE 05 // DOSSIER", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        Text("Paper Presentation Vault", style = MaterialTheme.typography.headlineMedium, color = cs.onSurface)
                    }
                }
                StatusBadge("$done/$total", cs.secondary, cs.secondaryContainer)
            }
        }

        item {
            TacticalProgressBar(progress = done.toFloat() / total.toFloat(), color = cs.secondary)
        }

        grouped.forEach { (category, rules) ->
            item(key = "header_$category") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    code = "SCORING PROTOCOL",
                    title = category,
                    trailingBadge = "${rules.count { it.isChecked }}/${rules.size}",
                    badgeColor = cs.primary
                )
            }
            items(rules, key = { it.id }) { rule ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleItem(rule) },
                    shape = RoundedCornerShape(10.dp),
                    color = cs.surface,
                    border = BorderStroke(
                        1.dp,
                        if (rule.isChecked) cs.secondary.copy(alpha = 0.6f) else cs.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (rule.isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (rule.isChecked) cs.secondary else cs.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.ruleTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (rule.isChecked) cs.secondary else cs.onSurface
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = rule.ruleDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
