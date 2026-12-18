package com.example.concertx.ui.detail

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.updateLayoutParams
import androidx.core.widget.NestedScrollView
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.MarkerOptions

import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.data.local.dao.TransactionDao
import com.example.concertx.data.local.preferences.SessionManager
import com.example.concertx.data.model.Concert
import com.example.concertx.databinding.ActivityConcertDetailBinding
import com.example.concertx.ui.components.QuantityStepperBinder
import com.example.concertx.ui.components.SignalPlateDrawable
import com.example.concertx.util.Formatters
import com.example.concertx.util.applyWindowInsets
import com.example.concertx.util.enableDarkEdgeToEdge
import com.example.concertx.util.setPoster

private const val MAP_ZOOM = 15f
private const val SCRIM_EXTRA_HEIGHT_DP = 48
private const val TOP_BAR_FADE_MILLIS = 150L

class ConcertDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConcertDetailBinding
    private lateinit var concertDao: ConcertDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var sessionManager: SessionManager
    private lateinit var stepperBinder: QuantityStepperBinder

    private var currentStock = 0
    private var isTopBarShown = false

    companion object {
        const val EXTRA_CONCERT_ID = "extra_concert_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableDarkEdgeToEdge()
        binding = ActivityConcertDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val dbHelper = DatabaseHelper.getInstance(this)
        concertDao = ConcertDao(dbHelper)
        transactionDao = TransactionDao(dbHelper)
        sessionManager = SessionManager(this)
        stepperBinder = QuantityStepperBinder(binding.stepperDetail.tilQuantity)

        setupDockPlate()
        setupInsets()
        setupTopBar()
        loadSelectedConcert()
    }

    private fun loadSelectedConcert() {
        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        val concert = concertDao.getById(concertId)

        if (concert == null) {
            showToast("Concert not found")
            finish()
            return
        }

        bindConcert(concert)
        setupMap(concert)
        setupBuyForm(concert)
    }

    private fun setupDockPlate() {
        val cornerLarge = resources.getDimension(R.dimen.corner_large)
        binding.layoutDockBuy.background = SignalPlateDrawable.create(
            context = this,
            topStartRadius = cornerLarge,
            bottomRadius = 0f,
        )
    }

    private fun setupInsets() {
        val spacing = resources.getDimensionPixelSize(R.dimen.space_16)
        binding.root.applyWindowInsets { bars, keyboard ->
            applyHeroInsets(bars.top, spacing)

            binding.root.setPadding(bars.left, 0, bars.right, 0)
            binding.appBarDetail.setPadding(
                binding.appBarDetail.paddingLeft,
                bars.top,
                binding.appBarDetail.paddingRight,
                0,
            )
            binding.layoutDockBuy.setPadding(
                spacing,
                spacing,
                spacing,
                spacing + maxOf(bars.bottom, keyboard.bottom),
            )
        }
    }

    private fun applyHeroInsets(topInset: Int, spacing: Int) {
        val scrimExtra = (SCRIM_EXTRA_HEIGHT_DP * resources.displayMetrics.density).toInt()
        binding.btnBackDetail.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = topInset + spacing
        }
        binding.viewHeroScrim.updateLayoutParams {
            height = topInset + scrimExtra
        }
    }

    private fun setupTopBar() {
        binding.btnBackDetail.setOnClickListener {
            finish()
        }
        binding.btnBackAppBar.setOnClickListener {
            finish()
        }
        binding.scrollDetail.setOnScrollChangeListener(
            NestedScrollView.OnScrollChangeListener { _, _, scrollY, _, _ ->
                val revealOffset = binding.heroContainer.height - binding.appBarDetail.height
                updateTopBar(scrollY >= revealOffset)
            },
        )
    }

    private fun updateTopBar(isVisible: Boolean) {
        if (isVisible == isTopBarShown) {
            return
        }

        isTopBarShown = isVisible
        val topBar = binding.appBarDetail

        if (isVisible) {
            topBar.visibility = View.VISIBLE
            topBar.animate().alpha(1f).setDuration(TOP_BAR_FADE_MILLIS).start()
        } else {
            topBar.animate().alpha(0f).setDuration(TOP_BAR_FADE_MILLIS).withEndAction {
                if (!isTopBarShown) {
                    topBar.visibility = View.INVISIBLE
                }
            }.start()
        }
    }

    private fun bindConcert(concert: Concert) {
        binding.ivDetailHero.setPoster(concert.image)
        binding.tvDetailTitle.text = concert.title
        binding.tvAppBarTitle.text = concert.title
        binding.tvDetailArtist.text = concert.artist
        binding.tvDetailDate.text = Formatters.formatDetailDate(concert.date)
        binding.tvDetailLocation.text = Formatters.formatLocation(concert.venue, concert.city)
        binding.tvDetailDescription.text = concert.description
        binding.tvDetailPrice.text = Formatters.formatPrice(concert.price)
        updateStockDisplay(concert.stock)
    }

    private fun updateStockDisplay(stock: Int) {
        currentStock = stock
        val colorId = if (stock > 0) R.color.on_surface_variant else R.color.error
        binding.tvDetailStock.text = if (stock > 0) "$stock left" else "Sold out"
        binding.tvDetailStock.setTextColor(ContextCompat.getColor(this, colorId))
        binding.stepperDetail.tilQuantity.isEnabled = stock > 0
        refreshBuyEnabled()
    }

    private fun setupMap(concert: Concert) {
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync { googleMap ->
            val venuePosition = LatLng(concert.latitude, concert.longitude)
            val markerOptions = MarkerOptions()
                .position(venuePosition)
                .title(concert.venue)
                .snippet(concert.city)
            googleMap.setMapStyle(MapStyleOptions.loadRawResourceStyle(this, R.raw.map_style_dark))
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(venuePosition, MAP_ZOOM))
            googleMap.addMarker(markerOptions)?.showInfoWindow()
        }
    }

    private fun setupBuyForm(concert: Concert) {
        bindStepper("")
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
        val enteredQuantity = stepperBinder.getCurrentText().trim().toIntOrNull()
        val isQuantityValid = enteredQuantity != null && enteredQuantity > 0
        binding.btnBuyTickets.isEnabled = currentStock > 0 && isQuantityValid
    }

    private fun handleBuyClick(concert: Concert) {
        val quantityText = stepperBinder.getCurrentText().trim()
        val quantity = readValidQuantity(quantityText) ?: return

        val userId = sessionManager.getCurrentUserId()
        if (userId == -1L) {
            showToast("Session expired. Please log in again")
            finish()
            return
        }

        val isPurchased = transactionDao.purchase(userId, concert.concertId, quantity)
        if (!isPurchased) {
            showToast("Purchase failed. Please try again")
            return
        }

        updateStockDisplay(currentStock - quantity)
        bindStepper("")
        val ticketLabel = if (quantity == 1) "ticket" else "tickets"
        showToast("Purchased $quantity $ticketLabel for ${concert.title}")
    }

    private fun readValidQuantity(quantityText: String): Int? {
        if (quantityText.isEmpty()) {
            showToast("Please enter a quantity")
            return null
        }

        val quantity = quantityText.toIntOrNull()
        if (quantity == null || quantity <= 0) {
            showToast("Quantity must be a number above 0")
            return null
        }

        if (quantity > currentStock) {
            val ticketLabel = if (currentStock == 1) "ticket" else "tickets"
            showToast("Only $currentStock $ticketLabel left")
            return null
        }

        return quantity
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
