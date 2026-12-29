package ru.moemenyu.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.core.content.FileProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import ru.moemenyu.app.BuildConfig
import ru.moemenyu.app.MoeMenuApp
import ru.moemenyu.app.data.Allergens
import ru.moemenyu.app.data.AnalyticsEvents
import ru.moemenyu.app.data.AppNotification
import ru.moemenyu.app.data.Appliances
import ru.moemenyu.app.data.Avatars
import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.Catalog
import ru.moemenyu.app.data.CatalogLoader
import ru.moemenyu.app.data.CommunityComment
import ru.moemenyu.app.data.CommunityIdea
import ru.moemenyu.app.data.CommunityRepository
import ru.moemenyu.app.data.CommunityUnavailableException
import ru.moemenyu.app.data.Cuisines
import ru.moemenyu.app.data.Diet
import ru.moemenyu.app.data.Dislikes
import ru.moemenyu.app.data.DoneIdea
import ru.moemenyu.app.data.FirebaseCommunityRepository
import ru.moemenyu.app.data.IdeaAlreadySubmittedException
import ru.moemenyu.app.data.IdeaStatus
import ru.moemenyu.app.data.Ingredient
import ru.moemenyu.app.data.MagnetMeta
import ru.moemenyu.app.data.MagnetRulesLoader
import ru.moemenyu.app.data.MagnitClient
import ru.moemenyu.app.data.MagnitItem
import ru.moemenyu.app.data.MagnitPriceStore
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.MoeAnalytics
import ru.moemenyu.app.data.NicknameTakenException
import ru.moemenyu.app.data.Pantry
import ru.moemenyu.app.data.PersistedState
import ru.moemenyu.app.data.PickedProduct
import ru.moemenyu.app.data.PinnedMeals
import ru.moemenyu.app.data.PlannedSlot
import ru.moemenyu.app.data.Product
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.data.Recipe
import ru.moemenyu.app.data.RuleMatcher
import ru.moemenyu.app.data.UpdateChecker
import ru.moemenyu.app.data.UpdateDownloader
import ru.moemenyu.app.data.UpdateInfo
import ru.moemenyu.app.data.UpdateRepository
import ru.moemenyu.app.data.UserIdentity
import ru.moemenyu.app.data.UserStore
import ru.moemenyu.app.data.WeekPlan
import ru.moemenyu.app.domain.IdeaRules
import ru.moemenyu.app.domain.MenuGenerator
import ru.moemenyu.app.domain.PantryVoiceParser
import ru.moemenyu.app.domain.PantryVoiceResult
import ru.moemenyu.app.domain.TodayPlan
import ru.moemenyu.app.domain.Weeks
import ru.moemenyu.app.voice.TinyAsr
import ru.moemenyu.app.voice.VoiceModelManager
import ru.moemenyu.app.voice.VoiceRecorder
import kotlin.random.Random

sealed interface Screen {
    data object Welcome : Screen
    data object Onboarding : Screen
    data class Main(val tab: Int = 0) : Screen
    data class Recipe(val recipeId: String, val day: Int? = null, val mealType: String? = null) : Screen
    data class Cooking(val recipeId: String) : Screen
    data class RecipePicker(val day: Int, val mealType: String) : Screen
    data object Budget : Screen
    data object Stock : Screen
    data object Week : Screen
    data object Notifications : Screen
}

object Tabs {
    const val TODAY = 0
    const val CART = 1
    const val FAVORITES = 2
    const val IDEAS = 3
    const val PROFILE = 4

    /** Kept as an alias so older call sites that meant "the main menu tab" compile. */
    const val MENU = TODAY
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val baseCatalog: Catalog = loadCatalog(app)
    private val rules: Map<String, RuleMatcher.Rule> = loadRules(app)
    private val store = UserStore(app)
    private val priceStore = MagnitPriceStore(app)
    private val analytics = (app as? MoeMenuApp)?.analytics ?: MoeAnalytics(app)

    /** Current catalog: bundled snapshot + last live prices from magnit.ru (if any). */
    var catalog by mutableStateOf(baseCatalog)
        private set
    private var generator = MenuGenerator(baseCatalog)
    val catalogData: Catalog get() = catalog

    var profile by mutableStateOf<Profile?>(null)
        private set
    var plan by mutableStateOf<WeekPlan?>(null)
        private set
    var cart by mutableStateOf<Cart?>(null)
        private set
    var favorites by mutableStateOf<Set<String>>(emptySet())
        private set
    var checked by mutableStateOf<Set<String>>(emptySet())
        private set

    /** User's choices in the shopping list: ingredientId -> productId. */
    var productChoices by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /** Cooking mode progress: recipeId -> completed step indices. */
    var cookingProgress by mutableStateOf<Map<String, Set<Int>>>(emptyMap())
        private set

    /** Pinned dishes per slot: "day:mealType" -> recipeId. */
    var pinnedMeals by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /** Community identity (nickname + preset avatar). Local copy, synced to Firestore on save. */
    var identity by mutableStateOf(UserIdentity())
        private set
    var identitySaving by mutableStateOf(false)
        private set
    var identityError by mutableStateOf<String?>(null)
        private set

    // Community ideas board (Firestore: anonymous auth, one idea per week, likes)
    private val community: CommunityRepository by lazy { FirebaseCommunityRepository(app) }
    var ideasWeekId by mutableStateOf(Weeks.weekId())
        private set
    var ideas by mutableStateOf<List<CommunityIdea>>(emptyList())
        private set
    var doneIdeas by mutableStateOf<List<DoneIdea>>(emptyList())
        private set
    var previousWinner by mutableStateOf<CommunityIdea?>(null)
        private set
    var previousWinnerWeekId by mutableStateOf(Weeks.previousWeekId())
        private set
    var ideasLoading by mutableStateOf(false)
        private set
    var ideasLoaded by mutableStateOf(false)
        private set
    var ideasError by mutableStateOf<String?>(null)
        private set
    var ideasSubmitting by mutableStateOf(false)
        private set
    var communityUid by mutableStateOf<String?>(null)
        private set
    var likesInFlight by mutableStateOf<Set<String>>(emptySet())
        private set
    var commentsByIdea by mutableStateOf<Map<String, List<CommunityComment>>>(emptyMap())
        private set
    var commentsLoading by mutableStateOf<Set<String>>(emptySet())
        private set
    var commentSubmitting by mutableStateOf<Set<String>>(emptySet())
        private set
    var notifications by mutableStateOf<List<AppNotification>>(emptyList())
        private set
    var notificationsLoading by mutableStateOf(false)
        private set
    var notificationsError by mutableStateOf<String?>(null)
        private set
    val unreadNotifications: Int get() = notifications.count { !it.read }
    private var ideasLoadJob: Job? = null

    var screen by mutableStateOf<Screen>(Screen.Welcome)
        private set
    private val backStack = mutableStateListOf<Screen>()
    private var lastTrackedScreen: String? = null
    private var activityResumed = false

    // Onboarding / editing
    var editing by mutableStateOf(false)
        private set
    var onboardingStep by mutableStateOf(0)
        private set
    var draft by mutableStateOf(Profile())
        private set
    var onboardingError by mutableStateOf<String?>(null)

    // UI-only state
    var selectedDay by mutableStateOf(0)
    var message by mutableStateOf<String?>(null)
    var showResetDialog by mutableStateOf(false)

    // Voice input for "Что есть дома" (TinyASR, offline)
    var voiceBusy by mutableStateOf(false)
        private set
    var voiceStage by mutableStateOf<String?>(null)
        private set
    var voiceResult by mutableStateOf<PantryVoiceResult?>(null)
        private set

    // Update check (GitHub Releases) — the only network feature, can be disabled in Profile
    private val updateRepository = UpdateRepository()
    var updateInfo by mutableStateOf<UpdateInfo?>(null)
        private set
    var updateChecking by mutableStateOf(false)
        private set
    var lastUpdateCheck by mutableStateOf<String?>(null)
        private set
    var skippedUpdateVersion by mutableStateOf<String?>(null)
        private set
    val currentVersionName: String get() = BuildConfig.VERSION_NAME

    // In-app APK download & install state
    var updateDownloading by mutableStateOf(false)
        private set
    /** 0..1 when total size is known, -1f when indeterminate. */
    var updateDownloadProgress by mutableStateOf(0f)
        private set
    var updateDownloadError by mutableStateOf<String?>(null)
        private set
    var updateDownloadedVersion by mutableStateOf<String?>(null)
        private set
    private var updateDownloadedPath: String? = null
    private var updateDownloadJob: Job? = null

    // Live prices & promos from magnit.ru (webgate API)
    var magnitMeta by mutableStateOf<MagnetMeta?>(baseCatalog.meta)
        private set
    var magnitRefreshing by mutableStateOf(false)
        private set
    var magnitProgress by mutableStateOf(0)
        private set
    var magnitTotal by mutableStateOf(0)
        private set
    var magnitRefreshError by mutableStateOf<String?>(null)
        private set
    private var autoRefreshTried = false

    private val rng = Random(System.currentTimeMillis())
    private val allergenIds = Allergens.options.map { it.id }.toSet()
    private val dislikeIds = Dislikes.options.map { it.id }.toSet()
    private val dietIds = Diet.options.map { it.id }.toSet()
    private val pantryIds = Pantry.ids.toSet()

    init {
        val persisted = store.load()
        analytics.setEnabled(persisted.profile?.analyticsEnabled ?: true)
        identity = persisted.identity
        productChoices = persisted.productChoices.filterKeys { it in baseCatalog.ingredientById }
        cookingProgress = persisted.cookingProgress.filterKeys { it in baseCatalog.recipeById }
        pinnedMeals = persisted.pinnedMeals.filter { (key, recipeId) ->
            PinnedMeals.parse(key) != null && recipeId in baseCatalog.recipeById
        }
        skippedUpdateVersion = persisted.skippedUpdateVersion
        applyInitialCatalog()
        restore(persisted)
        analytics.track(AnalyticsEvents.appOpen())
        checkForUpdatesOnStart()
        maybeAutoRefreshMagnitPrices()
        if (identity.hasNickname) loadNotifications()
    }

    // ------------------------------ Bootstrap -------------------------------

    private fun loadCatalog(context: Context): Catalog {
        val assets = context.assets
        fun read(name: String): String = assets.open("catalog/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val meta = runCatching { read("magnet_meta.json") }.getOrNull()
        val alternatives = runCatching { read("product_alternatives.json") }.getOrNull()
        return CatalogLoader.parse(
            read("departments.json"), read("ingredients.json"),
            read("products.json"), read("recipes.json"), meta, alternatives,
        )
    }

    private fun loadRules(context: Context): Map<String, RuleMatcher.Rule> = runCatching {
        val text = context.assets.open("catalog/magnit_rules.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        MagnetRulesLoader.parse(text)
    }.getOrDefault(emptyMap())

    /** Applies the last live snapshot (if it exists) and the user's product choices before restoring the plan. */
    private fun applyInitialCatalog() {
        val snapshot = priceStore.load()
        val validSaved = snapshot?.takeIf { snap -> snap.alternatives.keys.count { it in baseCatalog.ingredientById } >= 30 }
        val meta = validSaved?.meta?.copy(live = true) ?: baseCatalog.meta
        val savedAlts = validSaved?.alternatives ?: emptyMap()
        catalog = buildCatalog(baseCatalog, meta, savedAlts, productChoices)
        generator = MenuGenerator(catalog)
        magnitMeta = meta
    }

    /**
     * Builds the effective catalog: alternatives from [savedAlternatives] override the baked
     * ones per ingredient, and the currently used product is the user's choice (or the default).
     */
    private fun buildCatalog(
        base: Catalog,
        meta: MagnetMeta?,
        savedAlternatives: Map<String, List<Product>>,
        choices: Map<String, String>,
    ): Catalog {
        val effective = LinkedHashMap<String, List<Product>>()
        for (ingredient in base.ingredients) {
            if (ingredient.staple) continue
            val options = savedAlternatives[ingredient.id]?.takeIf { it.isNotEmpty() }
                ?: base.alternatives[ingredient.id]?.takeIf { it.isNotEmpty() }
                ?: listOfNotNull(base.productByIngredient[ingredient.id])
            if (options.isNotEmpty()) effective[ingredient.id] = options
        }
        val products = base.products.map { p ->
            if (base.ingredientById[p.ingredientId]?.staple == true) p
            else {
                val options = effective[p.ingredientId]
                val chosen = options?.firstOrNull { it.productId.isNotBlank() && it.productId == choices[p.ingredientId] }
                chosen ?: options?.firstOrNull() ?: p
            }
        }
        return base.withProducts(products, meta, effective)
    }

    /** Remembers the user's product for an ingredient and recalculates cart, budget and recipe costs. */
    fun chooseProduct(ingredientId: String, productId: String) {
        val options = catalog.optionsFor(ingredientId)
        val chosen = options.firstOrNull { it.productId == productId } ?: return
        if (catalog.productByIngredient[ingredientId]?.productId == chosen.productId) return
        val newCatalog = catalog.selectProduct(ingredientId, productId)
        if (newCatalog === catalog) return
        val newChoices = productChoices.toMutableMap()
        val isDefault = options.firstOrNull()?.productId == chosen.productId
        if (isDefault) newChoices.remove(ingredientId)
        else if (chosen.productId.isNotBlank()) newChoices[ingredientId] = chosen.productId
        productChoices = newChoices
        applyCatalog(newCatalog)
        message = "Товар заменён: «${chosen.title}»"
        analytics.track(AnalyticsEvents.productSwapped(ingredientId, options.size, restoredDefault = isDefault))
    }

    /** Returns the ingredient to its default product (the first option for the ingredient). */
    fun resetProductChoice(ingredientId: String) {
        val options = catalog.optionsFor(ingredientId)
        val defaultProduct = options.firstOrNull() ?: return
        if (catalog.productByIngredient[ingredientId]?.productId == defaultProduct.productId) return
        chooseProduct(ingredientId, defaultProduct.productId)
    }

    // ------------------------------ Analytics -------------------------------

    /** Turning analytics off shows a confirmation in Profile; here the choice is saved and applied at once. */
    fun setAnalyticsEnabled(value: Boolean) {
        val p = profile ?: return
        if (p.analyticsEnabled == value) return
        profile = p.copy(analyticsEnabled = value)
        analytics.setEnabled(value)
        persist()
    }

    /** Called from MainActivity so the first screen_view is logged only once the UI is in foreground. */
    fun onActivityResumed() {
        activityResumed = true
        trackScreen()
    }

    fun onActivityPaused() {
        activityResumed = false
    }

    /** Logs screen_view for the current screen once per transition (called from Compose root). */
    fun trackScreen() {
        if (!activityResumed) return
        val name = screenName(screen)
        if (name == lastTrackedScreen) return
        lastTrackedScreen = name
        analytics.track(AnalyticsEvents.screenView(name))
    }

    private fun screenName(current: Screen): String = when (current) {
        Screen.Welcome -> "welcome"
        Screen.Onboarding -> "onboarding"
        Screen.Budget -> "budget"
        Screen.Stock -> "stock"
        Screen.Week -> "week"
        Screen.Notifications -> "notifications"
        is Screen.Recipe -> "recipe"
        is Screen.Cooking -> "cooking"
        is Screen.RecipePicker -> "recipe_picker"
        is Screen.Main -> when (current.tab) {
            Tabs.TODAY -> "today"
            Tabs.CART -> "cart"
            Tabs.FAVORITES -> "favorites"
            Tabs.IDEAS -> "ideas"
            Tabs.PROFILE -> "profile"
            else -> "today"
        }
    }

    /** Switches to a new catalog (e.g. after price refresh) and recalculates the cart and recipe costs. */
    private fun applyCatalog(newCatalog: Catalog) {
        catalog = newCatalog
        generator = MenuGenerator(newCatalog)
        val p = profile
        val currentPlan = plan
        if (p != null && currentPlan != null) {
            val newCart = generator.buildCart(p, currentPlan)
            cart = newCart
            plan = currentPlan.copy(withinBudget = newCart.withinBudget)
            checked = checked.filter { id -> newCart.lines.any { it.ingredientId == id } }.toSet()
        }
        persist()
    }

    /** Live refresh of names, pack sizes, prices, promos and product alternatives from magnit.ru. */
    fun refreshMagnitPrices(manual: Boolean = true) {
        if (magnitRefreshing || profile == null) return
        val trigger = AnalyticsEvents.trigger(manual)
        if (rules.isEmpty()) {
            magnitRefreshError = "Правила подбора товаров не найдены"
            if (manual) message = "Не удалось обновить цены: нет правил подбора товаров"
            analytics.track(AnalyticsEvents.priceRefresh(trigger, success = false, errorType = "no_rules"))
            return
        }
        val targets = catalog.ingredients.filter { !it.staple && it.id in rules }
        if (targets.isEmpty()) return
        magnitRefreshing = true
        magnitRefreshError = null
        magnitProgress = 0
        magnitTotal = targets.size

        viewModelScope.launch {
            val pickedDefaults = LinkedHashMap<String, Product>()
            val pickedAlternatives = LinkedHashMap<String, List<Product>>()
            var failure: String? = null
            var failureKind: String? = null
            var applied = false
            var appliedProducts = 0
            var appliedVariants = 0
            try {
                val client = withContext(Dispatchers.IO) { MagnitClient().also { it.bootstrap() } }
                var consecutiveErrors = 0
                for ((index, ingredient) in targets.withIndex()) {
                    val rule = rules.getValue(ingredient.id)
                    var defaultOffer: PickedProduct? = null
                    var networkError: String? = null
                    var hadSuccessfulRequest = false
                    val collected = ArrayList<PickedProduct>()

                    // 1) default product from the rule's main queries (first query with matches wins)
                    for (query in rule.queries) {
                        val items: List<MagnitItem>? = try {
                            withContext(Dispatchers.IO) { client.search(query, limit = MAIN_SEARCH_LIMIT) }
                        } catch (e: Exception) {
                            networkError = e.message ?: "network error"
                            null
                        }
                        if (items == null) break
                        hadSuccessfulRequest = true
                        val offers = RuleMatcher.pickOffers(ingredient, rule, items, rule.altLimit)
                        if (offers.isNotEmpty()) {
                            defaultOffer = offers.first()
                            collected.addAll(offers)
                            break
                        }
                    }

                    if (defaultOffer != null) {
                        val chosenDefault = defaultOffer
                        // 2) broader alternatives from altQueries (e.g. "молоко" gives all drinking milk)
                        for (query in rule.altQueries) {
                            val items: List<MagnitItem>? = try {
                                withContext(Dispatchers.IO) { client.search(query, limit = rule.altLimit) }
                            } catch (e: Exception) {
                                networkError = e.message ?: "network error"
                                null
                            }
                            if (items == null) break
                            hadSuccessfulRequest = true
                            collected.addAll(RuleMatcher.pickOffers(ingredient, rule, items, rule.altLimit))
                            delay(REQUEST_DELAY_MS)
                        }
                        val ordered = RuleMatcher.orderOffers(rule, collected, chosenDefault, rule.maxAlternatives)
                        val products = ordered.map { RuleMatcher.toProduct(ingredient, it) }
                        pickedDefaults[ingredient.id] = products.first()
                        pickedAlternatives[ingredient.id] = products
                    }

                    if (hadSuccessfulRequest) consecutiveErrors = 0
                    if (defaultOffer == null && networkError != null) {
                        consecutiveErrors++
                        if (consecutiveErrors >= 4) {
                            failure = friendlyNetworkError(networkError)
                            failureKind = AnalyticsEvents.errorType(networkError)
                            break
                        }
                    }
                    magnitProgress = index + 1
                    delay(REQUEST_DELAY_MS)
                }

                if (failure == null && pickedDefaults.size >= 30) {
                    // ingredients not found this time keep their previous alternatives
                    val newAlternatives = LinkedHashMap<String, List<Product>>()
                    for (ingredient in baseCatalog.ingredients) {
                        if (ingredient.staple) continue
                        val fresh = pickedAlternatives[ingredient.id]
                        val options = if (fresh != null && fresh.isNotEmpty()) fresh else catalog.optionsFor(ingredient.id)
                        if (options.isNotEmpty()) newAlternatives[ingredient.id] = options
                    }
                    // a remembered choice survives only if that product still exists in the new lists
                    val prunedChoices = productChoices.filter { (ingredientId, productId) ->
                        newAlternatives[ingredientId]?.any { it.productId == productId } == true
                    }
                    productChoices = prunedChoices
                    val newMeta = MagnetMeta(
                        storeCode = client.storeCode,
                        storeVersion = client.siteVersion,
                        source = "magnit.ru webgate /v2/goods/search",
                        fetchedAt = System.currentTimeMillis(),
                        productsCount = pickedDefaults.size,
                        alternativesCount = newAlternatives.values.sumOf { it.size },
                        totalCount = baseCatalog.products.size,
                        live = true,
                    )
                    val newCatalog = buildCatalog(baseCatalog, newMeta, newAlternatives, prunedChoices)
                    applyCatalog(newCatalog)
                    magnitMeta = newMeta
                    withContext(Dispatchers.IO) { priceStore.save(newMeta, newCatalog.products, newAlternatives) }
                    applied = true
                    appliedProducts = pickedDefaults.size
                    appliedVariants = newMeta.alternativesCount
                    if (manual) {
                        message = "Цены обновлены из «Магнита»: ${pickedDefaults.size} ${productWord(pickedDefaults.size)}, " +
                            "${newMeta.alternativesCount} вариантов товаров"
                    }
                } else if (failure == null) {
                    failure = "«Магнит» вернул слишком мало товаров — оставлены прежние цены"
                    failureKind = "too_few"
                }
            } catch (e: Exception) {
                failure = friendlyNetworkError(e.message)
                failureKind = AnalyticsEvents.errorType(e.message)
            }
            magnitRefreshing = false
            if (applied) {
                analytics.track(
                    AnalyticsEvents.priceRefresh(
                        trigger = trigger,
                        success = true,
                        productsCount = appliedProducts,
                        variantsCount = appliedVariants,
                    )
                )
            } else {
                magnitRefreshError = failure
                if (manual) message = "Не удалось обновить цены «Магнита». $failure"
                analytics.track(
                    AnalyticsEvents.priceRefresh(
                        trigger = trigger,
                        success = false,
                        errorType = failureKind ?: "other",
                    )
                )
            }
        }
    }

    private fun friendlyNetworkError(raw: String?): String = when {
        raw != null && raw.contains("403") -> "«Магнит» временно ограничил запросы — попробуйте позже"
        raw != null && raw.contains("timeout", ignoreCase = true) -> "Истекло время ожидания ответа magnit.ru"
        else -> "Проверьте интернет и попробуйте ещё раз"
    }

    private fun maybeAutoRefreshMagnitPrices(force: Boolean = false) {
        val p = profile ?: return
        if (!p.autoRefreshPrices) return
        if (autoRefreshTried && !force) return
        autoRefreshTried = true
        val meta = magnitMeta ?: return
        val age = System.currentTimeMillis() - meta.fetchedAt
        if (age > STALE_PRICES_MS || force) refreshMagnitPrices(manual = false)
    }

    fun setAutoRefreshPrices(value: Boolean) {
        val p = profile ?: return
        profile = p.copy(autoRefreshPrices = value)
        persist()
        if (value) maybeAutoRefreshMagnitPrices(force = true)
    }

    private fun restore(persisted: PersistedState) {
        val savedProfile = persisted.profile?.let { normalize(it) }
        if (savedProfile != null) {
            profile = savedProfile
            favorites = persisted.favorites.filter { it in catalog.recipeById }.toSet()
            val savedPlan = persisted.plan?.takeIf { pl ->
                pl.slots.isNotEmpty() && pl.slots.all { it.recipeId in catalog.recipeById && it.day in 0..6 && it.portions > 0.0 }
            }
            if (savedPlan != null) {
                val rebuiltCart = generator.buildCart(savedProfile, savedPlan)
                plan = savedPlan.copy(withinBudget = rebuiltCart.withinBudget)
                cart = rebuiltCart
                checked = persisted.checked.filter { id -> rebuiltCart.lines.any { it.ingredientId == id } }.toSet()
            }
        }
        screen = if (profile != null && plan != null) Screen.Main(Tabs.TODAY) else Screen.Welcome
    }

    private fun normalize(p: Profile): Profile {
        val stock = p.stock.filter { (id, amount) ->
            val ing = catalog.ingredientById[id]
            ing != null && ing.homemade && amount > 0.0
        }
        return p.copy(
            adults = p.adults.coerceIn(1, 6),
            kids = p.kids.coerceIn(0, 6),
            mealsPerDay = p.mealsPerDay.coerceIn(2, 4),
            budget = ((p.budget + 250) / 500 * 500).coerceIn(3000, 15000),
            appliances = p.appliances.filter { it in Appliances.ids }.toSet(),
            diet = if (p.diet in dietIds) p.diet else "any",
            allergens = p.allergens.filter { it in allergenIds }.toSet(),
            dislikes = p.dislikes.filter { it in dislikeIds }.toSet(),
            pantry = p.pantry.filter { it in pantryIds }.toSet(),
            stock = stock,
            preferredCuisines = p.preferredCuisines.filter { it in Cuisines.ids }.toSet(),
        )
    }

    private fun persist() {
        store.save(
            PersistedState(
                profile = profile,
                plan = plan,
                favorites = favorites,
                checked = checked,
                skippedUpdateVersion = skippedUpdateVersion,
                productChoices = productChoices,
                cookingProgress = cookingProgress,
                pinnedMeals = pinnedMeals,
                identity = identity,
            )
        )
    }

    private fun newSeed(): Long = rng.nextLong() and 0x7FFF_FFFF_FFFF_FFFFL

    // ------------------------------ Navigation ------------------------------

    val canGoBack: Boolean get() = backStack.isNotEmpty()

    fun navigate(next: Screen) {
        backStack.add(screen)
        screen = next
    }

    fun back(): Boolean {
        if (backStack.isEmpty()) return false
        screen = backStack.removeAt(backStack.lastIndex)
        return true
    }

    fun switchTab(tab: Int) {
        backStack.clear()
        screen = Screen.Main(tab)
        if (tab == Tabs.IDEAS) {
            loadCommunity()
            loadNotifications()
        }
    }

    fun openRecipe(recipeId: String, day: Int? = null, mealType: String? = null) {
        if (recipeId !in catalog.recipeById) return
        navigate(Screen.Recipe(recipeId, day, mealType))
    }

    fun openCooking(recipeId: String) {
        if (recipeId !in catalog.recipeById) return
        navigate(Screen.Cooking(recipeId))
    }

    // ------------------------------ Cooking mode ----------------------------

    fun toggleCookingStep(recipeId: String, stepIndex: Int) {
        val recipe = catalog.recipeById[recipeId] ?: return
        if (stepIndex !in recipe.steps.indices) return
        val current = cookingProgress[recipeId].orEmpty()
        val updated = if (stepIndex in current) current - stepIndex else current + stepIndex
        val next = cookingProgress.toMutableMap()
        if (updated.isEmpty()) next.remove(recipeId) else next[recipeId] = updated
        cookingProgress = next
        persist()
    }

    fun resetCookingProgress(recipeId: String) {
        if (recipeId !in cookingProgress) return
        cookingProgress = cookingProgress - recipeId
        persist()
    }

    // ----------------------------- Pinned dishes ----------------------------

    fun openRecipePicker(day: Int, mealType: String) {
        if (day !in 0..6 || mealType !in MealTypes.all) return
        navigate(Screen.RecipePicker(day, mealType))
    }

    fun eligibleRecipesFor(mealType: String): List<Recipe> {
        val p = profile ?: return emptyList()
        if (mealType !in MealTypes.all) return emptyList()
        return generator.eligibleRecipes(p, mealType)
    }

    fun openWeek(day: Int = selectedDay) {
        selectedDay = day.coerceIn(0, 6)
        navigate(Screen.Week)
    }

    /** Shows the week menu on the given day (used after pinning a dish on Today). */
    fun showMenuDay(day: Int) {
        selectedDay = day.coerceIn(0, 6)
        backStack.clear()
        screen = Screen.Main(Tabs.TODAY)
        navigate(Screen.Week)
    }

    /** Pins [recipeId] to the given slot and updates the current plan/cart immediately. */
    fun pinMeal(day: Int, mealType: String, recipeId: String): Boolean {
        val p = profile ?: return false
        val currentPlan = plan ?: return false
        if (day !in 0..6 || mealType !in MealTypes.all) return false
        val recipe = catalog.recipeById[recipeId] ?: return false
        if (!generator.isEligible(p, recipe, mealType)) {
            message = "Это блюдо не подходит для «${MealTypes.label(mealType)}»"
            return false
        }
        val key = PinnedMeals.key(day, mealType)
        pinnedMeals = pinnedMeals + (key to recipeId)
        val newSlots = currentPlan.slots.map { s ->
            when {
                // the old dish was cooked in advance for this slot: keep that dish on the next
                // day as a normal meal instead of leaving an empty hole in the plan
                s.day == day + 1 && s.mealType == mealType && s.leftoverOfDay == day ->
                    s.copy(leftoverOfDay = -1, portions = p.portionsPerMeal)
                s.day == day && s.mealType == mealType ->
                    s.copy(recipeId = recipeId, leftoverOfDay = -1, portions = p.portionsPerMeal)
                else -> s
            }
        }.let { slots ->
            if (slots.any { it.day == day && it.mealType == mealType }) slots
            else slots + PlannedSlot(day, mealType, recipeId, p.portionsPerMeal)
        }
        val updated = currentPlan.copy(slots = newSlots)
        val newCart = generator.buildCart(p, updated)
        plan = updated.copy(withinBudget = newCart.withinBudget)
        cart = newCart
        checked = checked.filter { id -> newCart.lines.any { it.ingredientId == id } }.toSet()
        selectedDay = day
        persist()
        message = "Блюдо закреплено: «${recipe.title}»"
        return true
    }

    fun unpinMeal(day: Int, mealType: String) {
        val key = PinnedMeals.key(day, mealType)
        if (key !in pinnedMeals) return
        pinnedMeals = pinnedMeals - key
        persist()
        message = "Блюдо откреплено — при следующем «Другом меню» оно может измениться"
    }

    fun openBudget() = navigate(Screen.Budget)
    fun openStock() = navigate(Screen.Stock)

    // ------------------------------- Onboarding -----------------------------

    fun startOnboarding() {
        draft = profile ?: Profile()
        editing = profile != null
        onboardingStep = 0
        onboardingError = null
        if (screen is Screen.Welcome) {
            backStack.clear()
            screen = Screen.Onboarding
        } else {
            navigate(Screen.Onboarding)
        }
    }

    fun editProfile(startStep: Int = 0) {
        val current = profile ?: return
        draft = current
        editing = true
        onboardingStep = startStep.coerceIn(0, 4)
        onboardingError = null
        navigate(Screen.Onboarding)
    }

    fun updateDraft(transform: (Profile) -> Profile) {
        draft = transform(draft)
    }

    fun updateDraftStock(ingredient: Ingredient, count: Int) {
        val step = ingredient.stockStep
        if (step <= 0.0) return
        val stock = draft.stock.toMutableMap()
        if (count <= 0) stock.remove(ingredient.id) else stock[ingredient.id] = step * count
        draft = draft.copy(stock = stock)
    }

    fun onboardingNext() {
        if (onboardingStep < 4) {
            onboardingStep++
            onboardingError = null
        } else {
            submitOnboarding()
        }
    }

    fun onboardingBack() {
        if (onboardingStep > 0) {
            onboardingStep--
            onboardingError = null
        } else {
            back()
        }
    }

    fun onboardingCanGoBack(): Boolean = onboardingStep > 0 || backStack.isNotEmpty()

    fun submitOnboarding() {
        val newProfile = normalize(draft)
        val validPins = generator.validPinned(newProfile, pinnedMeals)
        val result = generator.generate(newProfile, newSeed(), favorites, pinned = validPins)
        if (result.error != null || result.plan == null || result.cart == null) {
            onboardingError = result.error ?: "Не получилось собрать меню. Измените настройки и попробуйте ещё раз."
            return
        }
        val wasEditing = editing && backStack.any { it is Screen.Main }
        pinnedMeals = validPins
        profile = newProfile
        plan = result.plan
        cart = result.cart
        checked = emptySet()
        onboardingError = null
        editing = false
        selectedDay = TodayPlan.dayIndex()
        backStack.clear()
        persist()
        screen = Screen.Main(if (wasEditing) Tabs.PROFILE else Tabs.TODAY)
        message = if (wasEditing) "Меню пересобрано с новыми настройками" else null
        if (!wasEditing) {
            analytics.track(
                AnalyticsEvents.onboardingCompleted(
                    newProfile.adults, newProfile.kids, newProfile.mealsPerDay, newProfile.budget,
                )
            )
        }
        analytics.track(
            AnalyticsEvents.menuGenerated(
                adults = newProfile.adults,
                kids = newProfile.kids,
                mealsPerDay = newProfile.mealsPerDay,
                withinBudget = result.cart.withinBudget,
                source = if (wasEditing) "edit" else "onboarding",
            )
        )
        checkForUpdatesOnStart()
        maybeAutoRefreshMagnitPrices()
    }

    // ------------------------------- Generation -----------------------------

    fun regenerate() {
        val p = profile ?: return
        val previous = plan
        val validPins = generator.validPinned(p, pinnedMeals)
        var result = generator.generate(p, newSeed(), favorites, pinned = validPins)
        var tries = 0
        while (result.error == null && previous != null && result.plan?.slots == previous.slots && tries < 5) {
            result = generator.generate(p, newSeed(), favorites, pinned = validPins)
            tries++
        }
        if (result.error != null || result.plan == null || result.cart == null) {
            message = result.error ?: "Не получилось собрать меню"
            return
        }
        pinnedMeals = validPins
        plan = result.plan
        cart = result.cart
        checked = emptySet()
        persist()
        message = if (result.cart.withinBudget) "Собрали новое меню на неделю" else "Новое меню готово, но оно выходит за бюджет"
        analytics.track(
            AnalyticsEvents.menuGenerated(
                adults = p.adults,
                kids = p.kids,
                mealsPerDay = p.mealsPerDay,
                withinBudget = result.cart.withinBudget,
                source = "regenerate",
            )
        )
    }

    /** Replaces the dish in the given slot; returns the new recipe id or null. */
    fun swapMeal(day: Int, mealType: String): String? {
        val p = profile ?: return null
        val currentPlan = plan ?: return null
        val updated = generator.swapMeal(p, currentPlan, day, mealType, favorites, newSeed())
        if (updated == null) {
            message = "Другого подходящего блюда нет — попробуйте собрать меню заново или изменить настройки"
            return null
        }
        val newCart = generator.buildCart(p, updated)
        val finalPlan = updated.copy(withinBudget = newCart.withinBudget)
        pinnedMeals = pinnedMeals - PinnedMeals.key(day, mealType)
        plan = finalPlan
        cart = newCart
        checked = checked.filter { id -> newCart.lines.any { it.ingredientId == id } }.toSet()
        persist()
        val newId = finalPlan.slot(day, mealType)?.recipeId
        if (newId != null) message = "Заменили блюдо: «${catalog.recipeById[newId]?.title.orEmpty()}»"
        return newId
    }

    fun swapFromRecipeScreen(day: Int?, mealType: String?) {
        if (day == null || mealType == null) return
        val newId = swapMeal(day, mealType) ?: return
        val current = screen
        if (current is Screen.Recipe) {
            screen = Screen.Recipe(newId, day, mealType)
        }
    }

    // --------------------------- Favorites & cart ---------------------------

    fun toggleFavorite(recipeId: String) {
        if (recipeId !in catalog.recipeById) return
        favorites = if (recipeId in favorites) favorites - recipeId else favorites + recipeId
        persist()
    }

    fun setFavorFavorites(value: Boolean) {
        val p = profile ?: return
        profile = p.copy(favorFavorites = value)
        persist()
    }

    // ------------------------------ Updates ---------------------------------

    /** Silent check on launch: only shows the dialog when a newer release exists and was not skipped. */
    fun checkForUpdatesOnStart() {
        val p = profile ?: return
        if (!p.checkUpdates) return
        if (updateChecking) return
        if (plan == null) return
        updateChecking = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { updateRepository.fetchLatest() }
            updateChecking = false
            result.onSuccess { info ->
                val available = UpdateChecker.isNewer(info.version, currentVersionName)
                if (available) {
                    lastUpdateCheck = "Доступна версия ${info.version}"
                    if (info.version != skippedUpdateVersion) {
                        clearUpdateDownloadState()
                        updateInfo = info
                    }
                } else {
                    lastUpdateCheck = "Установлена последняя версия $currentVersionName"
                }
                analytics.track(AnalyticsEvents.updateChecked("start", success = true, updateAvailable = available))
            }.onFailure {
                analytics.track(AnalyticsEvents.updateChecked("start", success = false, updateAvailable = false))
            }
        }
    }

    /** Explicit "Проверить обновления" from Profile: reports the result via snackbar. */
    fun checkForUpdatesManually() {
        if (updateChecking) return
        updateChecking = true
        lastUpdateCheck = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { updateRepository.fetchLatest() }
            updateChecking = false
            result.onSuccess { info ->
                val available = UpdateChecker.isNewer(info.version, currentVersionName)
                if (available) {
                    lastUpdateCheck = "Доступна версия ${info.version}"
                    clearUpdateDownloadState()
                    updateInfo = info
                } else {
                    lastUpdateCheck = "Установлена последняя версия $currentVersionName"
                    message = "У вас последняя версия — $currentVersionName"
                }
                analytics.track(AnalyticsEvents.updateChecked("manual", success = true, updateAvailable = available))
            }.onFailure {
                lastUpdateCheck = "Не удалось проверить обновления"
                message = "Не удалось проверить обновления. Проверьте интернет и попробуйте ещё раз."
                analytics.track(AnalyticsEvents.updateChecked("manual", success = false, updateAvailable = false))
            }
        }
    }

    /** Starts downloading the release APK from GitHub into cacheDir/updates with progress. */
    fun startUpdateDownload() {
        val info = updateInfo ?: return
        if (updateDownloading) return
        val url = info.apkUrl
        if (url.isNullOrBlank()) {
            updateDownloadError = "В этом релизе нет APK — откройте страницу релиза в браузере"
            return
        }
        val ctx = getApplication<Application>()
        val dest = File(ctx.cacheDir, "updates/MoeMenu-${info.version}.apk")
        updateDownloading = true
        updateDownloadProgress = 0f
        updateDownloadError = null
        updateDownloadedVersion = null
        updateDownloadedPath = null
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    var lastReportedAt = 0L
                    UpdateDownloader().download(
                        url = url,
                        dest = dest,
                        expectedSize = info.apkSize,
                        expectedSha256 = info.apkSha256,
                        onProgress = { bytes, total ->
                            val now = System.currentTimeMillis()
                            val finished = total != null && total > 0L && bytes >= total
                            if (now - lastReportedAt >= 80L || finished) {
                                lastReportedAt = now
                                val fraction = if (total != null && total > 0L) {
                                    (bytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    -1f
                                }
                                viewModelScope.launch { updateDownloadProgress = fraction }
                            }
                        },
                    )
                }
            }
            if (!isActive) return@launch
            updateDownloading = false
            outcome.onSuccess {
                updateDownloadedPath = dest.absolutePath
                updateDownloadedVersion = info.version
                updateDownloadProgress = 1f
                message = "Обновление скачано — нажмите «Установить»"
            }.onFailure { e ->
                updateDownloadedPath = null
                updateDownloadedVersion = null
                updateDownloadProgress = 0f
                updateDownloadError = "Не удалось скачать обновление: ${e.message ?: "проверьте интернет"}"
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        updateDownloading = false
        updateDownloadProgress = 0f
    }

    /** Opens the system package installer for the already downloaded APK. */
    fun installDownloadedUpdate() {
        val info = updateInfo ?: return
        val path = updateDownloadedPath
        val ctx = getApplication<Application>()
        val file = path?.let { File(it) }
        if (file == null || !file.isFile || updateDownloadedVersion != info.version) {
            updateDownloadError = "Файл обновления не найден — скачайте заново"
            updateDownloadedVersion = null
            updateDownloadedPath = null
            return
        }
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            runCatching {
                val settings = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${ctx.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(settings)
            }.onFailure {
                updateDownloadError = "Не удалось открыть настройки установки"
            }
            message = "Разрешите установку из этого источника и нажмите «Установить» ещё раз"
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
            updateDownloadError = null
        }.onFailure { e ->
            updateDownloadError = "Не удалось запустить установку: ${e.message ?: "ошибка"}"
        }
    }

    private fun clearUpdateDownloadState() {
        cancelUpdateDownload()
        updateDownloadError = null
        updateDownloadedVersion = null
        updateDownloadedPath = null
    }

    /** User tapped "Позже" or opened the download link: don't offer this version again. */
    fun dismissUpdate() {
        val info = updateInfo ?: return
        skippedUpdateVersion = info.version
        clearUpdateDownloadState()
        updateInfo = null
        persist()
    }

    fun setCheckUpdates(value: Boolean) {
        val p = profile ?: return
        profile = p.copy(checkUpdates = value)
        persist()
        if (value) {
            lastUpdateCheck = null
            checkForUpdatesOnStart()
        } else {
            lastUpdateCheck = null
            updateInfo = null
        }
    }

    fun releasePageUrl(): String = UpdateChecker.RELEASES_PAGE_URL

    fun toggleChecked(ingredientId: String) {
        val currentCart = cart ?: return
        if (currentCart.lines.none { it.ingredientId == ingredientId }) return
        checked = if (ingredientId in checked) checked - ingredientId else checked + ingredientId
        persist()
    }

    fun clearChecked() {
        if (checked.isEmpty()) return
        checked = emptySet()
        persist()
    }

    // --------------------------- Community identity -------------------------

    /** Avatar picked in Profile; saved locally at once and synced to the reserved nickname. */
    fun setAvatar(avatarId: String) {
        val normalized = Avatars.normalize(avatarId)
        if (normalized == identity.avatar) return
        val updated = identity.copy(avatar = normalized)
        identity = updated
        persist()
        if (updated.hasNickname) {
            viewModelScope.launch {
                withContext(Dispatchers.IO) { community.saveIdentity(updated.nickname, normalized) }
            }
        }
    }

    /**
     * Validates the nickname locally, reserves it in Firestore (unique across users) and saves
     * the identity locally. [onDone] receives success flag and an optional error message.
     */
    fun saveIdentity(nickname: String, avatarId: String, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        val clean = nickname.trim()
        val error = IdeaRules.validateNickname(clean)
        if (error != null) {
            identityError = error
            onDone(false, error)
            return
        }
        if (identitySaving) return
        val avatar = Avatars.normalize(avatarId)
        identitySaving = true
        identityError = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { community.saveIdentity(clean, avatar) }
            identitySaving = false
            if (result.isSuccess) {
                identity = UserIdentity(nickname = clean, avatar = avatar)
                persist()
                analytics.track(AnalyticsEvents.nicknameSet(avatar))
                onDone(true, null)
            } else {
                val msg = friendlyCommunityError(result.exceptionOrNull())
                identityError = msg
                onDone(false, msg)
            }
        }
    }

    fun clearIdentityError() {
        identityError = null
    }

    // --------------------------- Community ideas ----------------------------

    /** The current user's idea for the open week, if already submitted. */
    val myIdea: CommunityIdea?
        get() = communityUid?.let { uid ->
            ideas.firstOrNull { it.authorUid == uid && it.weekId == ideasWeekId }
        }

    /** Loads the current week's ideas and the implemented list; keeps cached lists on failure. */
    fun loadCommunity(force: Boolean = false) {
        val nowWeek = Weeks.weekId()
        if (nowWeek != ideasWeekId) {
            ideasWeekId = nowWeek
            ideas = emptyList()
            ideasLoaded = false
        }
        if (ideasLoading) return
        if (ideasLoaded && !force) return
        val week = ideasWeekId
        val prevWeek = Weeks.previousWeekId()
        ideasLoading = true
        ideasError = null
        ideasLoadJob = viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                val uid = runCatching { community.signIn() }.getOrNull()
                val weekResult = community.loadWeek(week)
                val prevResult = community.loadWeek(prevWeek)
                val doneResult = community.loadDoneIdeas()
                if (uid != null) {
                    val weekIdeas = weekResult.getOrNull().orEmpty()
                    val prevIdeas = prevResult.getOrNull().orEmpty()
                    runCatching {
                        community.ensureOwnNotifications(
                            ideas = weekIdeas + prevIdeas,
                            winner = IdeaRules.pickWinner(prevIdeas),
                            winnerWeekId = prevWeek,
                        )
                    }
                }
                Quad(uid, weekResult, prevResult, doneResult)
            }
            ideasLoading = false
            val (uid, weekResult, prevResult, doneResult) = outcome
            if (uid != null) communityUid = uid
            weekResult.onSuccess { list ->
                if (week == ideasWeekId) {
                    ideas = list
                    ideasLoaded = true
                    ideasError = null
                }
            }.onFailure { e ->
                if (ideas.isEmpty()) ideasError = friendlyCommunityError(e)
            }
            prevResult.onSuccess { list ->
                previousWinnerWeekId = prevWeek
                previousWinner = IdeaRules.pickWinner(list)
            }
            doneResult.onSuccess { doneIdeas = it }
            if (identity.hasNickname) loadNotifications()
        }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    fun refreshIdeas() = loadCommunity(force = true)

    fun submitIdea(rawText: String) {
        val text = rawText.trim()
        val error = IdeaRules.validateIdea(text)
        if (error != null) {
            message = error
            return
        }
        val id = identity
        if (!id.hasNickname) {
            message = "Сначала выберите ник в профиле"
            return
        }
        if (ideasSubmitting) return
        if (myIdea != null) {
            message = "Вы уже предложили идею на этой неделе"
            return
        }
        ideasSubmitting = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                community.submitIdea(text, id.nickname, id.avatar)
            }
            ideasSubmitting = false
            result.onSuccess {
                analytics.track(AnalyticsEvents.ideaSubmitted(text.length))
                message = "Идея отправлена на голосование"
                loadCommunity(force = true)
            }.onFailure { e ->
                message = friendlyCommunityError(e)
            }
        }
    }

    fun toggleIdeaLike(ideaId: String) {
        val idea = ideas.firstOrNull { it.id == ideaId && it.weekId == ideasWeekId } ?: return
        if (ideaId in likesInFlight) return
        if (!Weeks.isOpen(idea.weekId)) {
            message = "Голосование за эту неделю уже завершено"
            return
        }
        val liked = !idea.likedByMe
        likesInFlight = likesInFlight + ideaId
        ideas = ideas.map {
            if (it.id == ideaId) {
                it.copy(
                    likedByMe = liked,
                    likeCount = (it.likeCount + if (liked) 1 else -1).coerceAtLeast(0),
                )
            } else it
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { community.setLike(idea, liked) }
            likesInFlight = likesInFlight - ideaId
            if (result.isSuccess) {
                analytics.track(AnalyticsEvents.ideaLiked(liked))
            } else {
                ideas = ideas.map { if (it.id == ideaId) idea else it }
                message = friendlyCommunityError(result.exceptionOrNull())
            }
        }
    }

    fun reportIdea(ideaId: String) {
        val idea = ideas.firstOrNull { it.id == ideaId } ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { community.reportIdea(idea) }
            result.onSuccess {
                message = "Жалоба отправлена — идею проверит модератор"
                loadCommunity(force = true)
            }.onFailure { e ->
                message = friendlyCommunityError(e)
            }
        }
    }

    fun loadComments(ideaId: String) {
        val idea = ideas.firstOrNull { it.id == ideaId } ?: return
        if (ideaId in commentsLoading) return
        commentsLoading = commentsLoading + ideaId
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { community.loadComments(idea) }
            commentsLoading = commentsLoading - ideaId
            result.onSuccess { list ->
                commentsByIdea = commentsByIdea + (ideaId to list)
            }.onFailure { e ->
                message = friendlyCommunityError(e)
            }
        }
    }

    fun addComment(ideaId: String, rawText: String, onResult: (Boolean) -> Unit = {}) {
        val text = rawText.trim()
        val error = IdeaRules.validateComment(text)
        if (error != null) {
            message = error
            onResult(false)
            return
        }
        val id = identity
        if (!id.hasNickname) {
            message = "Сначала выберите ник в профиле"
            onResult(false)
            return
        }
        val idea = ideas.firstOrNull { it.id == ideaId } ?: return
        if (ideaId in commentSubmitting) return
        commentSubmitting = commentSubmitting + ideaId
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                community.addComment(idea, text, id.nickname, id.avatar)
            }
            commentSubmitting = commentSubmitting - ideaId
            if (result.isSuccess) {
                onResult(true)
                loadComments(ideaId)
            } else {
                message = friendlyCommunityError(result.exceptionOrNull())
                onResult(false)
            }
        }
    }

    fun deleteComment(ideaId: String, commentId: String) {
        val comment = commentsByIdea[ideaId]?.firstOrNull { it.id == commentId } ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { community.deleteComment(comment) }
            result.onSuccess {
                commentsByIdea = commentsByIdea + (
                    ideaId to commentsByIdea[ideaId].orEmpty().filterNot { it.id == commentId }
                )
                message = "Комментарий удалён"
            }.onFailure { e ->
                message = friendlyCommunityError(e)
            }
        }
    }

    // ----------------------------- Notifications ----------------------------

    fun openNotifications() {
        navigate(Screen.Notifications)
        loadNotifications()
    }

    fun loadNotifications() {
        if (notificationsLoading) return
        notificationsLoading = true
        notificationsError = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { community.loadNotifications() }
            notificationsLoading = false
            result.onSuccess { list ->
                notifications = list
                notificationsError = null
            }.onFailure { e ->
                notificationsError = friendlyCommunityError(e)
            }
        }
    }

    fun markNotificationRead(id: String) {
        val target = notifications.firstOrNull { it.id == id } ?: return
        if (target.read) return
        notifications = notifications.map { if (it.id == id) it.copy(read = true) else it }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { community.markNotificationRead(id) }
            if (result.isFailure) {
                notifications = notifications.map { if (it.id == id) target else it }
            }
        }
    }

    fun markAllNotificationsRead() {
        if (notifications.none { !it.read }) return
        val before = notifications
        notifications = notifications.map { it.copy(read = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { community.markAllNotificationsRead() }
            if (result.isFailure) {
                notifications = before
                message = friendlyCommunityError(result.exceptionOrNull())
            }
        }
    }

    fun openNotification(notification: AppNotification) {
        markNotificationRead(notification.id)
        switchTab(Tabs.IDEAS)
    }

    private fun friendlyCommunityError(error: Throwable?): String = when (error) {
        is NicknameTakenException -> error.message ?: "Этот ник уже занят — выберите другой"
        is IdeaAlreadySubmittedException -> error.message ?: "Вы уже предложили идею на этой неделе"
        is CommunityUnavailableException -> error.message ?: "Нет подключения к Firebase"
        else -> "Не удалось связаться с сервером — проверьте интернет"
    }

    // ------------------------------ Voice pantry ----------------------------

    /** Records 5 seconds, recognizes Russian speech offline and parses pantry products. */
    fun startPantryVoice() {
        if (voiceBusy) return
        voiceBusy = true
        voiceResult = null
        voiceStage = "Готовлю модель…"
        viewModelScope.launch {
            val app = getApplication<Application>()
            val model = VoiceModelManager.ensureLoaded(app)
            if (model.isFailure) {
                voiceBusy = false
                voiceStage = null
                message = "Голосовой ввод недоступен: ${model.exceptionOrNull()?.message ?: "ошибка"}"
                return@launch
            }
            voiceStage = "Слушаю… говорите (5 сек)"
            val recorded = withContext(Dispatchers.IO) { runCatching { VoiceRecorder.record(5) } }
            if (recorded.isFailure) {
                voiceBusy = false
                voiceStage = null
                message = "Не удалось записать: ${recorded.exceptionOrNull()?.message ?: "проверьте микрофон"}"
                return@launch
            }
            val pcm = recorded.getOrDefault(FloatArray(0))
            if (pcm.isEmpty()) {
                voiceBusy = false
                voiceStage = null
                message = "Не удалось записать звук"
                return@launch
            }
            voiceStage = "Распознаю…"
            val raw = withContext(Dispatchers.IO) { runCatching { TinyAsr.decode(pcm, "ru") }.getOrDefault("") }
            val recognizedText = extractRecognizedText(raw)
            val parsed = PantryVoiceParser.parse(recognizedText)
            voiceBusy = false
            voiceStage = null
            voiceResult = parsed
        }
    }

    fun dismissPantryVoice() {
        voiceResult = null
    }

    /** Applies confirmed voice results to the draft pantry (onboarding / profile edit step 4). */
    fun applyPantryVoice(add: Set<String>, remove: Set<String>) {
        val allowed = pantryIds
        val cleanAdd = add.filter { it in allowed }.toSet()
        val cleanRemove = remove.filter { it in allowed }.toSet()
        draft = draft.copy(pantry = (draft.pantry + cleanAdd) - cleanRemove)
        voiceResult = null
        val total = draft.pantry.size
        message = if (total == 0) "Продукты дома очищены" else "Продукты дома: отмечено $total"
    }

    private fun extractRecognizedText(rawJsonLines: String): String {
        if (rawJsonLines.isBlank()) return ""
        val sb = StringBuilder()
        val regex = Regex("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        for (match in regex.findAll(rawJsonLines)) {
            val text = match.groupValues[1]
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", " ")
                .replace("\\t", " ")
            if (text.isNotBlank()) {
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(text)
            }
        }
        return sb.toString()
    }

    // ------------------------------- Stock edit -----------------------------

    fun updateStock(ingredient: Ingredient, count: Int) {
        val p = profile ?: return
        val step = ingredient.stockStep
        if (step <= 0.0) return
        val stock = p.stock.toMutableMap()
        if (count <= 0) stock.remove(ingredient.id) else stock[ingredient.id] = step * count
        val updated = p.copy(stock = stock)
        profile = updated
        val currentPlan = plan
        if (currentPlan != null) {
            val newCart = generator.buildCart(updated, currentPlan)
            cart = newCart
            plan = currentPlan.copy(withinBudget = newCart.withinBudget)
            checked = checked.filter { id -> newCart.lines.any { it.ingredientId == id } }.toSet()
        }
        persist()
    }

    // --------------------------------- Reset --------------------------------

    fun resetAll() {
        showResetDialog = false
        profile = null
        plan = null
        cart = null
        favorites = emptySet()
        checked = emptySet()
        editing = false
        draft = Profile()
        onboardingStep = 0
        onboardingError = null
        voiceBusy = false
        voiceStage = null
        voiceResult = null
        selectedDay = 0
        backStack.clear()
        store.clear()
        analytics.setEnabled(true)
        lastTrackedScreen = null
        clearUpdateDownloadState()
        updateInfo = null
        updateChecking = false
        lastUpdateCheck = null
        skippedUpdateVersion = null
        productChoices = emptyMap()
        cookingProgress = emptyMap()
        pinnedMeals = emptyMap()
        identity = UserIdentity()
        identitySaving = false
        identityError = null
        communityUid = null
        ideas = emptyList()
        doneIdeas = emptyList()
        previousWinner = null
        previousWinnerWeekId = Weeks.previousWeekId()
        ideasWeekId = Weeks.weekId()
        ideasLoaded = false
        ideasLoading = false
        ideasError = null
        ideasSubmitting = false
        likesInFlight = emptySet()
        commentsByIdea = emptyMap()
        commentsLoading = emptySet()
        commentSubmitting = emptySet()
        notifications = emptyList()
        notificationsLoading = false
        notificationsError = null
        // keep the price snapshot, but return every ingredient to its default product
        catalog = buildCatalog(baseCatalog, magnitMeta ?: baseCatalog.meta, catalog.alternatives, emptyMap())
        generator = MenuGenerator(catalog)
        screen = Screen.Welcome
        message = "Все данные удалены"
    }

    // -------------------------------- Helpers -------------------------------

    fun recipe(id: String): Recipe? = catalog.recipeById[id]

    fun ingredient(id: String): Ingredient? = catalog.ingredientById[id]

    fun consumeMessage() {
        message = null
    }

    fun pantryIngredients(): List<Ingredient> = pantryIds.mapNotNull { catalog.ingredientById[it] }

    companion object {
        private const val STALE_PRICES_MS = 24 * 60 * 60 * 1000L
        private const val MAIN_SEARCH_LIMIT = 20
        private const val REQUEST_DELAY_MS = 120L

        fun factory(app: Application): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(app) as T
        }
    }
}
