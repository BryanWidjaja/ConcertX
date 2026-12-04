package com.example.concertx.ui.detail

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.concertx.R
import com.example.concertx.data.local.DatabaseHelper
import com.example.concertx.data.local.dao.ConcertDao
import com.example.concertx.data.local.dao.TransactionDao
import com.example.concertx.data.local.prefs.SessionManager
import com.example.concertx.data.model.Concert
import com.example.concertx.data.model.PurchaseResult
import com.example.concertx.databinding.ActivityConcertDetailBinding
import com.example.concertx.ui.components.QuantityStepperBinder
import com.example.concertx.util.Formatters
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMapOptions
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.util.Locale

private const val DRAWABLE_RESOURCE_TYPE = "drawable"
private const val DEFAULT_API_KEY = "DEFAULT_API_KEY"
private const val MAPS_API_KEY_META_DATA = "com.google.android.geo.API_KEY"
private const val COORDINATES_FORMAT = "%.4f, %.4f"
private const val LOCATION_SEPARATOR = " · "
private const val MAP_ZOOM = 15f

class ConcertDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConcertDetailBinding
    private lateinit var concertDao: ConcertDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var sessionManager: SessionManager

    private var currentStock: Int = 0
    private var stepperBinder: QuantityStepperBinder? = null
    private var concert: Concert? = null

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

        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        val loaded = concertDao.getById(concertId)
        if (loaded == null) {
            Toast.makeText(this, R.string.err_generic, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        concert = loaded
        currentStock = loaded.stock

        bindConcertData(loaded)
        setupMap(loaded)
        setupStepperAndBuy(loaded)
        setupWindowInsets()

        binding.btnBackDetail.setOnClickListener {
            finish()
        }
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
        val drawableId = resources.getIdentifier(concert.image, DRAWABLE_RESOURCE_TYPE, packageName)
        if (drawableId != 0) {
            binding.ivDetailHero.setImageResource(drawableId)
        } else {
            binding.ivDetailHero.setImageResource(R.drawable.ic_poster_placeholder)
        }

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
            binding.btnBuyTickets.isEnabled = false
        }
    }

    private fun setupStepperAndBuy(concert: Concert) {
        stepperBinder = QuantityStepperBinder(
            stepperLayout = binding.stepperDetail.tilStepper,
            minQuantity = 0,
            maxStock = currentStock,
        ) { quantity ->
            binding.btnBuyTickets.isEnabled = (quantity > 0 && quantity <= currentStock)
        }

        binding.btnBuyTickets.setOnClickListener {
            handleBuyClick(concert)
        }
    }

    private fun handleBuyClick(concert: Concert) {
        val quantity = stepperBinder?.currentValue() ?: 0
        if (quantity <= 0) {
            Toast.makeText(this, R.string.err_qty_invalid, Toast.LENGTH_SHORT).show()
            return
        }
        if (quantity > currentStock) {
            val message = getString(R.string.err_qty_stock, currentStock)
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            return
        }

        val userId = sessionManager.current()
        if (userId == -1L) {
            Toast.makeText(this, R.string.err_generic, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val result = transactionDao.purchase(userId, concert.concertId, quantity)
        handlePurchaseResult(result, concert, quantity)
    }

    private fun handlePurchaseResult(result: PurchaseResult, concert: Concert, quantity: Int) {
        when (result) {
            is PurchaseResult.Success -> handlePurchaseSuccess(concert, quantity)
            is PurchaseResult.OutOfStock -> {
                val message = getString(R.string.err_qty_stock, result.stockLeft)
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                updateStockDisplay(result.stockLeft)
            }
            is PurchaseResult.Error -> {
                Toast.makeText(this, R.string.err_generic, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handlePurchaseSuccess(concert: Concert, quantity: Int) {
        val message = getString(R.string.msg_buy_success, quantity, concert.title)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

        stepperBinder?.setValue(0)
        val updated = concertDao.getById(concert.concertId)
        val newStock = updated?.stock ?: (currentStock - quantity)
        updateStockDisplay(newStock)

        stepperBinder = QuantityStepperBinder(
            stepperLayout = binding.stepperDetail.tilStepper,
            maxStock = newStock,
        ) { newQuantity ->
            binding.btnBuyTickets.isEnabled = (newQuantity > 0 && newQuantity <= newStock)
        }
    }

    private fun readMapApiKey(): String? {
        try {
            val appInfo = packageManager.getApplicationInfo(
                packageName,
                PackageManager.GET_META_DATA,
            )
            return appInfo.metaData?.getString(MAPS_API_KEY_META_DATA)
        } catch (error: PackageManager.NameNotFoundException) {
            return null
        }
    }

    private fun setupMap(concert: Concert) {
        val apiKey = readMapApiKey()

        if (apiKey.isNullOrBlank() || apiKey == DEFAULT_API_KEY) {
            showMapFallback(concert)
            return
        }

        try {
            val mapFragment = SupportMapFragment.newInstance(
                GoogleMapOptions().liteMode(true),
            )
            supportFragmentManager.beginTransaction()
                .replace(R.id.map_container, mapFragment)
                .commit()

            mapFragment.getMapAsync { googleMap ->
                val position = LatLng(concert.latitude, concert.longitude)
                googleMap.addMarker(MarkerOptions().position(position).title(concert.venue))
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(position, MAP_ZOOM))
                binding.mapFallbackCard.root.visibility = View.GONE
                binding.mapContainer.visibility = View.VISIBLE
            }
        } catch (error: Exception) {
            showMapFallback(concert)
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
