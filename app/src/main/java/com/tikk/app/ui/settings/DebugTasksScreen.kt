package com.tikk.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tikk.app.data.repository.TikkRepository
import com.tikk.app.ui.theme.LocalTikkColors
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugTasksScreen(
    repository: TikkRepository,
    onBack: () -> Unit
) {
    val colors = LocalTikkColors.current
    val allTasks by repository.observeAllTasksWithSubtasks().collectAsStateWithLifecycle(initialValue = emptyList())
    val today = LocalDate.now()

    val totalCount = allTasks.size
    val unfinishedBeforeToday = allTasks.count {
        !it.task.isDone && it.task.dueDate != null && it.task.dueDate.isBefore(today)
    }
    val countByDate = allTasks.groupBy { it.task.dueDate?.toString() ?: "No date (Anytime)" }
        .toSortedMap(compareByDescending { it })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Task DB Inspector (Debug)") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        },
        containerColor = colors.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = colors.surfaceFlat) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Total tasks in DB: $totalCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Unfinished with date < today ($today): $unfinishedBeforeToday", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(countByDate.entries.toList(), key = { it.key }) { (dateStr, list) ->
                val doneCount = list.count { it.task.isDone }
                val openCount = list.size - doneCount
                Surface(shape = RoundedCornerShape(14.dp), color = colors.surfaceFlat) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(dateStr, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                        Text("open $openCount · done $doneCount", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

