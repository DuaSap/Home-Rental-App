package com.example.fyp

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

class Login : AppCompatActivity() {

	private lateinit var auth: FirebaseAuth
	private lateinit var db: FirebaseFirestore
	private lateinit var googleSignInClient: GoogleSignInClient

	private val RC_SIGN_IN = 1001

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContentView(R.layout.activity_login)

		auth = FirebaseAuth.getInstance()
		db = FirebaseFirestore.getInstance()

		val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
			.requestIdToken(getString(R.string.default_web_client_id))
			.requestEmail()
			.build()

		googleSignInClient = GoogleSignIn.getClient(this, gso)

		val emailInput = findViewById<EditText>(R.id.emailInput)
		val passwordInput = findViewById<EditText>(R.id.passwordInput)
		val loginBtn = findViewById<Button>(R.id.loginButton)
		val signUpText = findViewById<TextView>(R.id.signUpText)
		val googleLogin = findViewById<ImageView>(R.id.googleLogin)

		loginBtn.setOnClickListener {
			val email = emailInput.text.toString().trim()
			val password = passwordInput.text.toString().trim()

			if (email.isEmpty() || password.isEmpty()) {
				toast("Please enter all the required information.")
				return@setOnClickListener
			}

			if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
				toast("Invalid email")
				return@setOnClickListener
			}

			loginBtn.isEnabled = false
			loginBtn.text = "Login..."

			auth.signInWithEmailAndPassword(email, password)
				.addOnCompleteListener { task ->
					if (task.isSuccessful) {
						checkUserRole(auth.currentUser!!.uid)
					} else {
						resetButton()
						toast(task.exception?.message ?: "Login failed")
					}
				}
		}

		// Login bằng Google
		googleLogin.setOnClickListener {
			signInWithGoogle()
		}

		signUpText.setOnClickListener {
			startActivity(Intent(this, SignUp::class.java))
		}
	}

	override fun onStart() {
		super.onStart()
		val currentUser = auth.currentUser
		if (currentUser != null) {
			checkUserRole(currentUser.uid)
		}
	}

	private fun signInWithGoogle() {
		val signInIntent = googleSignInClient.signInIntent
		startActivityForResult(signInIntent, RC_SIGN_IN)
	}

	override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
		super.onActivityResult(requestCode, resultCode, data)
		if (requestCode == RC_SIGN_IN) {
			try {
				val account = GoogleSignIn.getSignedInAccountFromIntent(data).result
				firebaseAuthWithGoogle(account.idToken!!)
			} catch (e: ApiException) {
				toast("Google sign in failed")
			}
		}
	}

	private fun firebaseAuthWithGoogle(idToken: String) {
		val credential = GoogleAuthProvider.getCredential(idToken, null)
		auth.signInWithCredential(credential)
			.addOnCompleteListener(this) { task ->
				if (task.isSuccessful) {
					checkUserRole(auth.currentUser!!.uid)
				} else {
					toast("Google Authentication failed")
				}
			}
	}

	private fun checkUserRole(uid: String) {
		db.collection("users").document(uid)
			.get()
			.addOnSuccessListener { doc ->
				if (!doc.exists()) {
					val intent = Intent(this, Role::class.java)
					intent.putExtra("name", auth.currentUser?.displayName ?: "")
					startActivity(intent)
					finish()
					return@addOnSuccessListener
				}

				val role = doc.getString("role")

				when (role) {
					"owner" -> {
						startActivity(Intent(this, OwnerHomeScreen::class.java))
						finish()
					}
					"tenant" -> {
						checkTenantContract(uid)
					}
					else -> {
						toast("Invalid role")
						finish()
					}
				}
			}
			.addOnFailureListener {
				toast("Invalid user data")
			}
	}

	private fun checkTenantContract(uid: String) {
		db.collection("contracts")
			.whereEqualTo("tenantId", uid)
			.whereEqualTo("status", "active")
			.get()
			.addOnSuccessListener { result ->
				if (result.isEmpty.not()) {
					startActivity(Intent(this, TenantHomeScreen::class.java))
				} else {
					startActivity(Intent(this, TenantRequest::class.java))
				}
				finish()
			}
			.addOnFailureListener {
				toast("Invalid contract")
				finish()
			}
	}

	private fun resetButton() {
		val loginBtn = findViewById<Button>(R.id.loginButton)
		loginBtn.isEnabled = true
		loginBtn.text = "Login"
	}

	private fun toast(msg: String) {
		Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
	}
}