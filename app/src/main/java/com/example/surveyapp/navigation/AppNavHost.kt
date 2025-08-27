package com.example.surveyapp.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.surveyapp.ui.theme.screens.dashboard.dashboardScreen
import com.example.surveyapp.ui.theme.screens.login.loginScreen
import com.example.surveyapp.ui.theme.screens.register.registerScreen
import com.example.surveyapp.ui.theme.screens.transactions.transactionsScreen
import com.example.surveyapp.ui.theme.screens.transactions.addTransactionScreen
import com.example.surveyapp.ui.theme.screens.analytics.analyticsScreen
import com.example.surveyapp.ui.theme.screens.profile.profileScreen
import com.example.surveyapp.ui.theme.screens.budget.budgetScreen

@Composable
fun AppNavHost(navController: NavHostController= rememberNavController(),startDestination:String= ROUTE_LOGIN){
    NavHost(navController = navController, startDestination = startDestination){
        composable(ROUTE_REGISTER) { registerScreen(navController) }
        composable(ROUTE_LOGIN) { loginScreen(navController) }
        composable(ROUTE_DASHBOARD) { dashboardScreen(navController) }
        composable(ROUTE_TRANSACTIONS) { transactionsScreen(navController) }
        composable(ROUTE_ADD_TRANSACTION) { addTransactionScreen(navController) }
        composable(ROUTE_ANALYTICS) { analyticsScreen(navController) }
        composable(ROUTE_PROFILE) { profileScreen(navController) }
        composable(ROUTE_BUDGET) { budgetScreen(navController) }
    }
}


