package com.playereden.edensatchel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Entry points only; storage and navigation remain owned by MainActivity. */
@Composable
internal fun SatchelHomeMenu(
    enabled: Boolean, onDice: () -> Unit, onCounters: () -> Unit,
    onCreative: () -> Unit, onEncounter: () -> Unit, onInventory: () -> Unit,
    onCharacters: () -> Unit, onBackup: () -> Unit, onAdventure: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Eden's Satchel", style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() })
                Text("Infinite worlds. One satchel.", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        HomeSection("At the table") {
            HomePair("Dice tray", "open-dice", onDice, "Tabletop counters", "open-counters",
                onCounters, enabled, firstPrimary = true)
            HomeTile("Initiative tracker", "open-encounter", onEncounter, enabled, Modifier.fillMaxWidth())
        }
        HomeSection("Adventures") {
            HomeTile("Adventure preview", "open-adventure", onAdventure, enabled, Modifier.fillMaxWidth(), primary = true)
        }
        HomeSection("Your collection") {
            HomePair("Character library", "open-characters", onCharacters,
                "Inventory", "open-inventory", onInventory, enabled)
            HomeTile("Creative collection", "open-creative", onCreative, enabled, Modifier.fillMaxWidth())
        }
        HomeSection("Local data") {
            HomeTile("Satchel backup", "open-backup", onBackup, enabled, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun HomeSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
private fun HomePair(
    first: String, firstTag: String, firstAction: () -> Unit,
    second: String, secondTag: String, secondAction: () -> Unit,
    enabled: Boolean, firstPrimary: Boolean = false
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Use available content width, and fall back to full-width actions for larger text.
        if (maxWidth >= 320.dp && LocalDensity.current.fontScale <= 1.2f) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                HomeTile(first, firstTag, firstAction, enabled, Modifier.weight(1f), firstPrimary)
                HomeTile(second, secondTag, secondAction, enabled, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeTile(first, firstTag, firstAction, enabled, Modifier.fillMaxWidth(), firstPrimary)
                HomeTile(second, secondTag, secondAction, enabled, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun HomeTile(
    label: String, tag: String, action: () -> Unit, enabled: Boolean,
    modifier: Modifier, primary: Boolean = false
) {
    val target = modifier.heightIn(min = 64.dp).testTag(tag)
    val padding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    if (primary) {
        Button(onClick = action, enabled = enabled, modifier = target,
            shape = MaterialTheme.shapes.medium, contentPadding = padding) {
            Text(label, textAlign = TextAlign.Center)
        }
    } else {
        OutlinedButton(onClick = action, enabled = enabled, modifier = target,
            shape = MaterialTheme.shapes.medium, contentPadding = padding) {
            Text(label, textAlign = TextAlign.Center)
        }
    }
}
