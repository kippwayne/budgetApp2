package com.example.surveyapp.ui.theme.screens.budget

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.surveyapp.data.BudgetViewModel
import com.example.surveyapp.navigation.BottomNavigationBar
import com.google.firebase.auth.FirebaseAuth
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun budgetScreen(navController: NavController) {
    val context = LocalContext.current
    val budgetViewModel: BudgetViewModel = viewModel()
    val currentUser = FirebaseAuth.getInstance().currentUser

    var showAddDialog by remember { mutableStateOf(false) }
    var categoryText by remember { mutableStateOf("") }
    var budgetAmountText by remember { mutableStateOf("") }

    var selectedFilter by remember { mutableStateOf(BudgetFilter.ALL) }

    LaunchedEffect(currentUser) {
        currentUser?.uid?.let { userId ->
            budgetViewModel.fetchBudgets(userId, context)
            budgetViewModel.fetchTransactions(userId, context)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Budget Management", fontWeight = FontWeight.SemiBold) }
            )
        },
        bottomBar = { BottomNavigationBar(navController) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add Budget")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Budget Categories",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                // Filters
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedFilter == BudgetFilter.ALL,
                            onClick = { selectedFilter = BudgetFilter.ALL },
                            label = { Text("All") }
                        )
                        FilterChip(
                            selected = selectedFilter == BudgetFilter.NEARING,
                            onClick = { selectedFilter = BudgetFilter.NEARING },
                            label = { Text("Nearing limit") }
                        )
                        FilterChip(
                            selected = selectedFilter == BudgetFilter.OVER,
                            onClick = { selectedFilter = BudgetFilter.OVER },
                            label = { Text("Over budget") }
                        )
                    }
                    Row {
                        FilterChip(
                            selected = selectedFilter == BudgetFilter.UNDER,
                            onClick = { selectedFilter = BudgetFilter.UNDER },
                            label = { Text("On track") }
                        )
                    }
                }
            }

            if (budgetViewModel.budgets.isEmpty()) {
                item { EmptyBudgetsCard() }
            } else {
                val items = budgetViewModel.budgets.filter { b ->
                    val spent = budgetViewModel.getSpentAmount(b.category)
                    val ratio = if (b.budgetAmount <= 0.0) 0.0 else spent / b.budgetAmount
                    when (selectedFilter) {
                        BudgetFilter.ALL -> true
                        BudgetFilter.NEARING -> ratio in 0.8..0.9999
                        BudgetFilter.OVER -> ratio >= 1.0
                        BudgetFilter.UNDER -> ratio < 0.8
                    }
                }
                items(items) { budget ->
                    val spentAmount = budgetViewModel.getSpentAmount(budget.category)
                    BudgetItemCard(
                        category = budget.category,
                        spent = spentAmount,
                        total = budget.budgetAmount
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddBudgetDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = {
                val amount = budgetAmountText.toDoubleOrNull()
                if (categoryText.isNotBlank() && amount != null && amount > 0) {
                    currentUser?.uid?.let { userId ->
                        budgetViewModel.addBudget(categoryText, amount, userId, context)
                    }
                    categoryText = ""
                    budgetAmountText = ""
                    showAddDialog = false
                }
            },
            categoryText = categoryText,
            onCategoryChange = { categoryText = it },
            amountText = budgetAmountText,
            onAmountChange = { budgetAmountText = it }
        )
    }
}

private enum class BudgetFilter { ALL, NEARING, OVER, UNDER }

@Composable
private fun BudgetItemCard(category: String, spent: Double, total: Double) {
    val ratio = if (total <= 0.0) 0f else (spent / total).coerceAtMost(1.0).toFloat()
    val animated by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(650, easing = LinearEasing), label = "budget-progress"
    )

    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(category, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Text(
                    text = "${spent.formatKsh()} / ${total.formatKsh()}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = animated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = when {
                    ratio >= 1f -> MaterialTheme.colorScheme.error
                    ratio >= 0.8f -> Color(0xFFFF9800)
                    else -> MaterialTheme.colorScheme.primary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            val remaining = total - spent
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (remaining >= 0) "Remaining: ${remaining.formatKsh()}" else "Over by: ${(-remaining).formatKsh()}",
                    color = if (remaining >= 0) Color(0xFF166534) else MaterialTheme.colorScheme.error,
                    fontSize = 13.sp
                )
                if (ratio >= 1f) {
                    AssistChip(onClick = { /* TODO: go to category details */ }, label = { Text("Over budget") }, leadingIcon = { Icon(Icons.Filled.Warning, null) })
                } else if (ratio >= 0.8f) {
                    AssistChip(onClick = { /* TODO */ }, label = { Text("Nearing limit") }, leadingIcon = { Icon(Icons.Filled.Warning, null) })
                } else {
                    AssistChip(onClick = { /* TODO */ }, label = { Text("On track") }, leadingIcon = { Icon(Icons.Filled.CheckCircle, null) })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBudgetDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    categoryText: String,
    onCategoryChange: (String) -> Unit,
    amountText: String,
    onAmountChange: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Budget Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = categoryText,
                    onValueChange = onCategoryChange,
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = onAmountChange,
                    label = { Text("Budget Amount (Ksh)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EmptyBudgetsCard() {
    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(10.dp))
            Text("No budgets created yet", fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text("Tap the + button to create your first budget", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

private fun Double.formatKsh(): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "KE"))
    return "Ksh ${nf.format(this)}"
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BudgetPreview() {
    budgetScreen(rememberNavController())
}
