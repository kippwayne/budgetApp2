package com.example.surveyapp.ui.theme.screens.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.surveyapp.data.BudgetViewModel
import com.example.surveyapp.navigation.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun dashboardScreen(navController: NavController) {
    val context = LocalContext.current
    val budgetViewModel: BudgetViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val currentUser = FirebaseAuth.getInstance().currentUser
    var displayName by remember { mutableStateOf("User") }

    LaunchedEffect(currentUser) {
        currentUser?.uid?.let { userId ->
            budgetViewModel.fetchTransactions(userId, context)
            budgetViewModel.fetchBudgets(userId, context)
            
            // Fetch user data from Firestore
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val username = document.getString("username") ?: document.getString("full_name") ?: "User"
                        displayName = username
                    }
                }
        }
    }

    val totalBalance = budgetViewModel.totalBalance
    val monthlyIncome = budgetViewModel.totalIncome
    val monthlyExpenses = budgetViewModel.totalExpenses

    val greeting = remember { getGreeting() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = greeting, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "Budget Dashboard",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                },
                navigationIcon = {
                    // Minimal profile chip
                    Row(
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = displayName.take(1).uppercase(),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(text = displayName, style = MaterialTheme.typography.labelLarge)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        FirebaseAuth.getInstance().signOut()
                        // Navigate to your login route after logout
                        try { navController.navigate(ROUTE_LOGIN) { popUpTo(0) } } catch (_: Throwable) {}
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout")
                    }
                }
            )
        },
        bottomBar = { BottomNavigationBar(navController) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Hero balance card with gradient
                GradientStatCard(
                    title = "Total Balance",
                    value = totalBalance.formatKsh(),
                    subtitle = "As of today",
                    gradient = Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF6366F1))),
                    icon = Icons.Filled.AccountBalanceWallet
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatPill(
                        title = "Income",
                        value = monthlyIncome.formatKsh(),
                        icon = Icons.Filled.TrendingUp,
                        container = Color(0xFFDCFCE7),
                        content = Color(0xFF166534),
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        title = "Expenses",
                        value = monthlyExpenses.formatKsh(),
                        icon = Icons.Filled.TrendingDown,
                        container = Color(0xFFFEE2E2),
                        content = Color(0xFF991B1B),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick actions
            stickyHeader {
                SectionHeader(title = "Quick Actions")
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        QuickActionCard(
                            icon = Icons.Default.Add,
                            title = "Add Income",
                            color = Color(0xFF16A34A)
                        ) { navController.navigate(ROUTE_ADD_TRANSACTION) }
                    }
                    item {
                        QuickActionCard(
                            icon = Icons.Default.Remove,
                            title = "Add Expense",
                            color = Color(0xFFDC2626)
                        ) { navController.navigate(ROUTE_ADD_TRANSACTION) }
                    }
                    item {
                        QuickActionCard(
                            icon = Icons.Filled.QueryStats,
                            title = "Analytics",
                            color = Color(0xFF7C3AED)
                        ) { navController.navigate(ROUTE_ANALYTICS) }
                    }
                    item {
                        QuickActionCard(
                            icon = Icons.Filled.Flag,
                            title = "Goals",
                            color = Color(0xFFF59E0B)
                        ) { navController.navigate(ROUTE_PROFILE) }
                    }
                }
            }

            // Recent transactions
            stickyHeader { SectionHeader(title = "Recent Transactions") }
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        val recentTransactions = budgetViewModel.transactions.take(3)
                        if (recentTransactions.isEmpty()) {
                            EmptyState(text = "No transactions yet", icon = Icons.Filled.ReceiptLong)
                        } else {
                            recentTransactions.forEachIndexed { index, transaction ->
                                val isExpense = transaction.type == "expense"
                                TransactionItem(
                                    title = transaction.description.ifEmpty { transaction.category },
                                    amount = (if (isExpense) -transaction.amount else transaction.amount).formatSignedKsh(),
                                    date = "Recent",
                                    isExpense = isExpense
                                )
                                if (index < recentTransactions.lastIndex) Divider(Modifier.padding(vertical = 8.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "View All Transactions",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { navController.navigate(ROUTE_TRANSACTIONS) }
                                .padding(vertical = 10.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Budgets
            stickyHeader { SectionHeader(title = "Budget Categories") }
            item {
                val budgets = budgetViewModel.budgets
                if (budgets.isEmpty()) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            EmptyState(
                                text = "No budgets set yet. Create your first budget!",
                                icon = Icons.Filled.PieChart
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        budgets.forEach { budget ->
                            val spent = budgetViewModel.getSpentAmount(budget.category)
                            BudgetCategoryItem(
                                category = budget.category,
                                spent = spent,
                                budget = budget.budgetAmount,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp)
        )
    }
}

@Composable
private fun GradientStatCard(
    title: String,
    value: String,
    subtitle: String,
    gradient: Brush,
    icon: ImageVector
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(20.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.CenterStart)) {
                Text(text = title, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
                Text(text = value, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(text = subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .size(96.dp)
                    .align(Alignment.BottomEnd)
            )
        }
    }
}

@Composable
private fun StatPill(
    title: String,
    value: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier
            .heightIn(min = 110.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = container)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(content.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) { Icon(icon, null, tint = content) }
                Spacer(Modifier.width(10.dp))
                Text(text = title, color = content, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(8.dp))
            Text(text = value, color = content, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun QuickActionCard(
    icon: ImageVector,
    title: String,
    color: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    ElevatedCard(
        modifier = Modifier
            .width(120.dp)
            .height(92.dp)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) { Icon(icon, contentDescription = title, tint = color) }
            Spacer(Modifier.height(6.dp))
            Text(text = title, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun TransactionItem(
    title: String,
    amount: String,
    date: String,
    isExpense: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val tint = if (isExpense) Color(0xFFEF4444) else Color(0xFF22C55E)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Icon(if (isExpense) Icons.Filled.TrendingDown else Icons.Filled.TrendingUp, null, tint = tint) }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(text = date, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        Text(
            text = amount,
            color = if (isExpense) Color(0xFFB91C1C) else Color(0xFF166534),
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun BudgetCategoryItem(
    category: String,
    spent: Double,
    budget: Double,
    color: Color
) {
    val ratio = if (budget <= 0.0) 0f else (spent / budget).coerceAtMost(1.0).toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 700, easing = LinearEasing), label = "progress"
    )

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = category, fontWeight = FontWeight.Medium)
                Text(
                    text = "${spent.formatKsh()} / ${budget.formatKsh()}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = animatedProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            val percent = if (budget <= 0.0) 0 else ((spent / budget) * 100).toInt().coerceAtMost(100)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "$percent% used", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                AnimatedVisibility(visible = percent >= 90) {
                    AssistChip(onClick = { /* maybe navigate to budgets */ }, label = { Text("Nearing limit") }, leadingIcon = { Icon(Icons.Default.Warning, null) })
                }
            }
        }
    }
}

@Composable
private fun EmptyState(text: String, icon: ImageVector) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(8.dp))
        Text(text = text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

private fun getGreeting(): String {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good Morning!"
        in 12..16 -> "Good Afternoon!"
        else -> "Good Evening!"
    }
}

private fun Double.formatKsh(): String {
    // Keeps the familiar Ksh prefix while using locale-aware grouping
    val nf = NumberFormat.getNumberInstance(Locale("en", "KE"))
    return "Ksh ${nf.format(this)}"
}

private fun Double.formatSignedKsh(): String {
    val sign = if (this < 0) "-" else "+"
    val abs = kotlin.math.abs(this)
    val nf = NumberFormat.getNumberInstance(Locale("en", "KE"))
    return "$sign${"Ksh " + nf.format(abs)}"
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun dashboardScreenPreview() {
    dashboardScreen(rememberNavController())
}
