package amba.dojo.pulse.market

import androidx.lifecycle.ViewModel
import amba.dojo.pulse.market.data.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One line in the shopping cart. */
data class CartEntry(
    val product: Product,
    val quantity: Int
)

class MarketViewModel : ViewModel() {

    // ── Catalogue ─────────────────────────────────────────────────────────────
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    // ── Cart ──────────────────────────────────────────────────────────────────
    private val _cart = MutableStateFlow<List<CartEntry>>(emptyList())
    val cart: StateFlow<List<CartEntry>> = _cart.asStateFlow()

    /** Total number of individual units in cart. */
    val cartCount: Int get() = _cart.value.sumOf { it.quantity }

    /** Cart subtotal in Rupiah (before discounts). */
    val cartSubtotal: Int get() = _cart.value.sumOf { (it.product.price * it.quantity).toInt() }

    init {
        fetchProducts()
    }

    // ── Cart operations ───────────────────────────────────────────────────────

    fun addToCart(product: Product) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            current[idx] = current[idx].copy(quantity = current[idx].quantity + 1)
        } else {
            current += CartEntry(product, 1)
        }
        _cart.value = current
    }

    fun removeFromCart(productId: String) {
        _cart.value = _cart.value.filter { it.product.id != productId }
    }

    fun updateQuantity(productId: String, newQty: Int) {
        if (newQty <= 0) { removeFromCart(productId); return }
        _cart.value = _cart.value.map {
            if (it.product.id == productId) it.copy(quantity = newQty) else it
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    // ── Catalogue fetch ───────────────────────────────────────────────────────

    private fun fetchProducts() {
        _products.value = listOf(
            Product("1", "DojoPulse Pro Striking Gloves 14oz",  "Gloves",     689_000.0, null,      "url_gambar", 4.9, 142, "BEST SELLER"),
            Product("2", "Smart Biometric Combat Wraps",         "Wraps",      189_000.0, null,      "url_gambar", 4.8,  89, "AI VISION MARKER"),
            Product("3", "DojoPulse Compression Rashguard",      "Apparel",    329_000.0, 420_000.0, "url_gambar", 4.7,  61, null),
            Product("4", "Full-Face Training Headgear",          "Protection", 549_000.0, null,      "url_gambar", 4.6,  38, null)
        )
    }
}
