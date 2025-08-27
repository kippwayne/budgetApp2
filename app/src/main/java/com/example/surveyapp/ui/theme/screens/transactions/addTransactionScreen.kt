package com.example.surveyapp.ui.theme.screens.transactions

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.surveyapp.data.BudgetViewModel
import com.google.firebase.auth.FirebaseAuth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun addTransactionScreen(navController: NavController) {
    val viewModel: BudgetViewModel = viewModel()
    val context = LocalContext.current
    val currentUser = FirebaseAuth.getInstance().currentUser

    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("expense") }
    var typeExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        currentUser?.uid?.let { userId ->
            viewModel.fetchBudgets(userId, context)
        }
    }

    val hasBudgets = viewModel.budgets.isNotEmpty()
    val validAmount = amount.toDoubleOrNull()?.let { it > 0.0 } == true
    val canSubmit = validAmount && category.isNotBlank() && description.isNotBlank()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Add Transaction", fontWeight = MaterialTheme.typography.titleLarge.fontWeight) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Amount
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount") },
                        leadingIcon = { Text("Ksh") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = amount.isNotBlank() && !validAmount,
                        supportingText = {
                            if (amount.isNotBlank() && !validAmount) Text("Enter a valid amount > 0")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Type selector (Income/Expense) using ExposedDropdown
                    ExposedDropdownMenuBox(
                        expanded = typeExpanded,
                        onExpandedChange = { typeExpanded = !typeExpanded }
                    ) {
                        OutlinedTextField(
                            value = if (selectedType == "income") "Income" else "Expense",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = typeExpanded,
                            onDismissRequest = { typeExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Income") },
                                onClick = { selectedType = "income"; typeExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Expense") },
                                onClick = { selectedType = "expense"; typeExpanded = false }
                            )
                        }
                    }

                    // Category
                    if (selectedType == "expense" && hasBudgets) {
                        ExposedDropdownMenuBox(
                            expanded = categoryExpanded,
                            onExpandedChange = { categoryExpanded = !categoryExpanded }
                        ) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Category (Budget)") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false }
                            ) {
                                viewModel.budgets.forEach { b ->
                                    DropdownMenuItem(
                                        text = { Text(b.category) },
                                        onClick = {
                                            category = b.category
                                            categoryExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        if (viewModel.budgets.size > 1) {
                            Spacer(Modifier.height(4.dp))
                            Text("Quick picks", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(viewModel.budgets) { b ->
                                    AssistChip(onClick = { category = b.category }, label = { Text(b.category) })
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("Category") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Description
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Submit
                    Button(
                        onClick = {
                            if (canSubmit) {
                                currentUser?.uid?.let { userId ->
                                    viewModel.addTransaction(
                                        amount = amount.toDoubleOrNull() ?: 0.0,
                                        category = category,
                                        type = selectedType,
                                        description = description,
                                        userId = userId,
                                        context = context
                                    )
                                    navController.popBackStack()
                                }
                            }
                        },
                        enabled = canSubmit,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add Transaction") }
                }
            }
        }
    }
}
