package com.example.surveyapp.ui.theme.screens.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.surveyapp.data.BudgetViewModel
import com.example.surveyapp.data.Transaction
import com.example.surveyapp.navigation.ROUTE_ADD_TRANSACTION
import com.example.surveyapp.navigation.BottomNavigationBar
import com.google.firebase.auth.FirebaseAuth
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun transactionsScreen(navController: NavController) {
    val viewModel: BudgetViewModel = viewModel()
    val context = LocalContext.current
    val currentUser = FirebaseAuth.getInstance().currentUser

    var filter by remember { mutableStateOf(TxFilter.ALL) }

    LaunchedEffect(currentUser) {
        currentUser?.uid?.let { userId ->
            viewModel.fetchTransactions(userId, context)
        }
    }

    val txs = viewModel.transactions
    val totalIncome = txs.filter { it.type == "income" }.sumOf { it.amount }
    val totalExpense = txs.filter { it.type == "expense" }.sumOf { it.amount }
    val net = totalIncome - totalExpense

    val filtered = remember(txs, filter) {
        txs.filter { t ->
            when (filter) {
                TxFilter.ALL -> true
                TxFilter.INCOME -> t.type == "income"
                TxFilter.EXPENSE -> t.type == "expense"
            }
        }.sortedByDescending { s -> s.date.toLongOrNull() ?: 0L }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text("Transactions", fontWeight = FontWeight.SemiBold) })
        },
        bottomBar = { BottomNavigationBar(navController) },
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate(ROUTE_ADD_TRANSACTION) }) {
                Icon(Icons.Filled.Add, contentDescription = "Add Transaction")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Summary pills
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryPill(
                    title = "Income",
                    value = formatKsh(totalIncome),
                    container = Color(0xFFDCFCE7),
                    content = Color(0xFF166534),
                    modifier = Modifier.weight(1f)
                )
                SummaryPill(
                    title = "Expenses",
                    value = formatKsh(totalExpense),
                    container = Color(0xFFFEE2E2),
                    content = Color(0xFF991B1B),
                    modifier = Modifier.weight(1f)
                )
                SummaryPill(
                    title = "Net",
                    value = (if (net < 0) "-" else "+") + formatKsh(kotlin.math.abs(net)),
                    container = Color(0xFFE0E7FF),
                    content = Color(0xFF1E3A8A),
                    modifier = Modifier.weight(1f)
                )
            }

            // Filter chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == TxFilter.ALL, onClick = { filter = TxFilter.ALL }, label = { Text("All") })
                FilterChip(selected = filter == TxFilter.INCOME, onClick = { filter = TxFilter.INCOME }, label = { Text("Income") })
                FilterChip(selected = filter == TxFilter.EXPENSE, onClick = { filter = TxFilter.EXPENSE }, label = { Text("Expense") })
            }

            // List
            if (filtered.isEmpty()) {
                EmptyTransactionsCard()
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filtered) { t ->
                        TransactionRow(
                            transaction = t,
                            onDelete = { viewModel.deleteTransaction(t.id, context) }
                        )
                    }
                }
            }
        }
    }
}

private enum class TxFilter { ALL, INCOME, EXPENSE }

@Composable
private fun SummaryPill(
    title: String,
    value: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.heightIn(min = 86.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = container),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, color = content, fontSize = MaterialTheme.typography.labelLarge.fontSize)
            Spacer(Modifier.height(6.dp))
            Text(value, color = content, fontWeight = FontWeight.Bold, fontSize = MaterialTheme.typography.titleMedium.fontSize)
        }
    }
}

@Composable
private fun TransactionRow(transaction: Transaction, onDelete: () -> Unit) {
    val isIncome = transaction.type == "income"
    val tint = if (isIncome) Color(0xFF22C55E) else Color(0xFFEF4444)

    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (isIncome) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward, contentDescription = null, tint = tint)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(transaction.description, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(transaction.category, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Text(formatDate(transaction.date), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                val signed = (if (isIncome) "+" else "-") + formatKsh(kotlin.math.abs(transaction.amount))
                Text(signed, color = if (isIncome) Color(0xFF166534) else Color(0xFF991B1B), fontWeight = FontWeight.Bold)
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun EmptyTransactionsCard() {
    ElevatedCard(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No transactions yet", fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text("Tap + to add your first transaction", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatKsh(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "KE"))
    return "Ksh ${nf.format(value)}"
}

private fun formatDate(timestamp: String): String {
    return try {
        val date = Date(timestamp.toLong())
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        "Unknown date"
    }
}
