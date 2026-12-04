package com.example.concertx.ui.detail

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.concertx.BuildConfig
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.data.local.dao.TransactionDao
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.data.model.Concert
import com.example.concertx.data.model.PurchaseResult
import com.example.concertx.databinding.ActivityConcertDetailBinding
import com.example.concertx.ui.components.QuantityStepperBinder
import com.example.concertx.ui.components.SignalPlateDrawable
import com.example.concertx.ui.home.LOCATION_SEPARATOR
import com.example.concertx.ui.home.setPoster
import com.example.concertx.util.Formatters
import com.example.concertx.util.QuantityCheck
import com.example.concertx.util.QuantityRules
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapColorScheme
import com.google.android.gms.maps.model.MarkerOptions
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DEFAULT_API_KEY = "DEFAULT_API_KEY"
private const val COORDINATES_FORMAT = "%.4f, %.4f"
private const val MAP_ZOOM = 15f
private const val LARGE_FONT_SCALE = 1.5f
private const val MIN_TICKET_QUANTITY = 1

class ConcertDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConcertDetailBinding
    private lateinit var concertDao: ConcertDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var sessionManager: SessionManager
    private lateinit var stepperBinder: QuantityStepperBinder

    private var currentStock: Int = 0
    private var isPurchasing = false

    companion object {
        const val EXTRA_CONCERT_ID = "extra_concert_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConcertDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val dbHelper = DatabaseHelper.getInstance(this)
        concertDao = ConcertDao(dbHelper)
        transactionDao = TransactionDao(dbHelper)
        sessionManager = SessionManager(this)
        stepperBinder = QuantityStepperBinder(
            stepperLayout = binding.stepperDetail.tilStepper,
            minQuantity = MIN_TICKET_QUANTITY,
        )

        setupDockPlate()
        setupLargeFontLayout()
        setupWindowInsets()
        binding.btnBackDetail.setOnClickListener {
            finish()
        }

        val mapFragment = findOrAddMapFragment()
        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        loadConcert(concertId, mapFragment)
    }

    private fun loadConcert(concertId: Int, mapFragment: SupportMapFragment?) {
        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) { concertDao.getById(concertId) }

            if (loaded == null) {
                showToast(R.string.err_generic)
                finish()
                return@launch
            }

            bindConcertData(loaded)
            showVenue(loaded, mapFragment)
            setupBuy(loaded)
        }
    }

    private fun setupDockPlate() {
        val cornerLarge = resources.getDimension(R.dimen.corner_large)
        binding.dockBuyBar.background = SignalPlateDrawable.create(
            context = this,
            topStartRadius = cornerLarge,
            bottomRadius = 0f,
        )
    }

    private fun setupLargeFontLayout() {
        if (resources.configuration.fontScale < LARGE_FONT_SCALE) {
            return
        }

        val spacing = resources.getDimensionPixelSize(R.dimen.space_12)
        val matchWidth = ViewGroup.LayoutParams.MATCH_PARENT
        val stepperParams = binding.stepperWrapper.layoutParams as LinearLayout.LayoutParams
        val buyParams = binding.btnBuyTickets.layoutParams as LinearLayout.LayoutParams

        binding.rowBuy.orientation = LinearLayout.VERTICAL
        stepperParams.width = matchWidth
        buyParams.width = matchWidth
        buyParams.weight = 0f
        buyParams.marginStart = 0
        buyParams.topMargin = spacing
        binding.stepperWrapper.layoutParams = stepperParams
        binding.btnBuyTickets.layoutParams = buyParams
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val spacing = resources.getDimensionPixelSize(R.dimen.space_16)
            val backParams = binding.btnBackDetail.layoutParams as? ViewGroup.MarginLayoutParams
            backParams?.topMargin = systemBars.top + spacing
            binding.btnBackDetail.layoutParams = backParams

            binding.dockBuyBar.setPadding(spacing, spacing, spacing, spacing + systemBars.bottom)
            insets
        }
    }

    private fun bindConcertData(concert: Concert) {
        binding.ivDetailHero.setPoster(concert.image)
        binding.tvDetailTitle.text = concert.title
        binding.tvDetailArtist.text = concert.artist
        binding.tvDetailDate.text = Formatters.dateDetail(concert.date)
        binding.tvDetailLocation.text = formatLocation(concert)
        binding.tvDetailDescription.text = concert.description
        binding.tvDetailPrice.text = Formatters.price(concert.price)

        val isPast = Formatters.isPast(concert.date)
        binding.tvDetailChipPast.visibility = if (isPast) View.VISIBLE else View.GONE

        updateStockDisplay(concert.stock)
    }

    private fun formatLocation(concert: Concert): String {
        return "${concert.venue}$LOCATION_SEPARATOR${concert.city}"
    }

    private fun updateStockDisplay(stock: Int) {
        currentStock = stock
        if (stock > 0) {
            binding.tvDetailStock.text = getString(R.string.stock_left, stock)
            binding.tvDetailStock.setTextColor(
                ContextCompat.getColor(this, R.color.cx_on_surface_variant),
            )
            binding.stepperDetail.tilStepper.isEnabled = true
        } else {
            binding.tvDetailStock.text = getString(R.string.stock_sold_out)
            binding.tvDetailStock.setTextColor(ContextCompat.getColor(this, R.color.cx_error))
            binding.stepperDetail.tilStepper.isEnabled = false
        }
    }

    private fun setupBuy(concert: Concert) {
        bindStepper(stepperBinder.currentText())
        binding.btnBuyTickets.setOnClickListener {
            handleBuyClick(concert)
        }
    }

    private fun bindStepper(text: String) {
        stepperBinder.bind(text, maxQuantity = currentStock) {
            refreshBuyEnabled()
        }
        refreshBuyEnabled()
    }

    private fun refreshBuyEnabled() {
        val hasStock = currentStock > 0
        val hasQuantity = QuantityRules.isPositiveNumber(stepperBinder.currentText())
        binding.btnBuyTickets.isEnabled = hasStock && hasQuantity && !isPurchasing
    }

    private fun showToast(messageId: Int, vararg formatArgs: Any) {
        Toast.makeText(this, getString(messageId, *formatArgs), Toast.LENGTH_SHORT).show()
    }

    private fun handleBuyClick(concert: Concert) {
        if (isPurchasing) {
            return
        }

        when (val check = QuantityRules.check(stepperBinder.currentText(), currentStock)) {
            is QuantityCheck.Empty -> showToast(R.string.err_qty_empty)
            is QuantityCheck.NotPositive -> showToast(R.string.err_qty_invalid)
            is QuantityCheck.OverLimit -> showToast(R.string.err_qty_stock, check.limit)
            is QuantityCheck.Valid -> purchase(concert, check.quantity)
        }
    }

    private fun purchase(concert: Concert, quantity: Int) {
        val userId = sessionManager.current()
        if (userId == -1L) {
            showToast(R.string.err_generic)
            finish()
            return
        }

        isPurchasing = true
        refreshBuyEnabled()
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                transactionDao.purchase(userId, concert.concertId, quantity)
            }

            isPurchasing = false
            handlePurchaseResult(result, concert, quantity)
        }
    }

    private suspend fun handlePurchaseResult(
        result: PurchaseResult,
        concert: Concert,
        quantity: Int,
    ) {
        when (result) {
            is PurchaseResult.Success -> handlePurchaseSuccess(concert, quantity)
            is PurchaseResult.OutOfStock -> {
                showToast(R.string.err_qty_stock, result.stockLeft)
                updateStockDisplay(result.stockLeft)
                bindStepper("")
            }
            is PurchaseResult.Error -> {
                showToast(R.string.err_generic)
                refreshBuyEnabled()
            }
        }
    }

    private suspend fun handlePurchaseSuccess(concert: Concert, quantity: Int) {
        showToast(R.string.msg_buy_success, quantity, concert.title)

        val updated = withContext(Dispatchers.IO) { concertDao.getById(concert.concertId) }
        val newStock = updated?.stock ?: (currentStock - quantity)
        updateStockDisplay(newStock)
        bindStepper("")
    }

    private fun isMapAvailable(): Boolean {
        val mapsApiKey = BuildConfig.MAPS_API_KEY
        val hasRealKey = mapsApiKey.isNotBlank() && mapsApiKey != DEFAULT_API_KEY
        val playServicesStatus = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(this)
        val hasPlayServices = playServicesStatus == ConnectionResult.SUCCESS
        return hasRealKey && hasPlayServices
    }

    private fun findOrAddMapFragment(): SupportMapFragment? {
        if (!isMapAvailable()) {
            return null
        }

        val existing = supportFragmentManager.findFragmentById(R.id.map_container)
        if (existing is SupportMapFragment) {
            return existing
        }

        val options = GoogleMapOptions().liteMode(true).mapColorScheme(MapColorScheme.DARK)
        val mapFragment = SupportMapFragment.newInstance(options)
        supportFragmentManager.beginTransaction()
            .replace(R.id.map_container, mapFragment)
            .commitNow()
        return mapFragment
    }

    private fun showVenue(concert: Concert, mapFragment: SupportMapFragment?) {
        if (mapFragment == null) {
            showMapFallback(concert)
            return
        }

        mapFragment.getMapAsync { googleMap ->
            val position = LatLng(concert.latitude, concert.longitude)
            val marker = MarkerOptions()
                .position(position)
                .title(concert.venue)
                .snippet(concert.city)
            googleMap.addMarker(marker)
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(position, MAP_ZOOM))
        }
    }

    private fun showMapFallback(concert: Concert) {
        binding.mapContainer.visibility = View.GONE
        binding.mapFallbackCard.root.visibility = View.VISIBLE
        binding.mapFallbackCard.tvFallbackVenue.text = formatLocation(concert)
        binding.mapFallbackCard.tvFallbackCoords.text = String.format(
            Locale.ENGLISH,
            COORDINATES_FORMAT,
            concert.latitude,
            concert.longitude,
        )
    }
}
