package com.example.psxscanner.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.psxscanner.data.AppTab
import com.example.psxscanner.data.FilterState
import com.example.psxscanner.data.PsxDataset
import com.example.psxscanner.data.PsxReferenceData
import com.example.psxscanner.data.PsxRepository
import com.example.psxscanner.data.ScoreWeights
import com.example.psxscanner.data.ScoredStock
import com.example.psxscanner.data.SectorSummary
import com.example.psxscanner.data.SipInput
import com.example.psxscanner.data.SipResult
import com.example.psxscanner.data.SortKey
import com.example.psxscanner.data.StatusFilter
import com.example.psxscanner.data.StockScorer
import com.example.psxscanner.data.StrategyPreset
import com.example.psxscanner.data.SureVerdict
import com.example.psxscanner.data.VerdictFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScannerUiState(
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val githubUrl: String = PsxRepository.DEFAULT_GITHUB_RAW_URL,
    val autoRefreshEnabled: Boolean = true,
    val lastSyncedAtMillis: Long = 0L,
    val showGitHubSettingsDialog: Boolean = false,
    val activeTab: AppTab = AppTab.SCREENER,
    val dataset: PsxDataset = PsxDataset(
        stocks = PsxReferenceData.BASELINE_STOCKS,
        lastUpdated = "--",
        shariahSource = "--",
        shariahAsOf = "",
        warnings = emptyList(),
        statusBadgeLabel = "Loading Data...",
        isDemo = false
    ),
    val filters: FilterState = FilterState(),
    val selectedPreset: StrategyPreset = StrategyPreset.COMPOUNDER,
    val weights: ScoreWeights = StrategyPreset.COMPOUNDER.weights,
    val weightsExpanded: Boolean = false,
    val moreFiltersExpanded: Boolean = false,
    val warningsExpanded: Boolean = false,
    val sortKey: SortKey = SortKey.VERDICT,
    val sortAsc: Boolean = true,
    val sectors: List<String> = emptyList(),
    val filteredStocks: List<ScoredStock> = emptyList(),
    val sectorSummaries: List<SectorSummary> = emptyList(),
    val strongCount: Int = 0,
    val watchVerdictCount: Int = 0,
    val avoidCount: Int = 0,
    val passScreenCount: Int = 0,
    val watchCount: Int = 0,
    val topPick: ScoredStock? = null,
    val avgDividendYield: Double? = null,
    val avgTradedValue: Double? = null,
    val highLiquidityCount: Int = 0,
    val selectedStock: ScoredStock? = null,
    val sipInput: SipInput = SipInput(),
    val sipResult: SipResult = StockScorer.calculateSip(SipInput()),
    val snackbarMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PsxRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    init {
        val config = repository.loadSyncConfig()
        _uiState.update {
            it.copy(
                githubUrl = config.url,
                autoRefreshEnabled = config.autoRefreshEnabled,
                lastSyncedAtMillis = config.lastSyncedAtMillis
            )
        }
        viewModelScope.launch {
            val initialDataset = repository.loadInitialDataset()
            applyDataset(initialDataset, message = null)
            if (config.autoRefreshEnabled) {
                syncFromGitHub(isAuto = true)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onAppResumed() {
        val current = _uiState.value
        if (!current.autoRefreshEnabled || current.isSyncing || current.isLoading) return
        val ageMs = System.currentTimeMillis() - current.lastSyncedAtMillis
        if (current.lastSyncedAtMillis == 0L || ageMs >= AUTO_REFRESH_INTERVAL_MS) {
            syncFromGitHub(isAuto = true)
        }
    }

    fun syncFromGitHub(isAuto: Boolean = false) {
        if (_uiState.value.isSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val result = repository.fetchFromGitHub()
            val refreshedConfig = repository.loadSyncConfig()
            result.onSuccess { dataset ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        githubUrl = refreshedConfig.url,
                        lastSyncedAtMillis = refreshedConfig.lastSyncedAtMillis
                    )
                }
                applyDataset(
                    dataset = dataset,
                    message = "Synced ${dataset.stocks.size} stocks from GitHub (${dataset.lastUpdated})"
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        snackbarMessage = if (isAuto) null else (err.message ?: "Unable to fetch psx_data.json from GitHub.")
                    )
                }
            }
        }
    }

    fun openGitHubSettings() {
        _uiState.update { it.copy(showGitHubSettingsDialog = true) }
    }

    fun closeGitHubSettings() {
        _uiState.update { it.copy(showGitHubSettingsDialog = false) }
    }

    fun saveGitHubSettingsAndSync(url: String, autoRefreshEnabled: Boolean) {
        val cleanUrl = url.trim().ifBlank { PsxRepository.DEFAULT_GITHUB_RAW_URL }
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            _uiState.update { it.copy(snackbarMessage = "Please enter a valid https:// raw JSON URL.") }
            return
        }
        repository.saveSyncConfig(cleanUrl, autoRefreshEnabled)
        _uiState.update {
            it.copy(
                githubUrl = cleanUrl,
                autoRefreshEnabled = autoRefreshEnabled,
                showGitHubSettingsDialog = false
            )
        }
        syncFromGitHub(isAuto = false)
    }

    fun reloadBundledData(showToast: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, showGitHubSettingsDialog = false) }
            val dataset = repository.clearCacheAndLoadBundled()
            _uiState.update { it.copy(lastSyncedAtMillis = 0L) }
            applyDataset(
                dataset,
                if (showToast && !dataset.isDemo) "Loaded bundled psx_data.json"
                else if (showToast && dataset.isDemo) "psx_data.json not found — showing demo placeholders"
                else null
            )
        }
    }

    fun importJsonUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = repository.loadFromUri(uri)
            result.onSuccess { dataset ->
                applyDataset(dataset, "Loaded ${dataset.stocks.size} stocks from JSON")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        snackbarMessage = err.message ?: "Invalid JSON file format."
                    )
                }
            }
        }
    }

    private fun applyDataset(dataset: PsxDataset, message: String?) {
        val sectors = dataset.stocks
            .filter { it.shariah && it.kmi30 }
            .map { it.sector }
            .distinct()
            .sorted()

        _uiState.update { current ->
            val keepSector = if (current.filters.sector in sectors) current.filters.sector else "ALL"
            val updated = current.copy(
                isLoading = false,
                dataset = dataset,
                sectors = sectors,
                filters = current.filters.copy(sector = keepSector),
                selectedStock = null,
                snackbarMessage = message
            )
            recompute(updated)
        }
    }

    fun updateQuery(query: String) = updateFilters { it.copy(query = query) }
    fun updateVerdict(verdict: VerdictFilter) = updateFilters { it.copy(verdict = verdict) }
    fun updateSector(sector: String) = updateFilters { it.copy(sector = sector) }
    fun updateStatus(status: StatusFilter) = updateFilters { it.copy(status = status) }
    fun updateLiquidity(liquidity: com.example.psxscanner.data.LiquidityFilter) = updateFilters { it.copy(liquidity = liquidity) }
    fun toggleInvestableOnly() = updateFilters { it.copy(investableOnly = !it.investableOnly) }
    fun toggleUsd() = updateFilters { it.copy(usdOnly = !it.usdOnly) }
    fun toggleLowDebt() = updateFilters { it.copy(lowDebtOnly = !it.lowDebtOnly) }
    fun toggleHighDiv() = updateFilters { it.copy(highDivOnly = !it.highDivOnly) }
    fun toggleNoCircDebt() = updateFilters { it.copy(noCircDebtOnly = !it.noCircDebtOnly) }

    fun resetFilters() {
        _uiState.update { current ->
            recompute(current.copy(filters = FilterState(), sortKey = SortKey.VERDICT, sortAsc = true))
        }
    }

    private fun updateFilters(transform: (FilterState) -> FilterState) {
        _uiState.update { current ->
            recompute(current.copy(filters = transform(current.filters)))
        }
    }

    fun applyPreset(preset: StrategyPreset) {
        _uiState.update { current ->
            recompute(current.copy(selectedPreset = preset, weights = preset.weights))
        }
    }

    fun updateWeights(weights: ScoreWeights) {
        _uiState.update { current ->
            recompute(current.copy(weights = weights))
        }
    }

    fun toggleWeightsExpanded() {
        _uiState.update { it.copy(weightsExpanded = !it.weightsExpanded) }
    }

    fun toggleMoreFiltersExpanded() {
        _uiState.update { it.copy(moreFiltersExpanded = !it.moreFiltersExpanded) }
    }

    fun toggleWarningsExpanded() {
        _uiState.update { it.copy(warningsExpanded = !it.warningsExpanded) }
    }

    fun selectSort(key: SortKey) {
        _uiState.update { current ->
            val newAsc = if (current.sortKey == key) !current.sortAsc else key.defaultAsc
            recompute(current.copy(sortKey = key, sortAsc = newAsc))
        }
    }

    fun openStockDetail(stock: ScoredStock) {
        _uiState.update { it.copy(selectedStock = stock) }
    }

    fun closeStockDetail() {
        _uiState.update { it.copy(selectedStock = null) }
    }

    fun updateSip(transform: (SipInput) -> SipInput) {
        _uiState.update { current ->
            val nextInput = transform(current.sipInput)
            current.copy(
                sipInput = nextInput,
                sipResult = StockScorer.calculateSip(nextInput)
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun recompute(state: ScannerUiState): ScannerUiState {
        val allScored = state.dataset.stocks.map { StockScorer.scoreStock(it, state.weights) }
        val kmi30All = allScored.filter { it.raw.shariah && it.raw.kmi30 }
        val f = state.filters
        val q = f.query.trim().lowercase()

        val strongCount = kmi30All.count { it.verdict == SureVerdict.STRONG }
        val watchVerdictCount = kmi30All.count { it.verdict == SureVerdict.WATCH }
        val avoidCount = kmi30All.count { it.verdict == SureVerdict.AVOID }

        val filtered = kmi30All.filter { sc ->
            val r = sc.raw
            when (f.verdict) {
                VerdictFilter.ALL -> Unit
                VerdictFilter.STRONG -> if (sc.verdict != SureVerdict.STRONG) return@filter false
                VerdictFilter.WATCH -> if (sc.verdict != SureVerdict.WATCH) return@filter false
                VerdictFilter.AVOID -> if (sc.verdict != SureVerdict.AVOID) return@filter false
            }
            if (q.isNotEmpty() && !("${r.symbol} ${r.name} ${r.sector} ${r.notes.group}".lowercase().contains(q))) return@filter false
            if (f.sector != "ALL" && r.sector != f.sector) return@filter false
            if (f.investableOnly && r.status != "investable") return@filter false
            when (f.status) {
                StatusFilter.ALL -> Unit
                StatusFilter.INVESTABLE -> if (r.status != "investable") return@filter false
                StatusFilter.INV_WATCH -> if (r.status == "exclude") return@filter false
                StatusFilter.WATCH -> if (r.status != "watch") return@filter false
                StatusFilter.EXCLUDE -> if (r.status != "exclude") return@filter false
            }
            if (f.liquidity.minTradedPkr > 0.0 && (r.tradedValueToday ?: 0.0) < f.liquidity.minTradedPkr) return@filter false
            if (f.usdOnly && !(r.notes.usdHedge.contains("Strong") || r.notes.usdHedge.contains("USD"))) return@filter false
            if (f.lowDebtOnly && !r.isBank && (r.debtToEquity == null || r.debtToEquity >= 0.6)) return@filter false
            if (f.highDivOnly && (r.divYield == null || r.divYield <= 6.0)) return@filter false
            if (f.noCircDebtOnly && r.notes.circularDebtRisk) return@filter false
            true
        }

        val sorted = sortStocks(filtered, state.sortKey, state.sortAsc)
        val passCount = kmi30All.count { it.raw.status == "investable" }
        val watchCount = kmi30All.count { it.raw.status == "watch" }
        // Top Pick strictly comes from verified STRONG picks (rank by checks passed, score, liquidity)
        val topPick = kmi30All
            .filter { it.verdict == SureVerdict.STRONG }
            .sortedWith(
                compareByDescending<ScoredStock> { it.checksPassed }
                    .thenByDescending { it.score }
                    .thenByDescending { it.raw.tradedValueToday ?: 0.0 }
            )
            .firstOrNull()
        val validDivs = sorted.mapNotNull { it.raw.divYield }
        val avgDiv = if (validDivs.isNotEmpty()) validDivs.average() else null
        val validTraded = sorted.mapNotNull { it.raw.tradedValueToday }
        val avgTraded = if (validTraded.isNotEmpty()) validTraded.average() else null
        val highLiqCount = kmi30All.count { (it.raw.tradedValueToday ?: 0.0) >= 50_000_000.0 }
        val sectorSummaries = StockScorer.buildSectorSummaries(allScored)

        return state.copy(
            filteredStocks = sorted,
            sectorSummaries = sectorSummaries,
            strongCount = strongCount,
            watchVerdictCount = watchVerdictCount,
            avoidCount = avoidCount,
            passScreenCount = passCount,
            watchCount = watchCount,
            topPick = topPick,
            avgDividendYield = avgDiv,
            avgTradedValue = avgTraded,
            highLiquidityCount = highLiqCount
        )
    }

    private fun sortStocks(list: List<ScoredStock>, key: SortKey, asc: Boolean): List<ScoredStock> {
        if (key == SortKey.VERDICT) {
            val base = compareBy<ScoredStock> { it.verdict.rank }
                .thenByDescending { it.checksPassed }
                .thenByDescending { it.score }
                .thenByDescending { it.raw.tradedValueToday ?: 0.0 }
            return if (asc) list.sortedWith(base) else list.sortedWith(base.reversed())
        }
        val comparator = when (key) {
            SortKey.VERDICT -> compareBy<ScoredStock> { it.verdict.rank }
            SortKey.SCORE -> compareBy<ScoredStock> { it.score }
            SortKey.SYMBOL -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.symbol }
            SortKey.SECTOR -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.raw.sector }
            SortKey.PRICE -> nullsLastDoubleComparator(asc) { it.raw.price }
            SortKey.LIQUIDITY -> nullsLastDoubleComparator(asc) { it.raw.tradedValueToday }
            SortKey.PE -> nullsLastDoubleComparator(asc) { it.raw.pe }
            SortKey.PB -> nullsLastDoubleComparator(asc) { it.raw.pb }
            SortKey.ROE -> nullsLastDoubleComparator(asc) { it.raw.roe }
            SortKey.EPS_GROWTH -> nullsLastDoubleComparator(asc) { it.raw.epsGrowth }
            SortKey.DEBT_TO_EQUITY -> nullsLastDoubleComparator(asc) { it.raw.debtToEquity }
            SortKey.DIV_YIELD -> nullsLastDoubleComparator(asc) { it.raw.divYield }
            SortKey.POS_52W -> nullsLastDoubleComparator(asc) { it.pos52w }
        }
        return if (key == SortKey.SCORE || key == SortKey.SYMBOL || key == SortKey.SECTOR) {
            if (asc) list.sortedWith(comparator) else list.sortedWith(comparator.reversed())
        } else {
            list.sortedWith(comparator)
        }
    }

    private fun nullsLastDoubleComparator(asc: Boolean, selector: (ScoredStock) -> Double?): Comparator<ScoredStock> {
        return Comparator { a, b ->
            val va = selector(a)
            val vb = selector(b)
            when {
                va == null && vb == null -> 0
                va == null -> 1
                vb == null -> -1
                asc -> va.compareTo(vb)
                else -> vb.compareTo(va)
            }
        }
    }

    companion object {
        private const val AUTO_REFRESH_INTERVAL_MS = 15L * 60L * 1000L
        private const val TOP_PICK_MIN_LIQUIDITY_PKR = 10_000_000.0
    }
}
