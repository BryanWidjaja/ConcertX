package com.example.concertx.ui.detail

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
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

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            val backParams = binding.btnBackDetail.layoutParams as? android.view.ViewGroup.MarginLayoutParams
            backParams?.topMargin = systemBars.top + resources.getDimensionPixelSize(R.dimen.space_16)
            binding.btnBackDetail.layoutParams = backParams

            val p16 = resources.getDimensionPixelSize(R.dimen.space_16)
            binding.dockBuyBar.setPadding(p16, p16, p16, p16 + systemBars.bottom)
            insets
        }

        binding.btnBackDetail.setOnClickListener {
            finish()
        }
    }

    private fun bindConcertData(concert: Concert) {
        val resId = resources.getIdentifier(concert.image, "drawable", packageName)
        if (resId != 0) {
            binding.ivDetailHero.setImageResource(resId)
        } else {
            binding.ivDetailHero.setImageResource(R.drawable.ic_poster_placeholder)
        }

        binding.tvDetailTitle.text = concert.title
        binding.tvDetailArtist.text = concert.artist
        binding.tvDetailDate.text = Formatters.dateDetail(concert.date)
        binding.tvDetailLocation.text = "${concert.venue} · ${concert.city}"
        binding.tvDetailDescription.text = concert.description
        binding.tvDetailPrice.text = Formatters.price(concert.price)

        val isPast = Formatters.isPast(concert.date)
        binding.tvDetailChipPast.visibility = if (isPast) View.VISIBLE else View.GONE

        updateStockDisplay(concert.stock)
    }

    private fun updateStockDisplay(stock: Int) {
        currentStock = stock
        if (stock > 0) {
            binding.tvDetailStock.text = getString(R.string.stock_left, stock)
            binding.tvDetailStock.setTextColor(ContextCompat.getColor(this, R.color.cx_on_surface_variant))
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
            maxStock = currentStock
        ) { qty ->
            binding.btnBuyTickets.isEnabled = (qty > 0 && qty <= currentStock)
        }

        binding.btnBuyTickets.setOnClickListener {
            val qty = stepperBinder?.currentValue() ?: 0
            if (qty <= 0) {
                Toast.makeText(this, R.string.err_qty_invalid, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (qty > currentStock) {
                Toast.makeText(this, getString(R.string.err_qty_stock, currentStock), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userId = sessionManager.current()
            if (userId == -1L) {
                Toast.makeText(this, R.string.err_generic, Toast.LENGTH_SHORT).show()
                finish()
                return@setOnClickListener
            }

            when (val result = transactionDao.purchase(userId, concert.concertId, qty)) {
                is PurchaseResult.Success -> {
                    Toast.makeText(
                        this,
                        getString(R.string.msg_buy_success, qty, concert.title),
                        Toast.LENGTH_SHORT
                    ).show()

                    stepperBinder?.setValue(0)
                    val updated = concertDao.getById(concert.concertId)
                    val newStock = updated?.stock ?: (currentStock - qty)
                    updateStockDisplay(newStock)

                    stepperBinder = QuantityStepperBinder(
                        stepperLayout = binding.stepperDetail.tilStepper,
                        maxStock = newStock
                    ) { q ->
                        binding.btnBuyTickets.isEnabled = (q > 0 && q <= newStock)
                    }
                }
                is PurchaseResult.OutOfStock -> {
                    Toast.makeText(
                        this,
                        getString(R.string.err_qty_stock, result.stockLeft),
                        Toast.LENGTH_SHORT
                    ).show()
                    updateStockDisplay(result.stockLeft)
                }
                is PurchaseResult.Error -> {
                    Toast.makeText(this, R.string.err_generic, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun setupMap(concert: Concert) {
        var apiKey: String? = null
        try {
            val appInfo = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            apiKey = appInfo.metaData?.getString("com.google.android.geo.API_KEY")
        } catch (_: Exception) {}

        if (apiKey.isNullOrBlank() || apiKey == "DEFAULT_API_KEY") {
            showMapFallback(concert)
            return
        }

        try {
            val mapFragment = SupportMapFragment.newInstance(
                GoogleMapOptions().liteMode(true)
            )
            supportFragmentManager.beginTransaction()
                .replace(R.id.map_container, mapFragment)
                .commit()

            mapFragment.getMapAsync { googleMap ->
                val pos = LatLng(concert.latitude, concert.longitude)
                googleMap.addMarker(MarkerOptions().position(pos).title(concert.venue))
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pos, 15f))
                binding.mapFallbackCard.root.visibility = View.GONE
                binding.mapContainer.visibility = View.VISIBLE
            }
        } catch (_: Exception) {
            showMapFallback(concert)
        }
    }

    private fun showMapFallback(concert: Concert) {
        binding.mapContainer.visibility = View.GONE
        binding.mapFallbackCard.root.visibility = View.VISIBLE
        binding.mapFallbackCard.tvFallbackVenue.text = "${concert.venue} · ${concert.city}"
        binding.mapFallbackCard.tvFallbackCoords.text = String.format(
            Locale.ENGLISH,
            "%.4f, %.4f",
            concert.latitude,
            concert.longitude
        )
    }
}
