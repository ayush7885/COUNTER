package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.CountdownEventEntity
import com.example.data.local.EventCategory
import com.example.data.local.displayCategoryLabel
import com.example.data.prefs.DefaultSortMode
import com.example.data.prefs.UserPreferences
import com.example.domain.CountdownEngine
import com.example.domain.CountdownStatus
import com.example.ui.components.CountdownEventCard

private enum class EventStatusFilter(val label: String) {
    ACTIVE("Active"),
    PINNED("Pinned"),
    COMPLETED("Completed"),
    ARCHIVED("Archived")
}

@Composable
fun EventsScreen(
    events: List<CountdownEventEntity>,
    prefs: UserPreferences,
    nowMillis: Long,
    onEventClick: (Long) -> Unit,
    onAddEventClick: () -> Unit,
    onEditEvent: (Long) -> Unit,
    onDuplicateEvent: (CountdownEventEntity) -> Unit,
    onDeleteEvent: (CountdownEventEntity) -> Unit,
    onTogglePinned: (CountdownEventEntity) -> Unit,
    onToggleCompleted: (CountdownEventEntity) -> Unit,
    onToggleArchived: (CountdownEventEntity) -> Unit,
    onSetFeatured: (Long) -> Unit,
    onChangeSortMode: (DefaultSortMode) -> Unit,
    onMoveEvent: (List<CountdownEventEntity>, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(EventStatusFilter.ACTIVE) }
    var selectedCategory by remember { mutableStateOf<EventCategory?>(null) }

    val filteredEvents = remember(events, searchQuery, statusFilter, selectedCategory, prefs.defaultSortMode, nowMillis) {
        val base = events.filter { event ->
            val bd = CountdownEngine.calculate(event, nowMillis)
            val matchesStatus = when (statusFilter) {
                EventStatusFilter.ACTIVE -> !event.isArchived && !event.isCompleted && bd.status != CountdownStatus.COMPLETED
                EventStatusFilter.PINNED -> !event.isArchived && event.isPinned
                EventStatusFilter.COMPLETED -> !event.isArchived && (event.isCompleted || bd.status == CountdownStatus.COMPLETED)
                EventStatusFilter.ARCHIVED -> event.isArchived
            }
            val matchesCategory = selectedCategory == null || EventCategory.fromName(event.category) == selectedCategory
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                event.title.contains(q, ignoreCase = true) ||
                event.description.contains(q, ignoreCase = true) ||
                event.displayCategoryLabel().contains(q, ignoreCase = true)
            matchesStatus && matchesCategory && matchesQuery
        }

        when (prefs.defaultSortMode) {
            DefaultSortMode.NEAREST -> base.sortedWith(
                compareByDescending<CountdownEventEntity> { it.isPinned }
                    .thenBy { !it.hasDateSet }
                    .thenBy { CountdownEngine.resolveTargetEpochMillis(it, nowMillis) }
            )
            DefaultSortMode.MANUAL -> base.sortedBy { it.sortOrder }
            DefaultSortMode.ALPHABETICAL -> base.sortedWith(
                compareByDescending<CountdownEventEntity> { it.isPinned }
                    .thenBy { it.title.lowercase() }
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("events_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ALL COUNTDOWNS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Events Vault",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Button(
                    onClick = onAddEventClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("events_add_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Event")
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search events, categories, notes...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("events_search_input")
            )
        }

        // Status Tabs (Active, Pinned, Completed, Archived)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EventStatusFilter.entries) { filter ->
                    FilterChip(
                        selected = statusFilter == filter,
                        onClick = { statusFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("status_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Category Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All Categories") }
                    )
                }
                items(EventCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.displayName) }
                    )
                }
            }
        }

        // Sort Selector Row
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Sort:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DefaultSortMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.defaultSortMode == mode,
                        onClick = { onChangeSortMode(mode) },
                        label = { Text(mode.displayName.substringBefore(" ")) }
                    )
                }
            }
        }

        if (filteredEvents.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp)
                    ) {
                        Text(
                            text = "No matching events",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Adjust your filters or tap New Event to track a milestone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filteredEvents, key = { _, e -> e.id }) { index, event ->
                var menuExpanded by remember { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth()) {
                    CountdownEventCard(
                        event = event,
                        nowMillis = nowMillis,
                        prefs = prefs,
                        onClick = { onEventClick(event.id) },
                        showReorderControls = prefs.defaultSortMode == DefaultSortMode.MANUAL,
                        canMoveUp = index > 0,
                        canMoveDown = index < filteredEvents.lastIndex,
                        onMoveUp = { onMoveEvent(filteredEvents, index, index - 1) },
                        onMoveDown = { onMoveEvent(filteredEvents, index, index + 1) }
                    )
                    if (prefs.defaultSortMode != DefaultSortMode.MANUAL) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 8.dp, end = 6.dp)
                        ) {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Filled.MoreVert,
                                    contentDescription = "More actions for ${event.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Edit") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                    onClick = { menuExpanded = false; onEditEvent(event.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Set as Featured") },
                                    leadingIcon = { Icon(Icons.Filled.Star, null) },
                                    onClick = { menuExpanded = false; onSetFeatured(event.id) }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (event.isPinned) "Unpin" else "Pin to Top") },
                                    leadingIcon = { Icon(Icons.Filled.PushPin, null) },
                                    onClick = { menuExpanded = false; onTogglePinned(event) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Duplicate") },
                                    leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                                    onClick = { menuExpanded = false; onDuplicateEvent(event) }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (event.isCompleted) "Mark Active" else "Mark Completed") },
                                    leadingIcon = { Icon(Icons.Filled.CheckCircle, null) },
                                    onClick = { menuExpanded = false; onToggleCompleted(event) }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (event.isArchived) "Unarchive" else "Archive") },
                                    leadingIcon = {
                                        Icon(
                                            if (event.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                            null
                                        )
                                    },
                                    onClick = { menuExpanded = false; onToggleArchived(event) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error)
                                    },
                                    onClick = { menuExpanded = false; onDeleteEvent(event) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
