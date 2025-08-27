package com.example.surveyapp.data

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController

import com.example.surveyapp.navigation.*
import com.google.android.gms.common.api.Api
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttp
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import java.io.InputStream

data class Transaction(
    val id: String = "",
    val amount: Double = 0.0,
    val category: String = "",
    val type: String = "", // "income" or "expense"
    val description: String = "",
    val date: String = "",
    val userId: String = ""
)

data class Budget(
    val id: String = "",
    val category: String = "",
    val budgetAmount: Double = 0.0,
    val userId: String = ""
)

class BudgetViewModel:ViewModel() {
    val cloudinaryUrl = "https://api.cloudinary.com/v1_1/dcfutbq4k/image/upload"
    val uploadPreset  = "app_images"
    fun addTransaction(amount: Double, category: String, type: String, description: String, userId: String, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val db = FirebaseFirestore.getInstance()
                val transactionData = hashMapOf(
                    "amount" to amount,
                    "category" to category,
                    "type" to type,
                    "description" to description,
                    "date" to System.currentTimeMillis().toString(),
                    "userId" to userId
                )
                db.collection("transactions").add(transactionData).await()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Transaction saved successfully", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Transaction not saved", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    private fun uploadToCloudinary(context: Context,uri: Uri):String{
        val contentResolver = context.contentResolver
        val inputStream: InputStream? = contentResolver.openInputStream(uri)
        val fileBytes = inputStream?.readBytes() ?: throw Exception("Image read failed")
        val requestBody = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file","image.jpg",
                RequestBody.create("Image/*".toMediaTypeOrNull(),fileBytes))
            .addFormDataPart("upload_preset",uploadPreset).build()
        val request = Request.Builder().url(cloudinaryUrl).post(requestBody).build()
        val response = OkHttpClient().newCall(request).execute()
        if(!response.isSuccessful) throw Exception("Upload failed")
        val responseBody = response.body?.string()
        val secureUrl = Regex("\"secure_url\":\"(.*?)\"")
            .find( responseBody ?: "")?.groupValues?.get(1)
        return secureUrl ?: throw Exception("Failed to get image URL")

    }
    private val _transactions = mutableStateListOf<Transaction>()
    val transactions: List<Transaction> = _transactions
    
    private val _budgets = mutableStateListOf<Budget>()
    val budgets: List<Budget> = _budgets
    
    val totalIncome: Double
        get() = _transactions.filter { it.type == "income" }.sumOf { it.amount }
    
    val totalExpenses: Double
        get() = _transactions.filter { it.type == "expense" }.sumOf { it.amount }
    
    val totalBalance: Double
        get() = totalIncome - totalExpenses

    fun fetchTransactions(userId: String, context: Context) {
        val db = FirebaseFirestore.getInstance()
        db.collection("transactions")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Toast.makeText(context, "Failed to load transactions", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                
                _transactions.clear()
                snapshots?.forEach { document ->
                    val transaction = document.toObject(Transaction::class.java).copy(id = document.id)
                    _transactions.add(transaction)
                }
            }
    }
    fun deleteTransaction(transactionId: String, context: Context) {
        val db = FirebaseFirestore.getInstance()
        db.collection("transactions").document(transactionId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(context, "Transaction deleted successfully", Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener {
                Toast.makeText(context, "Transaction not deleted", Toast.LENGTH_LONG).show()
            }
    }
    fun updateTransaction(transactionId: String,
                         amount: Double,
                         category: String,
                         type: String,
                         description: String,
                         context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updateTransaction = mapOf(
                    "amount" to amount,
                    "category" to category,
                    "type" to type,
                    "description" to description
                )
                val db = FirebaseFirestore.getInstance()
                db.collection("transactions").document(transactionId)
                    .update(updateTransaction).await()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Transaction updated successfully", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Update failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Navigation helper functions for dashboard quick actions
    fun navigateToAddTransaction(navController: NavController) {
        navController.navigate(ROUTE_ADD_TRANSACTION)
    }

    fun navigateToAnalytics(navController: NavController) {
        navController.navigate(ROUTE_ANALYTICS)
    }

    fun navigateToTransactions(navController: NavController) {
        navController.navigate(ROUTE_TRANSACTIONS)
    }

    fun navigateToProfile(navController: NavController) {
        navController.navigate(ROUTE_PROFILE)
    }

    // Budget management functions
    fun addBudget(category: String, budgetAmount: Double, userId: String, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val db = FirebaseFirestore.getInstance()
                val budgetData = hashMapOf(
                    "category" to category,
                    "budgetAmount" to budgetAmount,
                    "userId" to userId
                )
                db.collection("budgets").add(budgetData).await()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Budget created successfully", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Budget not created", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun fetchBudgets(userId: String, context: Context) {
        val db = FirebaseFirestore.getInstance()
        db.collection("budgets")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Toast.makeText(context, "Failed to load budgets", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                
                _budgets.clear()
                snapshots?.forEach { document ->
                    val budget = document.toObject(Budget::class.java).copy(id = document.id)
                    _budgets.add(budget)
                }
            }
    }

    fun getSpentAmount(category: String): Double {
        return _transactions.filter { it.category == category && it.type == "expense" }.sumOf { it.amount }
    }

    // Spending trends analysis functions
    fun getWeeklySpending(): List<Pair<String, Double>> {
        val calendar = java.util.Calendar.getInstance()
        val weeklyData = mutableListOf<Pair<String, Double>>()
        
        for (i in 6 downTo 0) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, -i)
            val dayStart = calendar.timeInMillis
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
            val dayEnd = calendar.timeInMillis
            
            val daySpending = _transactions.filter { transaction ->
                val transactionTime = transaction.date.toLongOrNull() ?: 0L
                transaction.type == "expense" && transactionTime in dayStart..dayEnd
            }.sumOf { it.amount }
            
            val dayName = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
                .format(java.util.Date(dayStart))
            weeklyData.add(dayName to daySpending)
            
            calendar.add(java.util.Calendar.DAY_OF_YEAR, i)
        }
        return weeklyData
    }

    fun getMonthlySpending(): List<Pair<String, Double>> {
        val calendar = java.util.Calendar.getInstance()
        val monthlyData = mutableListOf<Pair<String, Double>>()
        
        for (i in 5 downTo 0) {
            calendar.add(java.util.Calendar.MONTH, -i)
            calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
            val monthStart = calendar.timeInMillis
            calendar.add(java.util.Calendar.MONTH, 1)
            val monthEnd = calendar.timeInMillis
            
            val monthSpending = _transactions.filter { transaction ->
                val transactionTime = transaction.date.toLongOrNull() ?: 0L
                transaction.type == "expense" && transactionTime in monthStart..monthEnd
            }.sumOf { it.amount }
            
            val monthName = java.text.SimpleDateFormat("MMM", java.util.Locale.getDefault())
                .format(java.util.Date(monthStart))
            monthlyData.add(monthName to monthSpending)
            
            calendar.add(java.util.Calendar.MONTH, i)
        }
        return monthlyData
    }

    fun getCategorySpending(): List<Pair<String, Double>> {
        return _transactions
            .filter { it.type == "expense" }
            .groupBy { it.category }
            .mapValues { (_, transactions) -> transactions.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }
            .take(5)
    }

    fun exportToPDF(context: Context, year: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pdfDocument = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
                var page = pdfDocument.startPage(pageInfo)
                var canvas = page.canvas
                
                val paint = Paint().apply {
                    textSize = 16f
                    color = android.graphics.Color.BLACK
                }
                val titlePaint = Paint().apply {
                    textSize = 24f
                    color = android.graphics.Color.BLACK
                    isFakeBoldText = true
                }
                
                var yPosition = 50f
                
                // Title
                canvas.drawText("Financial Report - $year", 50f, yPosition, titlePaint)
                yPosition += 40f
                
                // Date range
                val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                canvas.drawText("Generated on: ${dateFormat.format(java.util.Date())}", 50f, yPosition, paint)
                yPosition += 40f
                
                // Summary
                canvas.drawText("FINANCIAL SUMMARY", 50f, yPosition, titlePaint)
                yPosition += 30f
                
                val yearTransactions = _transactions.filter { transaction ->
                    val transactionDate = java.util.Date(transaction.date.toLongOrNull() ?: 0L)
                    val calendar = java.util.Calendar.getInstance()
                    calendar.time = transactionDate
                    calendar.get(java.util.Calendar.YEAR) == year
                }
                
                val yearIncome = yearTransactions.filter { it.type == "income" }.sumOf { it.amount }
                val yearExpenses = yearTransactions.filter { it.type == "expense" }.sumOf { it.amount }
                val yearBalance = yearIncome - yearExpenses
                
                canvas.drawText("Total Income: Ksh ${String.format("%.2f", yearIncome)}", 50f, yPosition, paint)
                yPosition += 25f
                canvas.drawText("Total Expenses: Ksh ${String.format("%.2f", yearExpenses)}", 50f, yPosition, paint)
                yPosition += 25f
                canvas.drawText("Net Balance: Ksh ${String.format("%.2f", yearBalance)}", 50f, yPosition, paint)
                yPosition += 40f
                
                // Category breakdown
                canvas.drawText("EXPENSE BREAKDOWN BY CATEGORY", 50f, yPosition, titlePaint)
                yPosition += 30f
                
                val categoryTotals = yearTransactions
                    .filter { it.type == "expense" }
                    .groupBy { it.category }
                    .mapValues { (_, transactions) -> transactions.sumOf { it.amount } }
                    .toList()
                    .sortedByDescending { it.second }
                
                categoryTotals.forEach { (category, amount) ->
                    canvas.drawText("$category: Ksh ${String.format("%.2f", amount)}", 50f, yPosition, paint)
                    yPosition += 25f
                }
                
                yPosition += 20f
                
                // Transaction details
                canvas.drawText("TRANSACTION DETAILS", 50f, yPosition, titlePaint)
                yPosition += 30f
                
                canvas.drawText("Date\t\tDescription\t\tCategory\t\tAmount", 50f, yPosition, paint)
                yPosition += 25f
                
                yearTransactions.sortedByDescending { it.date.toLongOrNull() ?: 0L }.forEach { transaction ->
                    if (yPosition > 800) {
                        pdfDocument.finishPage(page)
                        page = pdfDocument.startPage(pageInfo)
                        canvas = page.canvas
                        yPosition = 50f
                    }
                    
                    val date = java.text.SimpleDateFormat("dd/MM/yy", java.util.Locale.getDefault())
                        .format(java.util.Date(transaction.date.toLongOrNull() ?: 0L))
                    val amount = if (transaction.type == "expense") "-Ksh ${String.format("%.2f", transaction.amount)}" 
                                else "+Ksh ${String.format("%.2f", transaction.amount)}"
                    
                    canvas.drawText("$date\t${transaction.description.take(15)}\t${transaction.category.take(10)}\t$amount", 
                                  50f, yPosition, paint)
                    yPosition += 20f
                }
                
                pdfDocument.finishPage(page)
                
                // Save PDF to app's internal storage
                val fileName = "Budget_Report_$year.pdf"
                val file = File(context.getExternalFilesDir(null), fileName)
                
                val fileOutputStream = FileOutputStream(file)
                pdfDocument.writeTo(fileOutputStream)
                pdfDocument.close()
                fileOutputStream.close()
                
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "PDF exported: $fileName", Toast.LENGTH_SHORT).show()
                    
                    // Open the PDF automatically
                    try {
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/pdf")
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                        }
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "PDF saved but couldn't open. Please check your file manager.", Toast.LENGTH_LONG).show()
                    }
                }
                
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}