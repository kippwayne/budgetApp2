package com.example.surveyapp.ui.theme.screens.analytics

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.example.surveyapp.data.BudgetViewModel
import com.example.surveyapp.navigation.BottomNavigationBar
import com.google.firebase.auth.FirebaseAuth
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun analyticsScreen(navController: NavController) {
    val context = LocalContext.current
    val budgetViewModel: BudgetViewModel = viewModel()
    val currentUser = FirebaseAuth.getInstance().currentUser

    var selectedPeriod by remember { mutableStateOf("Weekly") }
    val periods = listOf("Weekly", "Monthly", "Categories")

    LaunchedEffect(currentUser) {
        runCatching {
            currentUser?.uid?.let { userId ->
                budgetViewModel.fetchTransactions(userId, context)
            }
        }
    }

    val transactions = budgetViewModel.transactions
    val totalIncome = transactions.filter { it.type == "income" }.sumOf { it.amount }
    val totalExpenses = transactions.filter { it.type == "expense" }.sumOf { it.amount }
    val balance = totalIncome - totalExpenses

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text("Analytics", fontWeight = FontWeight.SemiBold) })
        },
        bottomBar = { BottomNavigationBar(navController) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary card
            item {
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Financial Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            FilledTonalButton(
                                onClick = { budgetViewModel.exportToPDF(context) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export", fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SummaryPill(
                                title = "Income",
                                value = totalIncome.formatKsh(),
                                container = Color(0xFFDCFCE7),
                                content = Color(0xFF166534),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryPill(
                                title = "Expenses",
                                value = totalExpenses.formatKsh(),
                                container = Color(0xFFFEE2E2),
                                content = Color(0xFF991B1B),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryPill(
                                title = "Balance",
                                value = balance.formatSignedKsh(),
                                container = Color(0xFFE0E7FF),
                                content = Color(0xFF1E3A8A),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Trends card
            item {
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Spending Trends", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(periods) { period ->
                                FilterChip(
                                    selected = selectedPeriod == period,
                                    onClick = { selectedPeriod = period },
                                    label = { Text(period) }
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))

                        when (selectedPeriod) {
                            "Weekly" -> {
                                val weekly = budgetViewModel.getWeeklySpending()
                                if (weekly.isNotEmpty()) {
                                    BarChart(
                                        data = weekly,
                                        height = 220.dp,
                                        barColor = MaterialTheme.colorScheme.primary
                                    )
                                } else EmptyState("No weekly data available")
                            }
                            "Monthly" -> {
                                val monthly = budgetViewModel.getMonthlySpending()
                                if (monthly.isNotEmpty()) {
                                    BarChart(
                                        data = monthly,
                                        height = 220.dp,
                                        barColor = MaterialTheme.colorScheme.tertiary
                                    )
                                } else EmptyState("No monthly data available")
                            }
                            else -> {
                                val cat = budgetViewModel.getCategorySpending()
                                if (cat.isNotEmpty()) {
                                    DonutChart(data = cat, size = 220.dp)
                                    Spacer(Modifier.height(10.dp))
                                    LegendList(cat)
                                } else EmptyState("No category data available")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryPill(
    title: String,
    value: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.heightIn(min = 90.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = container),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(title, color = content, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, color = content, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun BarChart(
    data: List<Pair<String, Double>>,
    height: Dp,
    barColor: Color,
    gridLines: Int = 4
) {
    val maxValue = (data.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(700, easing = LinearEasing),
        label = "barchart"
    )

    // ✅ Grab theme colors OUTSIDE Canvas/draw scope
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = 8.dp)
        ) {
            val w = size.width
            val h = size.height
            val bottomPad = 22f
            val topPad = 12f
            val leftPad = 10f

            // Grid lines
            val step = (h - topPad - bottomPad) / gridLines
            repeat(gridLines + 1) { i ->
                val y = h - bottomPad - (i * step)
                drawLine(
                    color = outlineColor,
                    start = Offset(leftPad, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }

            val barCount = data.size
            val slot = (w - leftPad) / barCount
            val barW = slot * 0.55f
            data.forEachIndexed { index, (_, value) ->
                val ratio = (value / maxValue).toFloat() * animProgress
                val barH = (h - topPad - bottomPad) * ratio
                val x = leftPad + index * slot + (slot - barW) / 2
                val y = h - bottomPad - barH
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, y),
                    size = androidx.compose.ui.geometry.Size(barW, barH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        // Labels below bars
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            data.forEach { (label, value) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, fontSize = 12.sp)
                    Text(value.toFloat().formatShortMoney(), fontSize = 10.sp, color = labelColor)
                }
            }
        }
    }
}

@Composable
fun DonutChart(
    data: List<Pair<String, Double>>,
    size: Dp,
    stroke: Dp = 22.dp
) {
    val total = data.sumOf { it.second }.takeIf { it > 0 } ?: 1.0
    val colors = remember {
        listOf(
            Color(0xFF6366F1), // indigo
            Color(0xFF22C55E), // green
            Color(0xFFF59E0B), // amber
            Color(0xFFEF4444), // red
            Color(0xFF8B5CF6)  // violet
        )
    }
    val anim by animateFloatAsState(targetValue = 1f, animationSpec = tween(800), label = "donut")

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val sweepStart = -90f
            var current = sweepStart
            val strokePx = stroke.toPx()
            data.forEachIndexed { i, (_, amount) ->
                val sweep = ((amount / total) * 360f * anim).toFloat()
                drawArc(
                    color = colors[i % colors.size],
                    startAngle = current,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                current += sweep
            }
        }
        // Center label
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(total.formatKsh(), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun LegendList(data: List<Pair<String, Double>>) {
    val colors = listOf(
        Color(0xFF6366F1), Color(0xFF22C55E), Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFF8B5CF6)
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        data.forEachIndexed { i, (label, amount) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(colors[i % colors.size])
                )
                Spacer(Modifier.width(10.dp))
                Text(label, modifier = Modifier.weight(1f))
                Text(amount.formatKsh(), fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun Double.formatKsh(): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "KE"))
    return "Ksh ${nf.format(this)}"
}

private fun Double.formatSignedKsh(): String {
    val sign = if (this < 0) "-" else "+"
    val nf = NumberFormat.getNumberInstance(Locale("en", "KE"))
    return "$sign" + "Ksh " + nf.format(abs(this))
}


private fun Float.formatShortMoney(): String {
    val v = this
    return when {
        v >= 1_000_000f -> String.format("%.1fm", v / 1_000_000f)
        v >= 1_000f -> String.format("%.1fk", v / 1_000f)
        else -> String.format("%.0f", v)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AnalyticsPreview() {
    analyticsScreen(rememberNavController())
}
