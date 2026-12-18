package fr.motsfleches.app.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import fr.motsfleches.app.BuildConfig
import fr.motsfleches.core.Theme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Ce qui est gratuit et ce qui demande Premium. */
object Access {
    /** Grilles gratuites par jour (la grille du jour ne compte pas). */
    const val FREE_PER_DAY = 5
    val FREE_THEMES = setOf<Theme?>(null, Theme.CULTURE, Theme.ADOS)

    fun levelFree(level: Int) = level <= 2
    fun themeFree(theme: Theme?) = theme in FREE_THEMES
    fun gridFree(level: Int, theme: Theme?) = levelFree(level) && themeFree(theme)
}

data class PremiumState(
    val premium: Boolean = false,
    /** Prix affiché par Google Play (ex. « 3,99 € »), null tant qu'il n'est pas connu. */
    val price: String? = null,
    /** Faux si Google Play n'est pas joignable (pas de réseau, appli hors Play Store…). */
    val storeReady: Boolean = false,
)

/**
 * Achat unique « premium » via Google Play Billing. L'état est gardé sur le téléphone pour
 * fonctionner hors ligne, puis revérifié auprès de Google Play dès que possible.
 * Les APK de test (debug) sont Premium d'office, pour que les testeurs voient tout.
 */
class PremiumManager(context: Context) {
    private val prefs = context.getSharedPreferences("premium", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(PremiumState(premium = BuildConfig.DEBUG || prefs.getBoolean("premium", false)))
    val state: StateFlow<PremiumState> = _state.asStateFlow()

    /** Raison pour laquelle on propose Premium (affichée par l'écran d'accueil), null sinon. */
    private val _offer = MutableStateFlow<String?>(null)
    val offer: StateFlow<String?> = _offer.asStateFlow()
    fun showOffer(reason: String) { _offer.value = reason }
    fun dismissOffer() { _offer.value = null }

    val isPremium get() = _state.value.premium

    private var details: ProductDetails? = null

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener { result, purchases -> if (result.responseCode == BillingClient.BillingResponseCode.OK) handle(purchases.orEmpty()) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun connect() {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) return
                _state.update { it.copy(storeReady = true) }
                loadProduct()
                restore()
            }

            override fun onBillingServiceDisconnected() {
                _state.update { it.copy(storeReady = false) }
            }
        })
    }

    private fun loadProduct() {
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRODUCT_ID)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build(),
            ),
        ).build()
        client.queryProductDetailsAsync(params) { result, list ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            val product = list.productDetailsList.firstOrNull() ?: return@queryProductDetailsAsync
            details = product
            _state.update { it.copy(price = product.oneTimePurchaseOfferDetails?.formattedPrice) }
        }
    }

    /** Revérifie les achats (bouton « Restaurer mon achat », au lancement et au retour dans l'appli,
     *  par exemple après avoir utilisé un code promo dans le Play Store). */
    fun restore() {
        if (!_state.value.storeReady) return
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) handle(purchases)
        }
    }

    /** Ouvre la fenêtre de paiement Google Play. Renvoie false si l'achat n'est pas possible pour l'instant. */
    fun buy(activity: Activity): Boolean {
        val product = details ?: run { if (_state.value.storeReady) loadProduct() else connect(); return false }
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).build()),
        ).build()
        return client.launchBillingFlow(activity, params).responseCode == BillingClient.BillingResponseCode.OK
    }

    private fun handle(purchases: List<Purchase>) {
        @Suppress("DEPRECATION")
        val owned = purchases.filter { PRODUCT_ID in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
        owned.filter { !it.isAcknowledged }.forEach { p ->
            // Un achat non confirmé sous 3 jours est remboursé automatiquement par Google.
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) {}
        }
        if (owned.isNotEmpty()) setPremium(true)
    }

    private fun setPremium(value: Boolean) {
        prefs.edit().putBoolean("premium", value).apply()
        _state.update { it.copy(premium = BuildConfig.DEBUG || value) }
        if (value) _offer.value = null
    }

    companion object {
        /** Identifiant du produit à créer dans la Play Console (Monétiser > Produits intégrés). */
        const val PRODUCT_ID = "premium"
    }
}

/** Vérifie si une grille peut être créée sans Premium ; renvoie la raison du refus, sinon null. */
class Gate(private val repo: fr.motsfleches.app.data.PuzzleRepository, private val premium: PremiumManager) {
    suspend fun refusal(level: Int, theme: Theme?, existingId: String? = null): String? {
        if (premium.isPremium) return null
        if (existingId != null && repo.exists(existingId)) return null
        if (!Access.levelFree(level)) return "Les niveaux 3 (Difficile) et 4 (Expert) font partie de Premium."
        if (!Access.themeFree(theme)) return "Le thème ${theme?.emoji} ${theme?.label} fait partie de Premium."
        if (repo.generatedToday() >= Access.FREE_PER_DAY) {
            return "Tu as joué tes ${Access.FREE_PER_DAY} grilles gratuites d'aujourd'hui. Reviens demain " +
                "(la grille du jour reste gratuite), ou passe Premium pour jouer sans limite."
        }
        return null
    }

    /** Comme [refusal], mais affiche directement l'offre Premium en cas de refus. */
    suspend fun check(level: Int, theme: Theme?, existingId: String? = null): Boolean {
        val reason = refusal(level, theme, existingId) ?: return true
        premium.showOffer(reason)
        return false
    }
}
