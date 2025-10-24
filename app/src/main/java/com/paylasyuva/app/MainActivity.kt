@file:OptIn(ExperimentalMaterial3Api::class)

package com.paylasyuva.app

import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.material3.TopAppBarDefaults.centerAlignedTopAppBarColors
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.min

/* ------------------------- Tema ------------------------- */

@Composable
fun IPTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dark = isSystemInDarkTheme()

    val seed = Color(0xFF0E6DFB)
    val colorScheme =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // API 31+ için dinamik renk
            try {
                if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            } catch (_: Exception) {
                if (dark) darkColorScheme(primary = seed) else lightColorScheme(primary = seed)
            }
        } else {
            // Alt sürümler: statik şema
            if (dark) darkColorScheme(primary = seed) else lightColorScheme(primary = seed)
        }

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small      = RoundedCornerShape(12.dp),
        medium     = RoundedCornerShape(16.dp),
        large      = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

    val typo = Typography(
        titleMedium   = Typography().titleMedium.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = Typography().headlineSmall.copy(fontWeight = FontWeight.Bold),
        labelSmall    = Typography().labelSmall.copy(letterSpacing = 0.3.sp)
    )

    MaterialTheme(colorScheme = colorScheme, shapes = shapes, typography = typo) {
        Surface(color = MaterialTheme.colorScheme.background) { content() }
    }
}

/* ------------------------- Arka Plan Logo ------------------------- */

@Composable
private fun BackgroundLogo() {
    // BoxWithConstraints KULLANMADAN ekran ölçülerinden güvenli hesap
    val cfg = LocalConfiguration.current
    val shortSide = min(cfg.screenWidthDp, cfg.screenHeightDp)
    val clamped = (shortSide * 0.50f).coerceIn(260f, 420f) // 260dp–420dp aralığı

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.bg_logo),
            contentDescription = null,
            modifier = Modifier.size(clamped.dp),
            contentScale = ContentScale.Inside,           // kırpma yok
            alpha = if (isSystemInDarkTheme()) 0.10f else 0.14f
        )
    }
}

/* ------------------------- Activity ------------------------- */

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        enableEdgeToEdge()

        // otomatik anonim giriş
        val fauth = FirebaseAuth.getInstance()
        if (fauth.currentUser == null) {
            fauth.signInAnonymously()
        }

        setContent {
            IPTheme {
                val nav = rememberNavController()
                AppNav(nav)
            }
        }
    }
}

enum class Dest(val route: String, val label: String) {
    Home("home", "Ana Sayfa"),
    Details("details/{id}", "Detay"),
    Chat("chat/{chatId}", "Mesaj"),
    Messages("messages", "Mesajlar"),
    Share("share", "Paylaş"),
    Profile("profile", "Profil"),
    Login("login", "Giriş"),
    Create("create", "Yeni İlan")
}

/* ------------------------- Nav + Top/Bottom Bar ------------------------- */

@Composable
fun AppNav(nav: NavHostController) {
    val currentRoute = nav.currentBackStackEntryAsState().value?.destination?.route
    val showBottom = currentRoute !in listOf(Dest.Login.route)

    val title = when {
        currentRoute?.startsWith("chat/") == true -> "Sohbet"
        currentRoute == Dest.Messages.route       -> "Mesajlar"
        currentRoute == Dest.Profile.route        -> "Profil"
        currentRoute == Dest.Create.route         -> "Yeni İlan"
        else                                      -> "İhtiyaç Paylaş"
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                colors = centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = { if (showBottom) BottomBar(nav) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1) Ortalanmış, kırpmasız logo
            BackgroundLogo()

            // 2) Çok hafif scrim (metinleri boğmasın)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.03f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.00f)
                            )
                        )
                    )
            )

            // 3) İçerik
            NavHost(
                navController = nav,
                startDestination = Dest.Home.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Dest.Login.route) {
                    AuthScreen(onLoggedIn = { nav.navigate(Dest.Home.route) { popUpTo(0) } })
                }
                composable(Dest.Home.route) { HomeScreen(nav) }
                composable(Dest.Messages.route) { MessagesScreen(nav) }
                composable(Dest.Share.route) { ShareScreen(nav) }
                composable(Dest.Profile.route) { ProfileScreen(nav) }
                composable(Dest.Create.route) { CreateListingScreen(nav) }
                composable("chat/{chatId}") { back ->
                    val chatId = back.arguments?.getString("chatId") ?: return@composable
                    ChatScreen(nav, chatId)
                }
            }
        }
    }
}

@Composable
fun BottomBar(nav: NavHostController) {
    val items = listOf(
        Triple(Dest.Home, Icons.Default.Home, "Ana Sayfa"),
        Triple(Dest.Messages, Icons.Outlined.ChatBubbleOutline, "Mesajlar"),
        Triple(Dest.Share, Icons.Default.AddCircle, "Paylaş"),
        Triple(Dest.Profile, Icons.Default.Person, "Profil")
    )
    NavigationBar {
        val current = nav.currentBackStackEntryAsState().value?.destination?.route
        items.forEach { (dest, icon, label) ->
            val selected = current == dest.route
            NavigationBarItem(
                selected = selected,
                onClick = { nav.navigate(dest.route) { launchSingleTop = true } },
                icon = {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.secondaryContainer
                                else Color.Transparent
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) { Icon(icon, contentDescription = null) }
                },
                label = { Text(label) }
            )
        }
    }
}

/* ------------------------- Model ------------------------- */

data class Listing(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val location: String = "",
    val photoUrl: String = "",
    val ownerId: String = "",
    val active: Boolean = true
)

/* ------------------------- Auth (kullanılmıyor ama dursun) ------------------------- */

@Composable
fun AuthScreen(onLoggedIn: () -> Unit) {
    val ctx = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken(ctx.getString(R.string.default_web_client_id))
        .requestEmail()
        .build()
    val gClient = GoogleSignIn.getClient(ctx, gso)

    val launcher =
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
        ) { res ->
            val task = GoogleSignIn.getSignedInAccountFromIntent(res.data)
            try {
                val account = task.result
                val credential = GoogleAuthProvider.getCredential(account.idToken, null)
                auth.signInWithCredential(credential).addOnSuccessListener { onLoggedIn() }
                    .addOnFailureListener { error = it.localizedMessage }
            } catch (e: Exception) {
                error = e.localizedMessage
            }
        }

    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painterResource(R.drawable.ic_logo_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Welcome to Paylaşalım",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { launcher.launch(gClient.signInIntent) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Continue with Google") }

                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Divider(Modifier.weight(1f)); Text("  OR  "); Divider(Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = email, onValueChange = { email = it },
                    label = { Text("you@example.com") }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pass, onValueChange = { pass = it },
                    label = { Text("Password") }, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    if (isSignUp) {
                        auth.createUserWithEmailAndPassword(email, pass)
                            .addOnSuccessListener { onLoggedIn() }
                            .addOnFailureListener { error = it.localizedMessage }
                    } else {
                        auth.signInWithEmailAndPassword(email, pass)
                            .addOnSuccessListener { onLoggedIn() }
                            .addOnFailureListener { error = it.localizedMessage }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text(if (isSignUp) "Sign up" else "Sign in") }

                TextButton(onClick = { isSignUp = !isSignUp }) {
                    Text(if (isSignUp) "Already have an account? Sign in" else "Need an account? Sign up")
                }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/* ------------------------- Home ------------------------- */

@Composable
fun HomeScreen(nav: NavHostController) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val ctx = LocalContext.current

    var list by remember { mutableStateOf<List<Listing>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Tüm Kategoriler") }
    var exp by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        db.collection("listings").whereEqualTo("active", true)
            .addSnapshotListener { snap, _ ->
                list = snap?.documents?.map {
                    it.toObject(Listing::class.java)!!.copy(id = it.id)
                } ?: emptyList()
            }
    }

    fun openChatFor(listing: Listing) {
        val myUid = auth.currentUser?.uid
        if (myUid == null) {
            Toast.makeText(ctx, "Lütfen giriş yapın", Toast.LENGTH_SHORT).show()
            return
        }
        if (listing.ownerId == myUid) {
            Toast.makeText(ctx, "Bu ilan size ait", Toast.LENGTH_SHORT).show()
            return
        }
        val chatId = listChatId(myUid, listing.ownerId, listing.id)
        val chatDoc = db.collection("chats").document(chatId)
        chatDoc.set(
            mapOf(
                "participants" to listOf(myUid, listing.ownerId),
                "listingId" to listing.id,
                "updatedAt" to com.google.firebase.Timestamp.now()
            ),
            com.google.firebase.firestore.SetOptions.merge()
        )
        nav.navigate("chat/$chatId")
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ne arıyorsun?") },
                singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = !exp }) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Kategori") },
                    modifier = Modifier
                        .menuAnchor()
                        .width(156.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = exp) }
                )
                ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                    listOf("Tüm Kategoriler", "Elektronik", "Kitap", "Mobilya", "Diğer").forEach {
                        DropdownMenuItem(text = { Text(it) }, onClick = { category = it; exp = false })
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn {
            val filtered: List<Listing> = list.filter {
                (category == "Tüm Kategoriler" || it.category == category) &&
                        (query.isBlank() || it.title.contains(query, true) || it.description.contains(
                            query,
                            true
                        ))
            }
            items(filtered) { item: Listing ->
                ListingCard(item) { openChatFor(item) }
            }
        }
    }
}

@Composable
fun ListingCard(item: Listing, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Row(Modifier.fillMaxWidth()) {
            AsyncImage(
                model = item.photoUrl,
                contentDescription = null,
                modifier = Modifier
                    .width(122.dp)
                    .height(96.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Column(Modifier.padding(12.dp).weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                AssistChip(
                    onClick = {},
                    enabled = false,
                    label = { Text(item.category.ifBlank { "Genel" }) },
                    leadingIcon = {
                        Box(
                            Modifier
                                .size(8.dp)
                                .background(Color(0xFF35C759), MaterialTheme.shapes.small)
                        )
                    }
                )
            }
        }
    }
}

/* ------------------------- Mesajlar (liste + sohbet silme) ------------------------- */

@Composable
fun MessagesScreen(nav: NavHostController) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val uid = auth.currentUser?.uid
    val ctx = LocalContext.current

    var chats by remember { mutableStateOf<List<Pair<String, Map<String, Any>>>>(emptyList()) }
    var toDeleteChatId by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }

    LaunchedEffect(uid) {
        if (uid == null) return@LaunchedEffect
        db.collection("chats")
            .whereArrayContains("participants", uid)
            .addSnapshotListener { snap, _ ->
                val items: List<Pair<String, Map<String, Any>>> =
                    snap?.documents?.map { it.id to (it.data ?: emptyMap()) } ?: emptyList()
                chats = items.sortedByDescending { it.second["updatedAt"] as? com.google.firebase.Timestamp }
            }
    }

    if (uid == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Mesajlar için giriş gerekli.")
        }
        return
    }

    if (chats.isEmpty()) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                painterResource(R.drawable.ic_empty_messages),
                contentDescription = null,
                modifier = Modifier.size(88.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text("Henüz mesajınız yok", style = MaterialTheme.typography.titleMedium)
            Text("Bir ilandan sohbet başlatın.", style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        LazyColumn(Modifier.fillMaxSize().padding(8.dp)) {
            items(chats) { (chatId: String, data: Map<String, Any>) ->
                val participants = (data["participants"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                val otherUser = participants.firstOrNull { it != uid } ?: "Bilinmeyen"
                val listingId = (data["listingId"] as? String).orEmpty()
                val updatedAt = data["updatedAt"] as? com.google.firebase.Timestamp

                ElevatedCard(
                    onClick = { nav.navigate("chat/$chatId") },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    elevation = CardDefaults.elevatedCardElevation(1.dp)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                otherUser.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Sohbet • $otherUser", style = MaterialTheme.typography.titleMedium)
                            val sub = if (listingId.isNotBlank()) "İlan: $listingId" else " "
                            Text(
                                sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (updatedAt != null) {
                            Text(
                                android.text.format.DateFormat.format("dd.MM HH:mm", updatedAt.toDate()).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { toDeleteChatId = chatId }) {
                            Icon(Icons.Default.Delete, contentDescription = "Sohbeti Sil")
                        }
                    }
                }
            }
        }
    }

    // Sohbet silme onayı
    if (toDeleteChatId != null) {
        AlertDialog(
            onDismissRequest = { if (!deleting) toDeleteChatId = null },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        deleting = true
                        val cid = toDeleteChatId!!
                        val chatDoc = db.collection("chats").document(cid)

                        chatDoc.collection("messages").get()
                            .addOnSuccessListener { qs ->
                                db.runBatch { batch ->
                                    qs.documents.forEach { batch.delete(it.reference) }
                                    batch.delete(chatDoc)
                                }.addOnSuccessListener {
                                    Toast.makeText(ctx, "Sohbet silindi", Toast.LENGTH_SHORT).show()
                                    deleting = false
                                    toDeleteChatId = null
                                }.addOnFailureListener {
                                    Toast.makeText(ctx, "Sohbet silinemedi: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                                    deleting = false
                                }
                            }
                            .addOnFailureListener {
                                Toast.makeText(ctx, "Mesajlar alınamadı: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                                deleting = false
                            }
                    }
                ) { Text(if (deleting) "Siliniyor..." else "Sil") }
            },
            dismissButton = {
                TextButton(enabled = !deleting, onClick = { toDeleteChatId = null }) { Text("Vazgeç") }
            },
            title = { Text("Sohbeti sil") },
            text  = { Text("Bu sohbeti ve içindeki tüm mesajları kalıcı olarak silmek istiyor musunuz?") }
        )
    }
}

/* ------------------------- Share / Profile / Create ------------------------- */

@Composable
fun ShareScreen(nav: NavHostController) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    var hasProfile by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val uid = auth.currentUser?.uid ?: return@LaunchedEffect
        db.collection("users").document(uid).get().addOnSuccessListener {
            hasProfile = it.exists() && !it.getString("username").isNullOrBlank()
        }
    }

    if (!hasProfile) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Lütfen önce profil bilgilerinizi tamamlayın", color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { nav.navigate(Dest.Profile.route) }) { Text("Profile Git") }
        }
    } else {
        CreateListingScreen(nav)
    }
}

@Composable
fun ProfileScreen(nav: NavHostController) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val uid = auth.currentUser!!.uid
    var username by remember { mutableStateOf("") }
    var about by remember { mutableStateOf("") }
    var listings by remember { mutableStateOf<List<Listing>>(emptyList()) }

    var pendingDelete by remember { mutableStateOf<Listing?>(null) }

    LaunchedEffect(Unit) {
        db.collection("users").document(uid).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                username = snap.getString("username") ?: ""
                about = snap.getString("about") ?: ""
            }
        }
        db.collection("listings").whereEqualTo("ownerId", uid).addSnapshotListener { snap, _ ->
            listings = snap?.documents?.map { it.toObject(Listing::class.java)!!.copy(id = it.id) } ?: emptyList()
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Profilim", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Kullanıcı Adı") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text("Hakkında") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            db.collection("users").document(uid)
                .set(mapOf("username" to username, "about" to about), com.google.firebase.firestore.SetOptions.merge())
        }) { Text("Kaydet") }

        Spacer(Modifier.height(16.dp))
        Text("İlanlarım (${listings.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        LazyColumn {
            items(listings) { item: Listing ->
                ListingManageCard(
                    item = item,
                    onDelete = { pendingDelete = item }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            confirmButton = {
                TextButton(onClick = {
                    val id = pendingDelete!!.id
                    db.collection("listings").document(id).delete()
                    pendingDelete = null
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Vazgeç") } },
            title = { Text("İlanı sil") },
            text = { Text("Bu ilanı kalıcı olarak silmek istiyor musunuz?") }
        )
    }
}

@Composable
fun ListingManageCard(item: Listing, onDelete: () -> Unit) {
    ElevatedCard(
        onClick = {},
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(1.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = item.photoUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.description, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Sil")
            }
        }
    }
}

/* Fotoğrafsız ilan (Storage kapalı) */
@Composable
fun CreateListingScreen(nav: NavHostController) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()

    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var uploading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Yeni İlan Oluştur", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Açıklama") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Konum") }, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val uid = auth.currentUser?.uid ?: return@Button
                uploading = true
                val id = db.collection("listings").document().id
                val data = mapOf(
                    "title" to title,
                    "description" to desc,
                    "category" to category,
                    "location" to location,
                    "photoUrl" to "",
                    "ownerId" to uid,
                    "active" to true
                )
                db.collection("listings").document(id).set(data).addOnSuccessListener {
                    uploading = false
                    nav.navigate(Dest.Profile.route) { launchSingleTop = true }
                }.addOnFailureListener { error = it.localizedMessage; uploading = false }
            },
            enabled = !uploading && title.isNotBlank() && category.isNotBlank()
        ) { Text(if (uploading) "Yükleniyor..." else "İlanı Yayınla") }

        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
    }
}

/* ------------------------- Detay (opsiyonel) ------------------------- */

@Composable
fun ListingDetailsScreen(nav: NavHostController, id: String) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    var item by remember { mutableStateOf<Listing?>(null) }
    var ownerName by remember { mutableStateOf("") }

    LaunchedEffect(id) {
        db.collection("listings").document(id).addSnapshotListener { snap, _ ->
            item = snap?.toObject(Listing::class.java)?.copy(id = snap.id)
            val ownerId = item?.ownerId ?: return@addSnapshotListener
            db.collection("users").document(ownerId).get().addOnSuccessListener {
                ownerName = it.getString("username") ?: ""
            }
        }
    }

    item?.let { l ->
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            AsyncImage(model = l.photoUrl, contentDescription = null, modifier = Modifier.fillMaxWidth().height(220.dp))
            Spacer(Modifier.height(12.dp))
            Text(l.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(l.category, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text(l.description)
            Spacer(Modifier.height(12.dp))
            Text("Konum: ${l.location}")
            Spacer(Modifier.height(12.dp))
            Text("Sahip: ${if (ownerName.isNotBlank()) ownerName else l.ownerId}")
            Spacer(Modifier.height(16.dp))

            val myUid = auth.currentUser?.uid
            if (myUid != null && l.ownerId != myUid) {
                Button(onClick = {
                    val chatId = listChatId(myUid, l.ownerId, l.id)
                    val chatDoc = db.collection("chats").document(chatId)
                    chatDoc.set(
                        mapOf(
                            "participants" to listOf(myUid, l.ownerId),
                            "listingId" to l.id,
                            "updatedAt" to com.google.firebase.Timestamp.now()
                        ),
                        com.google.firebase.firestore.SetOptions.merge()
                    )
                    nav.navigate("chat/$chatId")
                }, modifier = Modifier.fillMaxWidth()) { Text("Mesaj Gönder") }
            } else {
                Text("Bu ilan size ait.", color = MaterialTheme.colorScheme.secondary)
            }
        }
    } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/* ------------------------- Chat + Mesaj Silme ------------------------- */

fun listChatId(a: String, b: String, listingId: String): String =
    (listOf(a, b).sorted().joinToString("_") + "_$listingId")

data class ChatMessage(
    val id: String = "",
    val from: String = "",
    val text: String = "",
    val ts: com.google.firebase.Timestamp? = null
)

@Composable
fun ChatScreen(nav: NavHostController, chatId: String) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val uid = auth.currentUser!!.uid
    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var text by remember { mutableStateOf("") }

    var toDelete by remember { mutableStateOf<ChatMessage?>(null) }

    LaunchedEffect(chatId) {
        db.collection("chats").document(chatId).collection("messages")
            .orderBy("ts")
            .addSnapshotListener { snap, _ ->
                messages = snap?.documents?.map { it.toObject(ChatMessage::class.java)!!.copy(id = it.id) } ?: emptyList()
            }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp)) {
            items(messages) { m: ChatMessage ->
                val mine = m.from == uid
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(
                                topStart = 18.dp, topEnd = 18.dp,
                                bottomStart = if (mine) 18.dp else 6.dp,
                                bottomEnd = if (mine) 6.dp else 18.dp
                            ),
                            tonalElevation = 2.dp
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    m.text,
                                    color = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                m.ts?.let {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        android.text.format.DateFormat.format("HH:mm", it.toDate()).toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (mine) MaterialTheme.colorScheme.onPrimary.copy(alpha = .7f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (mine) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { toDelete = m }) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sil")
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                modifier = Modifier.weight(1f), placeholder = { Text("Mesaj yaz...") }
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                val trimmed = text.trim()
                if (trimmed.isNotBlank()) {
                    val msg = mapOf("from" to uid, "text" to trimmed, "ts" to com.google.firebase.Timestamp.now())
                    db.collection("chats").document(chatId).collection("messages").add(msg)
                    db.collection("chats").document(chatId)
                        .set(mapOf("updatedAt" to com.google.firebase.Timestamp.now()), com.google.firebase.firestore.SetOptions.merge())
                    text = ""
                }
            }) { Text("Gönder") }
        }
    }

    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { toDelete = null },
            confirmButton = {
                TextButton(onClick = {
                    val id = toDelete!!.id
                    db.collection("chats").document(chatId)
                        .collection("messages").document(id).delete()
                    toDelete = null
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Vazgeç") } },
            title = { Text("Mesajı sil") },
            text = { Text("Bu mesajı silmek istiyor musunuz?") }
        )
    }
}
