package amba.dojo.pulse.market

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import amba.dojo.pulse.market.data.Product
import amba.dojo.pulse.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun MarketScreen(
    viewModel: MarketViewModel = viewModel(),
    onNavigate: (String) -> Unit = {},
    onOpenCart: () -> Unit = {}
) {
    val products by viewModel.products.collectAsState()
    val cart     by viewModel.cart.collectAsState()

    var selectedCategory by remember { mutableStateOf("All") }
    var isSearchVisible  by remember { mutableStateOf(false) }
    var searchQuery      by remember { mutableStateOf("") }

    val filteredProducts = remember(products, selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        products.filter { product ->
            val matchCat   = selectedCategory == "All" || product.category.equals(selectedCategory, ignoreCase = true)
            val matchQuery = q.isEmpty() ||
                product.name.contains(q, ignoreCase = true) ||
                product.category.contains(q, ignoreCase = true) ||
                product.badge?.contains(q, ignoreCase = true) == true
            matchCat && matchQuery
        }
    }

    // ids currently in cart for fast lookup
    val cartIds = remember(cart) { cart.map { it.product.id }.toSet() }

    Scaffold(
        containerColor = Dojo.Bg,
        bottomBar = { DojoBottomBar("market", onNavigate) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    TopSection(
                        cartCount       = viewModel.cartCount,
                        isSearchActive  = isSearchVisible,
                        onToggleSearch  = {
                            isSearchVisible = !isSearchVisible
                            if (!isSearchVisible) searchQuery = ""
                        }
                    )
                }

                // Search bar
                item {
                    AnimatedVisibility(visible = isSearchVisible) {
                        MarketSearchBar(
                            query        = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onClear       = {
                                if (searchQuery.isNotEmpty()) searchQuery = ""
                                else isSearchVisible = false
                            }
                        )
                    }
                }

                // Category pills
                item {
                    CategoryPills(
                        selectedCategory  = selectedCategory,
                        onCategorySelected = { selectedCategory = it }
                    )
                }

                // Promo banner
                item { PromoBanner() }

                // Section label
                item {
                    Text(
                        text        = "OFFICIAL STRIKING GEAR",
                        color       = Dojo.Text,
                        fontFamily  = Dojo.Mono,
                        fontSize    = 12.sp,
                        fontWeight  = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier    = Modifier.padding(vertical = 4.dp)
                    )
                }

                // Product list
                if (filteredProducts.isEmpty()) {
                    item {
                        DojoCard(padding = 20.dp) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("No matching gear found", color = Dojo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                MonoLabel(
                                    text = if (searchQuery.isNotBlank()) "No results for \"${searchQuery.trim()}\"" else "Try another category",
                                    size = 10, color = Dojo.Muted
                                )
                                if (searchQuery.isNotBlank() || selectedCategory != "All") {
                                    Text(
                                        text = "CLEAR FILTERS",
                                        color = Dojo.CyanSoft,
                                        fontFamily = Dojo.Mono,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { searchQuery = ""; selectedCategory = "All" }.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(filteredProducts, key = { it.id }) { product ->
                        ProductCard(
                            product      = product,
                            inCart       = product.id in cartIds,
                            cartQty      = cart.find { it.product.id == product.id }?.quantity ?: 0,
                            onAddToCart  = { viewModel.addToCart(product) },
                            onIncrement  = { viewModel.updateQuantity(product.id, (cart.find { it.product.id == product.id }?.quantity ?: 0) + 1) },
                            onDecrement  = { viewModel.updateQuantity(product.id, (cart.find { it.product.id == product.id }?.quantity ?: 1) - 1) }
                        )
                    }
                }

                item { MemberBenefits() }
            }

            // Floating cart bar — only visible when cart is non-empty
            if (cart.isNotEmpty()) {
                CartPreviewBar(
                    cartCount    = viewModel.cartCount,
                    cartSubtotal = viewModel.cartSubtotal,
                    onOpenCart   = onOpenCart,
                    modifier     = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp, start = 16.dp, end = 16.dp)
                )
            }
        }
    }
}

// ─── Top Section ─────────────────────────────────────────────────────────────

@Composable
fun TopSection(
    cartCount: Int = 0,
    isSearchActive: Boolean = false,
    onToggleSearch: () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Dojo Market", color = Dojo.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            MonoLabel("Official Equipment & Telemetry Gear", size = 10)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Cart badge
            if (cartCount > 0) {
                Box(contentAlignment = Alignment.TopEnd) {
                    IconBadge(icon = Icons.Default.ShoppingCart, size = 36.dp, onClick = {})
                    Box(
                        modifier = Modifier
                            .offset(x = 2.dp, y = (-2).dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Dojo.Red),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$cartCount", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            IconBadge(
                icon    = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                size    = 36.dp,
                onClick = onToggleSearch
            )
        }
    }
}

// ─── Search bar ───────────────────────────────────────────────────────────────

@Composable
fun MarketSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Dojo.Surface)
            .border(1.dp, if (isFocused) Dojo.CyanSoft else Dojo.Border, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, null, tint = if (isFocused) Dojo.CyanSoft else Dojo.Muted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value        = query,
            onValueChange = onQueryChange,
            singleLine   = true,
            textStyle    = TextStyle(color = Dojo.Text, fontSize = 12.sp, fontFamily = Dojo.Mono),
            cursorBrush  = SolidColor(Dojo.CyanSoft),
            modifier     = Modifier.weight(1f).onFocusChanged { isFocused = it.isFocused },
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty() && !isFocused) MonoLabel("Search gear, wraps, gloves...", size = 12)
                    inner()
                }
            }
        )
        if (query.isNotEmpty()) {
            Icon(Icons.Default.Close, "Clear", tint = Dojo.Muted, modifier = Modifier.size(16.dp).clickable { onClear() })
        }
    }
}

// ─── Category pills ───────────────────────────────────────────────────────────

@Composable
fun CategoryPills(selectedCategory: String = "All", onCategorySelected: (String) -> Unit = {}) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(listOf("All", "Gloves", "Wraps", "Apparel", "Protection")) { cat ->
            DojoChip(
                text     = cat,
                selected = cat.equals(selectedCategory, ignoreCase = true),
                onClick  = { onCategorySelected(cat) }
            )
        }
    }
}

// ─── Promo banner ─────────────────────────────────────────────────────────────

@Composable
fun PromoBanner() {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFF0A2A3B), Color(0xFF060A12))))
            .border(1.dp, Dojo.Red.copy(alpha = 0.5f), shape)
            .padding(16.dp)
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                DojoTag("SPECIAL OFFER", color = Dojo.Red)
                MonoLabel("20% OFF", size = 10, color = Dojo.Amber, bold = true)
            }
            Spacer(Modifier.height(8.dp))
            Text("AI VISION MARKER GEAR", color = Dojo.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            MonoLabel("Upgrade combat wraps with embedded vision tracking markers.", size = 10, color = Dojo.Muted)
        }
    }
}

// ─── Product Card — with dynamic add-to-cart / quantity control ───────────────

@Composable
fun ProductCard(
    product: Product,
    inCart: Boolean = false,
    cartQty: Int = 0,
    onAddToCart: () -> Unit = {},
    onIncrement: () -> Unit = {},
    onDecrement: () -> Unit = {}
) {
    // Animate a quick "pop" when item is first added
    var added by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (added) 1.15f else 1f,
        animationSpec = tween(150),
        label = "cartBtnScale"
    )
    LaunchedEffect(inCart) { if (inCart) { added = true; delay(200); added = false } }

    DojoCard(padding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Product info
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonoLabel(product.category.uppercase(), size = 9, color = Dojo.Muted)
                    if (product.badge != null) {
                        Spacer(Modifier.width(8.dp))
                        DojoTag(product.badge, color = Dojo.Amber)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(product.name, color = Dojo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Dojo.Amber, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    MonoLabel("${product.rating} (${product.reviewsCount})", size = 9)
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Rp %,d".format(product.price.toLong()).replace(',', '.'),
                        color = Dojo.Red, fontFamily = Dojo.Mono, fontSize = 14.sp, fontWeight = FontWeight.Bold
                    )
                    if (product.originalPrice != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Rp %,d".format(product.originalPrice.toLong()).replace(',', '.'),
                            color = Dojo.Muted, fontFamily = Dojo.Mono, fontSize = 11.sp,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Cart control: add button OR inline qty stepper
            if (!inCart) {
                // ADD TO CART button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(Dojo.Red)
                        .clickable { onAddToCart() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AddShoppingCart, "Add to Cart", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            } else {
                // Inline qty stepper  –/qty/+
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .background(Dojo.Surface, RoundedCornerShape(20.dp))
                        .border(1.dp, Dojo.CyanSoft.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Decrement (remove from cart when reaches 0)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (cartQty == 1) Color(0xFF3B1A1A) else Dojo.Surface)
                            .clickable { onDecrement() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (cartQty == 1) Icons.Default.Close else Icons.Default.Remove,
                            "Decrease",
                            tint = if (cartQty == 1) Dojo.Red else Dojo.Text,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        "$cartQty",
                        color = Dojo.Text,
                        fontFamily = Dojo.Mono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    // Increment
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Dojo.Red)
                            .clickable { onIncrement() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, "Increase", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // "Added to cart" indicator strip
        if (inCart) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Dojo.CyanSoft.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Check, null, tint = Dojo.CyanSoft, modifier = Modifier.size(12.dp))
                Text("In cart · $cartQty unit", color = Dojo.CyanSoft, fontFamily = Dojo.Mono, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ─── Member benefits ──────────────────────────────────────────────────────────

@Composable
fun MemberBenefits() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MonoLabel("MEMBER ADVANTAGES", size = 10, bold = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BenefitItem(Icons.Default.Verified,      "AI Calibrated", "Telemetry ready",  Modifier.weight(1f))
            BenefitItem(Icons.Default.Shield,         "Pro Grade",     "Impact tested",    Modifier.weight(1f))
            BenefitItem(Icons.Default.LocalShipping,  "Fast Ship",     "Free > Rp 500k",  Modifier.weight(1f))
        }
    }
}

@Composable
private fun BenefitItem(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier) {
    DojoCard(modifier = modifier, padding = 10.dp) {
        Icon(icon, null, tint = Dojo.Red, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(6.dp))
        Text(title,    color = Dojo.Text,  fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        MonoLabel(subtitle, size = 8)
    }
}

// ─── Floating cart bar ────────────────────────────────────────────────────────

@Composable
fun CartPreviewBar(
    cartCount: Int = 0,
    cartSubtotal: Int = 0,
    onOpenCart: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(Dojo.Surface)
            .border(1.dp, Dojo.Red, shape)
            .clickable { onOpenCart() }
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Cart icon with count badge
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(Icons.Default.ShoppingCart, null, tint = Dojo.Red, modifier = Modifier.size(22.dp))
                if (cartCount > 0) {
                    Box(
                        modifier = Modifier
                            .offset(x = 4.dp, y = (-4).dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Dojo.Red),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$cartCount", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Column {
                Text("Shopping Cart", color = Dojo.Text, fontFamily = Dojo.Mono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (cartSubtotal > 0) {
                    Text(
                        "Rp %,d".format(cartSubtotal).replace(',', '.'),
                        color = Dojo.CyanSoft,
                        fontFamily = Dojo.Mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Button(
            onClick = onOpenCart,
            colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text("CHECKOUT", color = Color.White, fontFamily = Dojo.Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ─── Legacy alias kept so CartPreview call sites in MainActivity still compile ─
@Composable
fun CartPreview(
    onCheckoutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    CartPreviewBar(onOpenCart = onCheckoutClick, modifier = modifier)
}
