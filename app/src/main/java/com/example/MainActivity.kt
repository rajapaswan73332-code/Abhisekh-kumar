package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Data model representing a delicious fast-food item
data class FoodItem(
    val id: String,
    val name: String,
    val description: String,
    val price: Double,
    val category: String,
    val rating: Double,
    val imageRes: Int,
    val tag: String, // e.g. "Spicy", "Chef Special", "Sweet"
    val iconEmoji: String
)

// Active category definitions
enum class MenuCategory(val title: String, val icon: String) {
    ALL("All Specials", "🍢"),
    CHAAT("Chaat Corner", "🌶️"),
    NOODLES("Wok Noodles", "🍜"),
    SWEETS("Hot Sweets", "🍯")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

@Composable
fun MainAppScreen() {
    // Scaffold core states
    var selectedTab by remember { mutableStateOf(0) } // 0: Menu, 1: Active Track
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MenuCategory.ALL) }
    
    // Cart operations
    val cart = remember { mutableStateMapOf<String, Int>() } // foodId -> qty
    val cartCustomizations = remember { mutableStateMapOf<String, Pair<String, List<String>>>() } // foodId -> (SpiceLevel, Toppings)
    
    // Dialog / Selection Details
    var customizingItem by remember { mutableStateOf<FoodItem?>(null) }
    
    // Checkout sheet states
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var deliveryType by remember { mutableStateOf("Room") } // "Room" or "Table"
    var roomNumber by remember { mutableStateOf("") }
    var tableNumber by remember { mutableStateOf("") }
    var guestName by remember { mutableStateOf("") }
    
    // Active orders states (for simulation tracker)
    var activeOrderDetails by remember { mutableStateOf<OrderDetail?>(null) }

    val context = LocalContext.current
    var recentOrders by remember { mutableStateOf(emptyList<OrderDetail>()) }
    var totalLoyaltyPoints by remember { mutableStateOf(0) }

    // Load recent orders initially
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("zayka_prefs", android.content.Context.MODE_PRIVATE)
        val data = prefs.getString("recent_orders", "") ?: ""
        recentOrders = deserializeOrders(data)
        totalLoyaltyPoints = prefs.getInt("loyalty_points", 0)
    }

    // Static Mock Data for Zayka Hotel Bistro Menu
    val menuItems = remember {
        listOf(
            FoodItem(
                id = "special_jalebi_rabri",
                name = "Kesar Mango Rabri Jalebi",
                description = "Our limited-edition sweet masterpiece: live-fried thin saffron Jalebi spirals tiered with rich creamy Mango Rabri, pistachios and edible gold leaf.",
                price = 180.0,
                category = "Hot Sweets",
                rating = 5.0,
                imageRes = R.drawable.img_special_week,
                tag = "Chef Signature",
                iconEmoji = "👑"
            ),
            FoodItem(
                id = "golgappa",
                name = "Crispy Golgappa (Pani Puri)",
                description = "8 Crispy wheat bubbles filled with spiced potato-mash and drowned in ice-cold herbal mint and sour-sweet tamarind waters.",
                price = 90.0,
                category = "Chaat Corner",
                rating = 4.9,
                imageRes = R.drawable.img_app_icon,
                tag = "Spicy",
                iconEmoji = "🥣"
            ),
            FoodItem(
                id = "tikkichaat",
                name = "Karari Tikki Chaat",
                description = "Double gold-fried crispy potato tikkis pressed and lathered with whipped sweet yogurt, fresh mint-chili spread, sour red sauce, and crunchy sev.",
                price = 120.0,
                category = "Chaat Corner",
                rating = 4.8,
                imageRes = R.drawable.img_app_icon,
                tag = "Chef Special",
                iconEmoji = "🥔"
            ),
            FoodItem(
                id = "chowmein",
                name = "Stall-Style Chowmein",
                description = "Wok-fried high heat noodles tossed in sesame oil with shredded crisp cabbage, spring onion, carrots, premium soy, and desi-Chinese chili paste.",
                price = 140.0,
                category = "Wok Noodles",
                rating = 4.7,
                imageRes = R.drawable.img_app_icon,
                tag = "Hot",
                iconEmoji = "🍜"
            ),
            FoodItem(
                id = "jalebi",
                name = "Kesar Desi Ghee Jalebi",
                description = "Live fried paper-thin crispy web spirals soaked in pure kesar (saffron) sugary nectar. Served screamingly hot.",
                price = 100.0,
                category = "Hot Sweets",
                rating = 4.9,
                imageRes = R.drawable.img_app_icon,
                tag = "Live Sweet",
                iconEmoji = "🌀"
            ),
            FoodItem(
                id = "laddoo",
                name = "Shahi Motichoor Laddoo",
                description = "Mouth-melting fine boondi laddoos saturated with pure country ghee, green cardamom spice, slivered pistachios and almonds.",
                price = 80.0,
                category = "Hot Sweets",
                rating = 4.6,
                imageRes = R.drawable.img_app_icon,
                tag = "Premium",
                iconEmoji = "🟡"
            ),
            FoodItem(
                id = "rasgulla",
                name = "Spongy Chhena Rasgulla",
                description = "Delicate soft paneer spheres boiled until cloudy and soaked in refreshing rose-sugarcane cardamon light syrup.",
                price = 70.0,
                category = "Hot Sweets",
                rating = 4.8,
                imageRes = R.drawable.img_app_icon,
                tag = "Chilled",
                iconEmoji = "⚪"
            )
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Z", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ZAYKA BISTRO",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                letterSpacing = 1.25.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Lobby Counter • Grand Plaza Hotel",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                    
                    // Display Badge showing open hours
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.shadow(1.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color(0xFF4CAF50), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Live", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Menu, contentDescription = "Menu") },
                    label = { Text("Food Menu", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_menu_tab")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { 
                        BadgedBox(
                            badge = { 
                                if (activeOrderDetails != null) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) { Text("LIVE") }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Preparation Tracker")
                        }
                    },
                    label = { Text("Kitchen Tracker", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_tracker_tab")
                )
            }
        }
    ) { innerPadding ->
        
        Crossfade(targetState = selectedTab, modifier = Modifier.padding(innerPadding)) { state ->
            when (state) {
                0 -> {
                    // Menu Browsing Screen
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            // Banner layout
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                                ) {
                                    // Overwrite with locally generated Banner Image gracefully
                                    Image(
                                        painter = painterResource(id = R.drawable.img_shop_hero),
                                        contentDescription = "Hotel Fast-Food Shop",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    
                                    // Gradient overlay to make text highly legible
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                                                )
                                            )
                                    )
                                    
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(16.dp)
                                    ) {
                                        Text(
                                            "Fresh • Golden • Chatpatta",
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            "Spicy Indian Street Counter",
                                            color = Color.White,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 24.sp
                                        )
                                        Text(
                                            "Direct hotel kitchen service with active preparations tracking.",
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Marquee alert block - simulated busy atmosphere
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("🔥", fontSize = 20.sp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                "Live Stall Queue: Busy Atmosphere",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                "Saffron Sweets counter frying Jalebis fresh! Average dispatch time: 12 mins.",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Golden Loyalty Points Tracker card
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .shadow(3.dp, RoundedCornerShape(16.dp)),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                                    ),
                                    border = BorderStroke(
                                        1.5.dp, 
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("🏆", fontSize = 22.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        text = "Zayka Club Loyalty Member",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 13.sp,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                                    )
                                                    Text(
                                                        text = "Complimentary Live Counter Rewards",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f)
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.tertiary,
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(
                                                    text = "🌟 $totalLoyaltyPoints PTS",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onTertiary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "You earn 1 loyalty point for every ₹10 spent at our street stalls. Use your points to claim fresh hot tikkis, golgappas or signature sweets!",
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }

                            // "Special of the Week" Spotlight Card
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .shadow(4.dp, RoundedCornerShape(20.dp))
                                        .testTag("special_of_the_week_banner"),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(190.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_special_week),
                                                contentDescription = "Special of the Week: Mango Rabri Jalebi Tower",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            
                                            // Soft gradient at bottom
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                                                        )
                                                    )
                                            )
                                            
                                            // Badges
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.tertiary,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = "✨ WEEKLY SIGNATURE SPECIAL",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onTertiary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                                
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.65f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Star,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.tertiary,
                                                            modifier = Modifier.size(12.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text(
                                                            text = "5.0 Rating",
                                                            fontSize = 11.sp,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            // Text over image at bottom
                                            Column(
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(16.dp)
                                            ) {
                                                Text(
                                                    text = "SPECIAL OF THE WEEK",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                                Text(
                                                    text = "Kesar Mango Rabri Jalebi",
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        
                                        // Content Description & Direct Add CTA
                                        Column(
                                            modifier = Modifier.padding(16.dp)
                                        ) {
                                            Text(
                                                text = "A live-fried paper-thin crispy saffron Jalebi tower layered with fresh Mango Rabri, slivered green pistachios, almonds, and edible gold leaf.",
                                                fontSize = 13.sp,
                                                lineHeight = 17.sp,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                            )
                                            
                                            Spacer(modifier = Modifier.height(12.dp))
                                            
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "Limited Season Sweet",
                                                        fontSize = 11.sp,
                                                        color = Color.Gray,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = "₹180",
                                                            fontSize = 22.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(
                                                            text = "₹220",
                                                            fontSize = 13.sp,
                                                            textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough,
                                                            color = Color.Gray
                                                        )
                                                    }
                                                }
                                                
                                                val specialItem = menuItems.first { it.id == "special_jalebi_rabri" }
                                                val currentCount = cart[specialItem.id] ?: 0
                                                
                                                if (currentCount > 0) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(20.dp))
                                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                                    ) {
                                                        IconButton(
                                                            onClick = {
                                                                if (cart.containsKey(specialItem.id)) {
                                                                    val remaining = (cart[specialItem.id] ?: 0) - 1
                                                                    if (remaining <= 0) {
                                                                        cart.remove(specialItem.id)
                                                                        cartCustomizations.remove(specialItem.id)
                                                                    } else {
                                                                        cart[specialItem.id] = remaining
                                                                    }
                                                                }
                                                            },
                                                            modifier = Modifier.size(36.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = "Decrease count",
                                                                modifier = Modifier.size(16.dp),
                                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                            )
                                                        }
                                                        Text(
                                                            text = currentCount.toString(),
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 15.sp,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 8.dp)
                                                        )
                                                        IconButton(
                                                            onClick = { customizingItem = specialItem },
                                                            modifier = Modifier.size(36.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Add,
                                                                contentDescription = "Increase count",
                                                                modifier = Modifier.size(16.dp),
                                                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Button(
                                                        onClick = { customizingItem = specialItem },
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                                        modifier = Modifier.testTag("add_btn_special_week")
                                                    ) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                imageVector = Icons.Default.Add,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "ADD SPECIAL",
                                                                fontWeight = FontWeight.Black,
                                                                fontSize = 12.sp
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Search bar
                            item {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .testTag("search_field"),
                                    placeholder = { Text("Search Golgappa, Chaat, Laddoo or Chowmein...") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    )
                                )
                            }

                            // Horizontal scroll of Recent Orders
                            if (searchQuery.isEmpty() && recentOrders.isNotEmpty()) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 14.dp, bottom = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "🕒 Your Recent Orders",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Tap to Reorder",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                        ) {
                                            items(recentOrders.size) { index ->
                                                val order = recentOrders[index]
                                                Card(
                                                    modifier = Modifier
                                                        .width(220.dp)
                                                        .clickable {
                                                            // Populate the cart & customizations with items from this recent order
                                                            cart.clear()
                                                            cartCustomizations.clear()
                                                            order.itemsOrdered.forEach { orderItem ->
                                                                val matched = menuItems.find { m -> m.name == orderItem.name }
                                                                if (matched != null) {
                                                                    cart[matched.id] = orderItem.qty
                                                                    cartCustomizations[matched.id] = Pair(orderItem.customSpice, orderItem.toppings)
                                                                }
                                                            }
                                                            showCheckoutDialog = true
                                                        },
                                                    shape = RoundedCornerShape(16.dp),
                                                    colors = CardDefaults.cardColors(
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                                    ),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = order.orderId,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Black,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                            Text(
                                                                text = "₹${order.totalBill.toInt()}",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Black,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                        
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        
                                                        val summary = order.itemsOrdered.joinToString(", ") { "${it.qty}x ${it.name}" }
                                                        Text(
                                                            text = summary,
                                                            fontSize = 11.sp,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                            modifier = Modifier.heightIn(min = 32.dp)
                                                        )
                                                        
                                                        Spacer(modifier = Modifier.height(8.dp))
                                                        
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.primary,
                                                            shape = RoundedCornerShape(8.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            Text(
                                                                text = "⚡ TAP TO REORDER",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Black,
                                                                color = Color.White,
                                                                textAlign = TextAlign.Center,
                                                                modifier = Modifier.padding(vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Categories selective horizontal strip
                            item {
                                ScrollableTabRow(
                                    selectedTabIndex = MenuCategory.values().indexOf(selectedCategory),
                                    edgePadding = 16.dp,
                                    containerColor = Color.Transparent,
                                    divider = {},
                                    indicator = {},
                                    modifier = Modifier.padding(vertical = 12.dp)
                                ) {
                                    MenuCategory.values().forEach { cat ->
                                        val isSelected = selectedCategory == cat
                                        Tab(
                                            selected = isSelected,
                                            onClick = { selectedCategory = cat },
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Surface(
                                                modifier = Modifier.padding(vertical = 4.dp),
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                                contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                                shadowElevation = if (isSelected) 3.dp else 1.dp
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(cat.icon + " ", fontSize = 14.sp)
                                                    Text(cat.title, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Filtered Food List Section
                            val filteredItems = menuItems.filter { item ->
                                (selectedCategory == MenuCategory.ALL || item.category == selectedCategory.title) &&
                                (item.name.contains(searchQuery, ignoreCase = true) || item.description.contains(searchQuery, ignoreCase = true))
                            }

                            if (filteredItems.isEmpty()) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(48.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text("⚠️", fontSize = 36.sp)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text("No bistro items matched your search.", fontWeight = FontWeight.Bold)
                                        Text("Try looking for noodles, chaat, or sweets in categories!", fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
                                    }
                                }
                            } else {
                                items(filteredItems) { item ->
                                    FoodMenuRow(
                                        item = item,
                                        currentCount = cart[item.id] ?: 0,
                                        onAdd = {
                                            // Open Customizer block on item selection
                                            customizingItem = item
                                        },
                                        onRemove = {
                                            if (cart.containsKey(item.id)) {
                                                val remaining = (cart[item.id] ?: 0) - 1
                                                if (remaining <= 0) {
                                                    cart.remove(item.id)
                                                    cartCustomizations.remove(item.id)
                                                } else {
                                                    cart[item.id] = remaining
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            // Bottom spacer block to prevent CTA overlay obstruction
                            item {
                                Spacer(modifier = Modifier.height(84.dp))
                            }
                        }

                        // Floating Persistent Basket Action Bar overlay
                        if (cart.isNotEmpty()) {
                            val totalQty = cart.values.sum()
                            val totalPrice = menuItems.sumOf { (cart[it.id] ?: 0) * it.price }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(16.dp)
                                    .shadow(8.dp, RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                                    .testTag("floating_cart_cta"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "$totalQty delicacies • +${(totalPrice / 10).toInt()} PTS!",
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "₹${totalPrice.toInt()}",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Button(
                                    onClick = { showCheckoutDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Place Order", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onTertiary, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.Default.Send, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Kitchen Tracker / Busy Simulator Layout
                    LiveTrackerScreen(
                        activeOrder = activeOrderDetails,
                        menuItems = menuItems,
                        onCancelOrder = {
                            activeOrderDetails = null
                        }
                    )
                }
            }
        }
    }

    // Modal Preferences customizer bottom dialog
    customizingItem?.let { food ->
        CustomizerDialog(
            item = food,
            onDismiss = { customizingItem = null },
            onConfirm = { spice, toppings ->
                // Add item with configuration details
                cart[food.id] = (cart[food.id] ?: 0) + 1
                cartCustomizations[food.id] = Pair(spice, toppings)
                customizingItem = null
            }
        )
    }

    // Modal Room selection & checkout details dialog
    if (showCheckoutDialog) {
        CheckoutDetailsDialog(
            cart = cart,
            cartCustomizations = cartCustomizations,
            menuItems = menuItems,
            onAddCount = { id -> cart[id] = (cart[id] ?: 0) + 1 },
            onRemoveCount = { id ->
                val current = cart[id] ?: 0
                if (current <= 1) {
                    cart.remove(id)
                    cartCustomizations.remove(id)
                } else {
                    cart[id] = current - 1
                }
                if (cart.isEmpty()) {
                    showCheckoutDialog = false
                }
            },
            totalPrice = menuItems.sumOf { (cart[it.id] ?: 0) * it.price },
            deliveryType = deliveryType,
            onDeliveryTypeChange = { deliveryType = it },
            roomNumber = roomNumber,
            onRoomChange = { roomNumber = it },
            tableNumber = tableNumber,
            onTableChange = { tableNumber = it },
            guestName = guestName,
            onGuestChange = { guestName = it },
            onDismiss = { showCheckoutDialog = false },
            totalLoyaltyPoints = totalLoyaltyPoints,
            onComplete = {
                // Initialize the active Simulated Order Tracking record
                val itemsList = cart.map { (id, qty) ->
                    val matchedItem = menuItems.first { it.id == id }
                    val custom = cartCustomizations[id] ?: Pair("Medium", emptyList())
                    OrderItem(matchedItem.name, qty, matchedItem.price, custom.first, custom.second)
                }
                
                val newOrder = OrderDetail(
                    orderId = "#ZB-${(1000..9999).random()}",
                    guestName = if (guestName.isBlank()) "Guest" else guestName,
                    deliveryMode = deliveryType,
                    targetLocation = if (deliveryType == "Room") "Room $roomNumber" else "Table $tableNumber",
                    itemsOrdered = itemsList,
                    totalBill = menuItems.sumOf { (cart[it.id] ?: 0) * it.price }
                )
                
                activeOrderDetails = newOrder
                
                // Add to recent orders list, keep only last 3
                val updatedRecentList = (listOf(newOrder) + recentOrders).take(3)
                recentOrders = updatedRecentList

                // Calculate earned loyalty points (1 point per ₹10 spent)
                val earnedPoints = (newOrder.totalBill / 10).toInt()
                val newPointsTotal = totalLoyaltyPoints + earnedPoints
                totalLoyaltyPoints = newPointsTotal
                
                context.getSharedPreferences("zayka_prefs", android.content.Context.MODE_PRIVATE).edit()
                    .putString("recent_orders", serializeOrders(updatedRecentList))
                    .putInt("loyalty_points", newPointsTotal)
                    .apply()
                
                // Reset cart details
                cart.clear()
                cartCustomizations.clear()
                showCheckoutDialog = false
                selectedTab = 1 // Auto-switch to live trackers!
            }
        )
    }
}

// Single food item card view layout (Row styled for quick list scanning)
@Composable
fun FoodMenuRow(
    item: FoodItem,
    currentCount: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("food_item_card_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Stylized Icon representation on round container
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Text(item.iconEmoji, fontSize = 28.sp)
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = item.tag,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.description,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₹${item.price.toInt()}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = item.rating.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Plus/minus counter controls
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (currentCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Decrease count",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = currentCount.toString(),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = onAdd,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase count",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onAdd,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("add_button_${item.id}"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = "ADD",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// Customizer popup bottom dialog
@Composable
fun CustomizerDialog(
    item: FoodItem,
    onDismiss: () -> Unit,
    onConfirm: (spice: String, toppings: List<String>) -> Unit
) {
    var selectedSpice by remember { mutableStateOf("Medium") }
    val selectedToppings = remember { mutableStateListOf<String>() }

    val toppingsOptions = when (item.category) {
        "Chaat Corner" -> listOf("Thick Sev (Bhujia)", "Whipped Sweet Yogurt", "Tangy Chutney Drizzle", "Pomegranate Seeds")
        "Wok Noodles" -> listOf("Extra Green Onions", "Roasted Sesame Seeds", "Stall Spicy Schezwan sauce")
        "Hot Sweets" -> listOf("Slivered Pistachios", "Almond Flakes", "Thick Rabri Topping", "Silver Foil (Vark)")
        else -> listOf("Sev", "Cashew Nuts", "Coriander Mint")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customize Selection",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${item.iconEmoji} ${item.name}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                // Customization: Spice Levels (if relevant to category)
                if (item.category != "Hot Sweets") {
                    Text(
                        text = "🌶️ Select Desi Spice Level",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Mild (Kid Friendly)", "Medium", "Fiery Desi (Hot)").forEach { level ->
                            val isSelected = selectedSpice == level
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedSpice = level },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            ) {
                                Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = level,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Customization: Toppings selection
                Text(
                    text = "🎉 Add Extra Counter Toppings",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    toppingsOptions.forEach { topping ->
                        val isChecked = selectedToppings.contains(topping)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (isChecked) selectedToppings.remove(topping) else selectedToppings.add(topping)
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = {
                                    if (isChecked) selectedToppings.remove(topping) else selectedToppings.add(topping)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = topping, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { onConfirm(selectedSpice, selectedToppings.toList()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("customizer_confirm"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Add Custom Delicacy • ₹${item.price.toInt()}", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

// Checkout Form Sheet representation dialog
@Composable
fun CheckoutDetailsDialog(
    cart: Map<String, Int>,
    cartCustomizations: Map<String, Pair<String, List<String>>>,
    menuItems: List<FoodItem>,
    onAddCount: (String) -> Unit,
    onRemoveCount: (String) -> Unit,
    totalPrice: Double,
    deliveryType: String,
    onDeliveryTypeChange: (String) -> Unit,
    roomNumber: String,
    onRoomChange: (String) -> Unit,
    tableNumber: String,
    onTableChange: (String) -> Unit,
    guestName: String,
    onGuestChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    totalLoyaltyPoints: Int = 0
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Plaza Lobby Dining Form",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                // 🛒 Itemized Basket Cart Summary
                Text(
                    text = "🛒 Basket Item Summary",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cart.forEach { (id, count) ->
                        val matchedItem = menuItems.find { it.id == id }
                        if (matchedItem != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(matchedItem.iconEmoji, fontSize = 18.sp)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = matchedItem.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val custom = cartCustomizations[id]
                                    if (custom != null) {
                                        Text(
                                            text = "Cust: ${custom.first} " + if (custom.second.isNotEmpty()) "• " + custom.second.joinToString(", ") else "",
                                            fontSize = 9.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                // Stepper Count Controls
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                                ) {
                                    IconButton(
                                        onClick = { onRemoveCount(id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Decrease count",
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Text(
                                        text = count.toString(),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    IconButton(
                                        onClick = { onAddCount(id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Increase count",
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "₹${(matchedItem.price * count).toInt()}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                // Selector: Room Delivery Vs Lobby Table
                Text("Where should we dispatch?", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (deliveryType == "Room") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f))
                            .clickable { onDeliveryTypeChange("Room") }
                            .padding(10.dp)
                    ) {
                        RadioButton(selected = deliveryType == "Room", onClick = { onDeliveryTypeChange("Room") })
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("🚪 Room Svc", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (deliveryType == "Room") MaterialTheme.colorScheme.primary else Color.Black)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (deliveryType == "Table") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f))
                            .clickable { onDeliveryTypeChange("Table") }
                            .padding(10.dp)
                    ) {
                        RadioButton(selected = deliveryType == "Table", onClick = { onDeliveryTypeChange("Table") })
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("🛋️ Table Svc", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (deliveryType == "Table") MaterialTheme.colorScheme.primary else Color.Black)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Guest Name input
                Text("Registered Guest Name", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = guestName,
                    onValueChange = onGuestChange,
                    modifier = Modifier.fillMaxWidth().testTag("guest_name_field"),
                    placeholder = { Text("e.g. Mr. Sharma") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Location Details Inputs (Dynamic changes based on selection)
                if (deliveryType == "Room") {
                    Text("Hotel Room Number", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = roomNumber,
                        onValueChange = onRoomChange,
                        modifier = Modifier.fillMaxWidth().testTag("room_number_field"),
                        placeholder = { Text("e.g. 305") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Text("Counter / Table Number", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = tableNumber,
                        onValueChange = onTableChange,
                        modifier = Modifier.fillMaxWidth().testTag("table_number_field"),
                        placeholder = { Text("e.g. Table 6") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Inline Loyalty Point Tracker display
                val earnedPoints = (totalPrice / 10).toInt()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .border(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🏆", fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Zayka Club Benefits",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.tertiary,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "+$earnedPoints PTS",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "This order will add $earnedPoints loyalty points to your account. Your new club balance will be ${totalLoyaltyPoints + earnedPoints} PTS!",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                // Summarized Order Total billing block
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total (incl. service tax):", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("₹${totalPrice.toInt()}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        // Validate
                        if (guestName.isNotBlank() && (roomNumber.isNotBlank() || tableNumber.isNotBlank())) {
                            onComplete()
                        }
                    },
                    enabled = guestName.isNotBlank() && (roomNumber.isNotBlank() || tableNumber.isNotBlank()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("checkout_confirm_cta"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Send to Kitchen Counter", fontWeight = FontWeight.Black, color = Color.White)
                }
            }
        }
    }
}

// Active Kitchen Simulating Screen inside Hotel Fast Floor
@Composable
fun LiveTrackerScreen(
    activeOrder: OrderDetail?,
    menuItems: List<FoodItem>,
    onCancelOrder: () -> Unit
) {
    // Calculate total estimated preparation time in seconds
    val estimatedDurationSeconds = remember(activeOrder) {
        if (activeOrder == null) 120 else {
            val countOfItems = activeOrder.itemsOrdered.sumOf { it.qty }
            // Allocate 45 seconds per item quantity, clamped between 90 and 240 seconds
            (countOfItems * 45).coerceIn(90, 240)
        }
    }

    var timeLeftSeconds by remember { mutableStateOf(estimatedDurationSeconds) }
    var speedMultiplier by remember { mutableStateOf(1) } // 1x or 10x turbo speed
    var currentStatusText by remember { mutableStateOf("Stall Chef checking ingredients...") }
    val scope = rememberCoroutineScope()

    val progressVal = remember(timeLeftSeconds, estimatedDurationSeconds) {
        if (estimatedDurationSeconds <= 0) 1.0f else {
            ((estimatedDurationSeconds - timeLeftSeconds).toFloat() / estimatedDurationSeconds.toFloat()).coerceIn(0.0f, 1.0f)
        }
    }

    // Counter queue active messages matching the busy hotel lobby atmosphere
    val updateTicks = listOf(
        Pair(0.15f, "👨‍🍳 Chef Rohit checked ingredients: Spiced dough ready! • Queue #3"),
        Pair(0.35f, "🔥 Frying fresh hot tikkis & fluffing Golgappas under counters lights... • Queue #3"),
        Pair(0.55f, "🍲 Toss-wok noodles in garlic oil, adding green chilies... • Queue #2"),
        Pair(0.70f, "🍯 Glazing cardamoms & saffron syrups on golden Jalebi web... • Queue #1"),
        Pair(0.85f, "📦 Packing delicacies in hot insulated eco-boxes..."),
        Pair(1.0f, "🚀 Out for Delivery! Waiter Rohit in route • Hot & Fresh!")
    )

    // Launch real time countdown
    LaunchedEffect(activeOrder, estimatedDurationSeconds, speedMultiplier) {
        if (activeOrder != null) {
            // Pick up from current time left or reset if new order
            if (timeLeftSeconds <= 0 || timeLeftSeconds > estimatedDurationSeconds) {
                timeLeftSeconds = estimatedDurationSeconds
            }
            while (timeLeftSeconds > 0) {
                val progress = ((estimatedDurationSeconds - timeLeftSeconds).toFloat() / estimatedDurationSeconds.toFloat())
                // Find matching status text from updateTicks
                val step = updateTicks.find { progress <= it.first } ?: updateTicks.last()
                currentStatusText = step.second
                
                // Tick delay adjusts with multiplier (1x = 1000ms, 10x = 100ms)
                delay(if (speedMultiplier > 1) (1000 / speedMultiplier).toLong() else 1000L)
                timeLeftSeconds--
            }
            currentStatusText = "🚀 Out for Delivery! Waiter Rohit in route • Hot & Fresh!"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (activeOrder == null) {
            // Elegant state placeholder
            Spacer(modifier = Modifier.height(64.dp))
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                Text("🥘", fontSize = 48.sp)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "No live kitchen order active",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Head over to 'Food Menu' tab, select delicious hot street snacks inside Zayka Bistro and order to your Room or Table!",
                fontSize = 13.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
        } else {
            // Active simulated order view
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "LOBBY COUNTER LIVE PROGRESS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Order ${activeOrder.orderId}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        IconButton(onClick = onCancelOrder) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel simulated track", tint = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Countdown time representation
                        Column {
                            Text(
                                text = "ESTIMATED PREPARATION TIME",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                letterSpacing = 0.5.sp
                            )
                            val minutes = timeLeftSeconds / 60
                            val seconds = timeLeftSeconds % 60
                            val timeFormatted = "%02d:%02d".format(minutes, seconds)
                            
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (timeLeftSeconds > 0) "⏱️ $timeFormatted" else "🎉 READY!",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (timeLeftSeconds > 0) MaterialTheme.colorScheme.primary else Color(0xFF10B981)
                                )
                                if (timeLeftSeconds > 0) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "remaining",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }

                        // Speed Booster Controls
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    speedMultiplier = if (speedMultiplier == 1) 10 else 1
                                }
                                .background(
                                    if (speedMultiplier > 1) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (speedMultiplier > 1) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (speedMultiplier > 1) "⚡ Turbo 10x" else "🐢 Normal 1x",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (speedMultiplier > 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Simulated Progress Meter
                    LinearProgressIndicator(
                        progress = { progressVal },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(MaterialTheme.colorScheme.secondary, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = currentStatusText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                    // Deliver destination block
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Registered Host Guest", fontSize = 11.sp, color = Color.Gray)
                            Text(activeOrder.guestName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Delivery Target", fontSize = 11.sp, color = Color.Gray)
                            Text(
                                text = if (activeOrder.deliveryMode == "Room") "🚪 ${activeOrder.targetLocation}" else "🛋️ ${activeOrder.targetLocation}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                    // List items in active preparing order
                    Text("Summary of preparing food:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier
                            .heightIn(max = 130.dp)
                            .fillMaxWidth()
                    ) {
                        items(activeOrder.itemsOrdered) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row {
                                        Text("${item.qty}x ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(item.name, fontWeight = FontWeight.Medium)
                                    }
                                    if (item.customSpice.contains("Mild") || item.customSpice.contains("Fiery") || item.toppings.isNotEmpty()) {
                                        Text(
                                            text = "Cust: ${item.customSpice} " + if (item.toppings.isNotEmpty()) "• " + item.toppings.joinToString(", ") else "",
                                            fontSize = 9.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                                Text("₹${(item.qty * item.rate).toInt()}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bill Total:", fontWeight = FontWeight.Bold)
                        Text("₹${activeOrder.totalBill.toInt()}", fontWeight = FontWeight.Black, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Add decorative Atmosphere description to track the busy shop
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("💡", fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Enjoy the lively music at the lobby or watch the chefs package delicacies directly from the front hotel counter lobby showcase!",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

// Data holder classes for simulation orders
data class OrderDetail(
    val orderId: String,
    val guestName: String,
    val deliveryMode: String,
    val targetLocation: String,
    val itemsOrdered: List<OrderItem>,
    val totalBill: Double
)

data class OrderItem(
    val name: String,
    val qty: Int,
    val rate: Double,
    val customSpice: String,
    val toppings: List<String>
)

// Helper methods to serialize/deserialize recent orders for persistent storage in SharedPreferences
fun serializeOrders(orders: List<OrderDetail>): String {
    return orders.joinToString("$$") { order ->
        val itemsStr = order.itemsOrdered.joinToString("##") { item ->
            "${item.name}||${item.qty}||${item.rate}||${item.customSpice}||${item.toppings.joinToString(",")}"
        }
        "${order.orderId}||${order.guestName}||${order.deliveryMode}||${order.targetLocation}||${order.totalBill}||$itemsStr"
    }
}

fun deserializeOrders(data: String): List<OrderDetail> {
    if (data.isBlank()) return emptyList()
    try {
        return data.split("$$").map { orderData ->
            val parts = orderData.split("||")
            val orderId = parts[0]
            val guestName = parts[1]
            val deliveryMode = parts[2]
            val targetLocation = parts[3]
            val totalBill = parts[4].toDoubleOrNull() ?: 0.0
            val itemsPart = parts.getOrNull(5) ?: ""
            val items = if (itemsPart.isBlank()) emptyList() else itemsPart.split("##").map { itemData ->
                val ip = itemData.split("||")
                val name = ip[0]
                val qty = ip.getOrNull(1)?.toIntOrNull() ?: 1
                val rate = ip.getOrNull(2)?.toDoubleOrNull() ?: 0.0
                val customSpice = ip.getOrNull(3) ?: "Medium"
                val toppings = ip.getOrNull(4)?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
                OrderItem(name, qty, rate, customSpice, toppings)
            }
            OrderDetail(orderId, guestName, deliveryMode, targetLocation, items, totalBill)
        }
    } catch (e: Exception) {
        return emptyList()
    }
}
