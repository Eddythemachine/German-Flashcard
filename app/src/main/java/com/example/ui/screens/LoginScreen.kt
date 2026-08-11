package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.AppDatabase
import com.example.data.repository.FirebaseAuthManager
import com.example.data.repository.FirebaseConfig
import com.example.data.repository.FirestoreSyncManager
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun LoginScreen(
    authManager: FirebaseAuthManager,
    onLoginSuccess: (firstName: String) -> Unit,
    onContinueAsGuest: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Google / Quick Sign In, 1 = Email / Password
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isRegisterMode by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var showMigrationDialog by remember { mutableStateOf(false) }
    var pendingFirstName by remember { mutableStateOf("Learner") }
    var pendingUid by remember { mutableStateOf("") }

    val prefs = remember { context.getSharedPreferences("app_settings_prefs", Context.MODE_PRIVATE) }
    val db = remember { AppDatabase.getDatabase(context) }
    val syncManager = remember { FirestoreSyncManager(context, db.deckDao(), db.flashcardDao(), authManager) }

    suspend fun handlePostLogin(userUid: String, userDisplayName: String?) {
        val fullName = userDisplayName ?: authManager.getUserDisplayName() ?: "Learner"
        val firstName = fullName.split(" ").firstOrNull() ?: "Learner"
        pendingFirstName = firstName
        pendingUid = userUid

        if (userUid != "not_signed_in") {
            try {
                val firestore = FirebaseConfig.db
                if (firestore != null) {
                    val prefDoc = firestore.collection("users").document(userUid)
                        .collection("settings").document("preferences")
                        .get().await()

                    val theme = prefDoc.getString("theme")
                    if (!theme.isNullOrEmpty()) {
                        prefs.edit().putString("deutschcards_theme", theme).apply()
                    }
                }
            } catch (e: Exception) {
                // Ignore offline fetch error
            }
        }

        val hasPromptedMigration = prefs.getBoolean("has_prompted_migration", false)
        val localDecks = db.deckDao().getAllUserDecksOnce()

        if (!hasPromptedMigration && localDecks.isNotEmpty()) {
            showMigrationDialog = true
        } else {
            syncManager.syncCloudToLocal()
            Toast.makeText(context, "Welcome, $firstName! 🇩🇪", Toast.LENGTH_SHORT).show()
            onLoginSuccess(firstName)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F2D))
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP SECTION
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                Text(
                    text = "DeutschCards",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFA855F7), // purple accent
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Dein Deutsch-Trainer 🇩🇪",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // MIDDLE SECTION: Auth Options Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1E3F), RoundedCornerShape(24.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Tab Selection (Google vs Email)
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = Color(0xFFA855F7),
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = Color(0xFFA855F7)
                        )
                    },
                    divider = { HorizontalDivider(color = Color.White.copy(alpha = 0.1f)) }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0; authError = null },
                        text = {
                            Text(
                                "Google Sign-In",
                                color = if (selectedTab == 0) Color.White else Color.White.copy(alpha = 0.5f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1; authError = null },
                        text = {
                            Text(
                                "Email & Password",
                                color = if (selectedTab == 1) Color.White else Color.White.copy(alpha = 0.5f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (selectedTab == 0) {
                    // GOOGLE SIGN IN TAB
                    Surface(
                        onClick = {
                            if (!isLoading) {
                                isLoading = true
                                authError = null
                                coroutineScope.launch {
                                    try {
                                        val user = authManager.signInWithGoogle(context)
                                        val uid = user?.uid ?: authManager.getUserId()
                                        handlePostLogin(uid, user?.displayName)
                                    } catch (e: Exception) {
                                        authError = "Google Sign-In Error: ${e.localizedMessage}"
                                        Toast.makeText(context, authError, Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(CircleShape)
                            .border(1.dp, Color(0xFFE2E8F0), CircleShape),
                        color = Color.White,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color(0xFF7C3AED),
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Signing in...",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF1E293B)
                                )
                            } else {
                                GoogleGIcon(modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Continue with Google",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Your progress syncs safely across all devices",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                } else {
                    // EMAIL & PASSWORD TAB
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isRegisterMode) "Create New Account" else "Sign In to Account",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it; authError = null },
                            label = { Text("Email Address", color = Color.White.copy(0.7f)) },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFFA855F7)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFA855F7),
                                unfocusedBorderColor = Color.White.copy(0.3f),
                                focusedLabelColor = Color(0xFFA855F7)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; authError = null },
                            label = { Text("Password", color = Color.White.copy(0.7f)) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFA855F7)) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle Password Visibility",
                                        tint = Color.White.copy(0.6f)
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFA855F7),
                                unfocusedBorderColor = Color.White.copy(0.3f),
                                focusedLabelColor = Color(0xFFA855F7)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        authError?.let { err ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = err,
                                color = Color(0xFFEF4444),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                if (emailInput.isBlank() || passwordInput.length < 6) {
                                    authError = "Please enter valid email & password (6+ chars)"
                                    return@Button
                                }
                                isLoading = true
                                authError = null
                                coroutineScope.launch {
                                    try {
                                        val user = if (isRegisterMode) {
                                            authManager.createUserWithEmail(emailInput.trim(), passwordInput)
                                        } else {
                                            authManager.signInWithEmail(emailInput.trim(), passwordInput)
                                        }
                                        val uid = user?.uid ?: authManager.getUserId()
                                        handlePostLogin(uid, user?.displayName ?: emailInput.substringBefore("@"))
                                    } catch (e: Exception) {
                                        authError = e.localizedMessage ?: "Authentication failed"
                                    } finally {
                                        isLoading = false
                                    }
                                }
                            },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFA855F7)
                            )
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (isRegisterMode) "Register Account" else "Sign In",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isRegisterMode) "Already have an account?" else "Need an account?",
                                fontSize = 12.sp,
                                color = Color.White.copy(0.6f)
                            )
                            TextButton(onClick = {
                                isRegisterMode = !isRegisterMode
                                authError = null
                            }) {
                                Text(
                                    text = if (isRegisterMode) "Sign In" else "Create Account",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFA855F7)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Guest Mode Option
            TextButton(
                onClick = {
                    coroutineScope.launch {
                        authManager.signInAnonymously()
                        onContinueAsGuest()
                    }
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Continue as Guest",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BOTTOM FOOTER
            Text(
                text = "By continuing, you agree to the Terms of Service & Privacy Policy",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.35f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (showMigrationDialog) {
            AlertDialog(
                onDismissRequest = {
                    showMigrationDialog = false
                    prefs.edit().putBoolean("has_prompted_migration", true).apply()
                    coroutineScope.launch {
                        syncManager.syncCloudToLocal()
                        Toast.makeText(context, "Welcome, $pendingFirstName! 🇩🇪", Toast.LENGTH_SHORT).show()
                        onLoginSuccess(pendingFirstName)
                    }
                },
                title = { Text("Import Local Data?", fontWeight = FontWeight.Bold) },
                text = { Text("Import existing local flashcards and learning progress into your account?") },
                confirmButton = {
                    Button(
                        onClick = {
                            showMigrationDialog = false
                            prefs.edit().putBoolean("has_prompted_migration", true).apply()
                            coroutineScope.launch {
                                syncManager.syncLocalToCloud()
                                syncManager.syncCloudToLocal()
                                Toast.makeText(context, "Data imported! Welcome, $pendingFirstName! 🇩🇪", Toast.LENGTH_SHORT).show()
                                onLoginSuccess(pendingFirstName)
                            }
                        }
                    ) {
                        Text("Import")
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = {
                            showMigrationDialog = false
                            prefs.edit().putBoolean("has_prompted_migration", true).apply()
                            coroutineScope.launch {
                                syncManager.syncCloudToLocal()
                                Toast.makeText(context, "Welcome, $pendingFirstName! 🇩🇪", Toast.LENGTH_SHORT).show()
                                onLoginSuccess(pendingFirstName)
                            }
                        }
                    ) {
                        Text("Skip")
                    }
                }
            )
        }
    }
}

@Composable
fun GoogleGIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = w / 2f

        // Red Arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 180f,
            sweepAngle = 100f,
            useCenter = true,
            size = size
        )
        // Blue Arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = 280f,
            sweepAngle = 100f,
            useCenter = true,
            size = size
        )
        // Green Arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 20f,
            sweepAngle = 100f,
            useCenter = true,
            size = size
        )
        // Yellow Arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 120f,
            sweepAngle = 60f,
            useCenter = true,
            size = size
        )

        // Center cutout
        drawCircle(
            color = Color.White,
            radius = radius * 0.58f,
            center = Offset(cx, cy)
        )

        // Blue crossbar
        drawRect(
            color = Color(0xFF4285F4),
            topLeft = Offset(cx, cy - (h * 0.11f)),
            size = Size(w * 0.48f, h * 0.22f)
        )
    }
}
