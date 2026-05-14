package com.example.kaushalyakarnataka

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.kaushalyakarnataka.ui.theme.KaushalyaTheme
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

// --- CONSTANTS ---
const val DB_URL = "https://kaushalyakarnataka-65ec6-default-rtdb.asia-southeast1.firebasedatabase.app"

// --- DATA MODEL ---
data class Worker(
    val name: String = "",
    val role: String = "",
    val rating: Any = (35..50).random().let { "${it / 10.0}" },
    val price: String = "300",
    val phone: String = "9845012345",
    val location: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KaushalyaTheme {
                val navController = rememberNavController()
                var hiredWorkerName by remember { mutableStateOf("") }

                NavHost(navController = navController, startDestination = "welcome") {
                    composable("welcome") { WelcomeScreen { navController.navigate("login") } }
                    composable("login") {
                        LoginScreen { name, role, city ->
                            saveWorkerToFirebase(name, role, city)
                            navController.navigate("home")
                        }
                    }
                    composable("home") {
                        HomeScreen(navController) { name ->
                            hiredWorkerName = name
                            navController.navigate("success")
                        }
                    }
                    composable("success") {
                        SuccessScreen(hiredWorkerName) {
                            navController.navigate("home") { popUpTo("home") { inclusive = true } }
                        }
                    }
                }
            }
        }
    }
}

// --- FIREBASE SAVE FUNCTION ---
fun saveWorkerToFirebase(name: String, role: String, city: String) {
    val database = FirebaseDatabase.getInstance(DB_URL).getReference("workers")
    val workerId = database.push().key ?: return
    // Using named arguments so 'rating' uses its random default value
    val newWorker = Worker(name = name, role = role, location = city)
    database.child(workerId).setValue(newWorker)
}


// --- 1. WELCOME SCREEN ---
@Composable
fun WelcomeScreen(onNext: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF121212)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Namma", color = Color.Gray, fontSize = 18.sp)
            Text("Kaushalya Karnataka", color = Color(0xFFA8C7FA), fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(40.dp))
            Button(onClick = onNext, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA8C7FA))) {
                Text("Get Started", color = Color.Black)
            }
        }
    }
}

// --- 2. LOGIN SCREEN ---
@Composable
fun LoginScreen(onLoginSuccess: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF121212)) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Worker Registration", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role (e.g. Plumber)") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(30.dp))
            Button(
                onClick = { if(name.isNotEmpty()) onLoginSuccess(name, role, city) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA8C7FA))
            ) {
                Text("Join & Explore", color = Color.Black)
            }
        }
    }
}

// --- 3. HOME SCREEN ---
@Composable
fun HomeScreen(navController: NavController, onHire: (String) -> Unit) {
    val context = LocalContext.current
    val categories = listOf("All", "Electrician", "Plumber", "Carpenter", "Painting", "Tailor")
    var selectedCategory by remember { mutableStateOf("All") }
    val workerList = remember { mutableStateListOf<Worker>() }

    // FETCH FROM FIREBASE (SINGAPORE URL)
    LaunchedEffect(Unit) {
        val ref = FirebaseDatabase.getInstance(DB_URL).getReference("workers")
        ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                workerList.clear()
                for (child in snapshot.children) {
                    val worker = child.getValue(Worker::class.java)
                    if (worker != null) workerList.add(worker)
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    val filtered = if (selectedCategory == "All") workerList else workerList.filter { it.role.equals(selectedCategory, ignoreCase = true) }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF121212)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Skill Marketplace", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(labelColor = Color.White, selectedLabelColor = Color.Black)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered) { worker ->
                    WorkerCard(worker, context, onHire)
                }
            }
        }
    }
}

// --- 4. WORKER CARD ---
@Composable
fun WorkerCard(worker: Worker, context: Context, onHire: (String) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF252729))) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(worker.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(worker.role, color = Color(0xFFA8C7FA))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color.Yellow, modifier = Modifier.size(16.dp))
                    Text(" ${worker.rating.toString()}", color = Color.White)
                }
            }

            // Map Icon
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(worker.location, color = Color.Gray, fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL).apply { data = Uri.parse("tel:${worker.phone}") }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Call")
                }
                Button(
                    onClick = { onHire(worker.name) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA8C7FA))
                ) {
                    Text("Hire Me", color = Color.Black)
                }
            }
        }
    }
}

// --- 5. SUCCESS SCREEN ---
@Composable
fun SuccessScreen(workerName: String, onBack: () -> Unit) {
    val currentTime = remember {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF121212)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.Green, modifier = Modifier.size(100.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text("Payment Successful!", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("You hired $workerName", color = Color.Gray, fontSize = 18.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("On: $currentTime", color = Color.LightGray, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(40.dp))
            Button(onClick = onBack) { Text("Back to Home") }
        }
    }
}
