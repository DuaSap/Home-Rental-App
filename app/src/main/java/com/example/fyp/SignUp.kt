package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.auth.api.signin.*
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions


class SignUp : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    private val RC_SIGN_IN = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        auth = FirebaseAuth.getInstance()
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken("765159134350-61m725pv59u254ekovnstdr8s7unq2cc.apps.googleusercontent.com")
            .requestEmail()
            .build()

        googleSignInClient = GoogleSignIn.getClient(this, gso)

        val googleSignup = findViewById<ImageView>(R.id.googleSignup)

        val name = findViewById<EditText>(R.id.nameInput)
        val email = findViewById<EditText>(R.id.emailInput)
        val phoneNo = findViewById<EditText>(R.id.phoneInput)
        val password = findViewById<EditText>(R.id.passwordInput)
        val confirmPassword = findViewById<EditText>(R.id.confirmPasswordInput)

        val signupButton = findViewById<Button>(R.id.signupButton)
        val loginText = findViewById<TextView>(R.id.loginText)

        signupButton.setOnClickListener {

            val nameValue = name.text.toString().trim()
            val emailValue = email.text.toString().trim()
            val passValue = password.text.toString().trim()
            val phoneNo = phoneNo.text.toString().trim()
            val confirmValue = confirmPassword.text.toString().trim()

            if (nameValue.isEmpty() || emailValue.isEmpty() || passValue.isEmpty() || confirmValue.isEmpty()) {
                toast("Please fill all fields")
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) {
                toast("Invalid email")
                return@setOnClickListener
            }

            if (passValue.length < 6) {
                toast("Password must be at least 6 characters")
                return@setOnClickListener
            }

            if (passValue != confirmValue) {
                toast("Passwords do not match")
                return@setOnClickListener
            }

            signupButton.isEnabled = false
            signupButton.text = "Creating..."

            auth.createUserWithEmailAndPassword(emailValue, passValue)
                .addOnCompleteListener { task ->

                    signupButton.isEnabled = true
                    signupButton.text = "Sign Up"

                    if (task.isSuccessful) {

                        val uid = auth.currentUser!!.uid

                        toast("Account created!")

                        val intent = Intent(this, Role::class.java)
                        intent.putExtra("uid", uid)
                        intent.putExtra("email", emailValue)
                        intent.putExtra("name", nameValue)
                        intent.putExtra("password", passValue)
                        intent.putExtra("phoneNumber", phoneNo)
                        startActivity(intent)
                        finish()

                    } else {
                        toast(task.exception?.message ?: "Sign up failed")
                    }
                }
        }

        loginText.setOnClickListener {
            startActivity(Intent(this, Login::class.java))
        }

        googleSignup.setOnClickListener {
            val signInIntent = googleSignInClient.signInIntent
            startActivityForResult(signInIntent, RC_SIGN_IN)
        }
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == RC_SIGN_IN) {

            val task = GoogleSignIn.getSignedInAccountFromIntent(data)

            try {
                val account = task.getResult(ApiException::class.java)
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: Exception) {
                toast("Google sign in failed")
            }
        }
    }


    private fun firebaseAuthWithGoogle(idToken: String) {

        val credential = GoogleAuthProvider.getCredential(idToken, null)

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->

                if (task.isSuccessful) {

                    val user = auth.currentUser
                    val uid = user!!.uid
                    val email = user.email ?: ""
                    val name = user.displayName ?: ""

                    toast("Google Sign Up Success")

                    val intent = Intent(this, Role::class.java)
                    intent.putExtra("uid", uid)
                    intent.putExtra("email", email)
                    intent.putExtra("name", name)
                    startActivity(intent)
                    finish()

                } else {
                    toast("Firebase auth failed")
                }
            }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}