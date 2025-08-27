package com.example.surveyapp.data

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import com.example.surveyapp.models.UserModel
import com.example.surveyapp.navigation.ROUTE_DASHBOARD
import com.example.surveyapp.navigation.ROUTE_LOGIN
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AuthViewModel:ViewModel() {
    private val auth: FirebaseAuth=FirebaseAuth.getInstance()
    fun signup(username:String,full_name:String,email:String,password:String,confirmpassword:String,navController:NavController,context:Context){
        if (username.isBlank() || full_name.isBlank() || email.isBlank() || password.isBlank() || confirmpassword.isBlank()) {
            Toast.makeText(context, "Please fill all the fields",Toast.LENGTH_LONG).show()
            return
        }
        if (password != confirmpassword){
            Toast.makeText(context,"password do not match",Toast.LENGTH_LONG).show()
            return
        }
        auth.createUserWithEmailAndPassword(email,password).addOnCompleteListener{
                task ->
            if (task.isSuccessful) {
                val userId = auth.currentUser?.uid ?: ""
                val user = UserModel(username = username,full_name = full_name, email = email, userId = userId)

                saveUserToDatabase(user, navController, context)
            }else{
                Toast.makeText(context,task.exception?.message ?:
                "Registration failed",Toast.LENGTH_LONG).show()
            }

        }
    }
    private fun saveUserToDatabase(user:UserModel, navcontroller: NavController,context: Context){
        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(user.userId)
            .set(user)
            .addOnSuccessListener {
                Toast.makeText(context,"User Registered Successfully",
                    Toast.LENGTH_LONG).show()
                navcontroller.navigate(ROUTE_LOGIN){
                    popUpTo(0)
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(context,exception.message?:"Failed to save user",
                    Toast.LENGTH_LONG).show()
            }
    }
    fun login(email: String,password: String,navController: NavController,context: Context){
        if (email.isBlank() || password.isBlank()){
            Toast.makeText(context,"Email and password required",Toast.LENGTH_LONG).show()
            return
        }
        auth.signInWithEmailAndPassword(email,password).addOnCompleteListener{
                task ->
            if (task.isSuccessful){
                Toast.makeText(context,"Login successful",Toast.LENGTH_LONG).show()
                navController.navigate(ROUTE_DASHBOARD) {
                    popUpTo(0)
                }
            }else{
                Toast.makeText(context,task.exception?.message ?:"Login failed",
                    Toast.LENGTH_LONG).show()

            }
        }
    }
}