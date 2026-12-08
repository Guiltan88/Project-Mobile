package com.example.pilahkita.ui.setor

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.LocaleList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.content.res.ColorStateList
import android.text.Editable
import android.text.TextWatcher
import android.text.method.DigitsKeyListener
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pilahkita.R
import com.example.pilahkita.data.remote.model.CollectionPointDto
import com.example.pilahkita.data.remote.model.CreateCollectionRequest
import com.example.pilahkita.data.remote.model.CreateRequestItem
import com.example.pilahkita.data.remote.model.WasteGuideDto
import com.example.pilahkita.databinding.FragmentSetorBinding
import com.example.pilahkita.ui.main.MainViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class SetorFragment : Fragment() {
    private var _binding: FragmentSetorBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var viewModel: MainViewModel
    private lateinit var adapter: CollectionPointAdapter
    private var map: MapLibreMap? = null
    private var mapReady = false
    private var hasInitialCameraPosition = false
    private var points: List<CollectionPointDto> = emptyList()
    private var visiblePoints: List<CollectionPointDto> = emptyList()
    private var selectedPoint: CollectionPointDto? = null
    private var selectedMaterialFilter: String? = null
    private val markerPoints = mutableMapOf<Marker, CollectionPointDto>()
    private var currentLocation: LatLng? = null
    private var currentLocationMarker: Marker? = null
    private var pendingLocationCallback: ((LatLng) -> Unit)? = null
    private var locationListener: LocationListener? = null
    private val locationTimeoutHandler = Handler(Looper.getMainLooper())
    private var locationTimeoutRunnable: Runnable? = null
    private var selectedPhotoUri: Uri? = null
    private var activePhotoPreview: ImageView? = null
    private var activePhotoHint: TextView? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            obtainDeviceLocation()
        } else {
            pendingLocationCallback = null
            if (isAdded) Toast.makeText(requireContext(), "Izin lokasi diperlukan untuk menampilkan posisi perangkat.", Toast.LENGTH_LONG).show()
        }
    }

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri
            activePhotoPreview?.setImageURI(uri)
            activePhotoPreview?.visibility = View.VISIBLE
            activePhotoHint?.text = "Foto siap diunggah saat permintaan dikirim."
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        MapLibre.getInstance(requireContext().applicationContext)
        _binding = FragmentSetorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]
        adapter = CollectionPointAdapter(::selectPoint)
        binding.rvCollectionPoints.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCollectionPoints.adapter = adapter

        binding.mapView.onCreate(savedInstanceState)
        binding.mapView.getMapAsync { mapLibreMap ->
            map = mapLibreMap
            mapLibreMap.setStyle(Style.Builder().fromUri(MAP_STYLE_URL)) {
                mapReady = true
                mapLibreMap.uiSettings.isLogoEnabled = false
                mapLibreMap.uiSettings.isAttributionEnabled = true
                mapLibreMap.uiSettings.isCompassEnabled = false
                mapLibreMap.uiSettings.isZoomGesturesEnabled = true
                mapLibreMap.uiSettings.isScrollGesturesEnabled = true
                mapLibreMap.uiSettings.isRotateGesturesEnabled = false
                mapLibreMap.setOnMarkerClickListener { marker ->
                    val point = markerPoints[marker]
                    if (point != null) {
                        selectPoint(point)
                        true
                    } else {
                        false
                    }
                }
                mapLibreMap.moveCamera(CameraUpdateFactory.newLatLngZoom(DEFAULT_CENTER, 11.0))
                renderMarkers()
            }
        }

        binding.btnPickupRequest.setOnClickListener { showRequestForm("pickup", null) }
        binding.btnDropoffRequest.setOnClickListener { createDropoffRequest() }
        binding.btnMyLocation.setOnClickListener {
            requestDeviceLocation { location -> centerMapOnLocation(location) }
        }
        binding.btnZoomIn.setOnClickListener {
            map?.let { current -> current.animateCamera(CameraUpdateFactory.zoomTo(current.cameraPosition.zoom + 1.0)) }
        }
        binding.btnZoomOut.setOnClickListener {
            map?.let { current -> current.animateCamera(CameraUpdateFactory.zoomTo(current.cameraPosition.zoom - 1.0)) }
        }

        binding.etPartnerSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = applyPartnerFilters()
            override fun afterTextChanged(s: Editable?) = Unit
        })

        viewModel.collectionPoints.observe(viewLifecycleOwner) { data ->
            points = data.filter { it.isActive }
            buildMaterialFilters()
            applyPartnerFilters()
        }
        viewModel.loadCollectionPoints()
        viewModel.loadWasteCatalog()
    }

    private fun buildMaterialFilters() {
        val group = binding.chipPartnerFilters
        group.removeAllViews()
        val materials = points.flatMap { it.acceptedMaterials }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .sortedBy { it.lowercase(Locale("id", "ID")) }
        val options = listOf("Semua") + materials
        options.forEachIndexed { index, label ->
            val chip = Chip(requireContext()).apply {
                text = label
                isCheckable = true
                isClickable = true
                isChecked = index == 0
                isCheckedIconVisible = false
                chipMinHeight = dp(32).toFloat()
                chipCornerRadius = dp(18).toFloat()
                chipStrokeWidth = 0f
                textSize = 11f
                setEnsureMinTouchTargetSize(false)
                setChipBackgroundColor(ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(
                        requireContext().getColor(R.color.dash_primary),
                        requireContext().getColor(R.color.dash_chip_unselected)
                    )
                ))
                setTextColor(ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(Color.WHITE, requireContext().getColor(R.color.dash_chip_text))
                ))
                setOnCheckedChangeListener { _, checked ->
                    if (checked) {
                        selectedMaterialFilter = label.takeUnless { it == "Semua" }
                        applyPartnerFilters()
                    }
                }
            }
            group.addView(chip)
        }
        selectedMaterialFilter = null
    }

    private fun applyPartnerFilters() {
        if (_binding == null) return
        val query = binding.etPartnerSearch.text?.toString()?.trim()?.lowercase(Locale("id", "ID")).orEmpty()
        visiblePoints = points.filter { point ->
            val matchesMaterial = selectedMaterialFilter.isNullOrBlank() ||
                point.acceptedMaterials.any { it.equals(selectedMaterialFilter, ignoreCase = true) }
            val searchable = listOfNotNull(point.name, point.address, point.city, point.phone)
                .plus(point.acceptedMaterials)
                .joinToString(" ")
                .lowercase(Locale("id", "ID"))
            matchesMaterial && (query.isBlank() || searchable.contains(query))
        }
        if (selectedPoint != null && visiblePoints.none { it.id == selectedPoint?.id }) selectedPoint = null
        adapter.submitItems(visiblePoints)
        binding.tvPartnerCount.text = "${visiblePoints.size} lokasi"
        binding.tvPartnerEmpty.visibility = if (visiblePoints.isEmpty()) View.VISIBLE else View.GONE
        binding.rvCollectionPoints.visibility = if (visiblePoints.isEmpty()) View.GONE else View.VISIBLE
        binding.tvPartnerEmpty.text = if (points.isEmpty()) {
            "Belum ada mitra yang tersedia. Direktori mitra akan tampil setelah data disiapkan."
        } else {
            "Tidak ada mitra yang cocok. Coba kata kunci atau kategori lain."
        }
        renderMarkers()
    }

    private fun renderMarkers() {
        val currentMap = map ?: return
        if (!mapReady) return
        currentMap.clear()
        markerPoints.clear()
        currentLocationMarker = null
        visiblePoints.forEach { point ->
            val lat = point.latitude
            val lon = point.longitude
            if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                val marker = currentMap.addMarker(
                    MarkerOptions().position(LatLng(lat, lon))
                        .title(point.name ?: "Mitra PilahKita")
                        .snippet(point.id.orEmpty())
                )
                markerPoints[marker] = point
            }
        }
        currentLocation?.let { location ->
            currentLocationMarker = currentMap.addMarker(
                MarkerOptions().position(location).title("Lokasi saya").snippet("Posisi perangkat")
            )
        }
        if (selectedPoint != null && selectedPoint?.latitude != null && selectedPoint?.longitude != null) {
            currentMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(selectedPoint!!.latitude!!, selectedPoint!!.longitude!!), 14.0
                )
            )
        } else if (!hasInitialCameraPosition) {
            val first = visiblePoints.firstOrNull { it.latitude != null && it.longitude != null }
            if (first != null) {
                currentMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    LatLng(first.latitude!!, first.longitude!!), 12.0
                ))
                hasInitialCameraPosition = true
            }
        }
    }

    private fun selectPoint(point: CollectionPointDto) {
        selectedPoint = point
        if (mapReady && point.latitude != null && point.longitude != null) {
            map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(point.latitude, point.longitude), 14.0))
        }
        showPartnerDetail(point)
    }

    private fun createDropoffRequest() {
        val point = selectedPoint
        if (point == null) {
            Toast.makeText(requireContext(), "Pilih mitra dari peta atau daftar terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }
        showRequestForm("dropoff", point)
    }

    private fun showPartnerDetail(point: CollectionPointDto) {
        val context = requireContext()
        val primary = context.getColor(R.color.dash_primary)
        val textColor = context.getColor(R.color.dash_text)
        val muted = context.getColor(R.color.dash_muted)
        val line = context.getColor(R.color.dash_line)
        val soft = context.getColor(R.color.dash_tint)
        val dialog = BottomSheetDialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 0f }
        }
        root.addView(TextView(context).apply {
            text = "DETAIL MITRA"
            textSize = 10f
            letterSpacing = 0.08f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(primary)
        })
        root.addView(TextView(context).apply {
            text = point.name ?: "Mitra pengumpulan"
            textSize = 18f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
            setPadding(0, dp(7), 0, dp(4))
        })
        root.addView(TextView(context).apply {
            text = listOfNotNull(point.address, point.city).joinToString(", ").ifBlank { "Alamat belum tersedia" }
            textSize = 12f
            setTextColor(muted)
        })
        val details = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply { setColor(soft); cornerRadius = dp(12).toFloat() }
        }
        details.addView(TextView(context).apply {
            text = "MATERIAL YANG DITERIMA"
            textSize = 10f
            letterSpacing = 0.06f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(primary)
        })
        details.addView(TextView(context).apply {
            text = point.acceptedMaterials.takeIf { it.isNotEmpty() }?.joinToString(" · ")
                ?: "Informasi material belum tersedia"
            textSize = 13f
            setTextColor(textColor)
            setPadding(0, dp(5), 0, dp(12))
        })
        details.addView(TextView(context).apply {
            text = "JAM OPERASIONAL"
            textSize = 10f
            letterSpacing = 0.06f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(primary)
        })
        details.addView(TextView(context).apply {
            text = point.openingHours?.takeIf { it.isNotBlank() } ?: "Hubungi mitra untuk memastikan jam layanan"
            textSize = 13f
            setTextColor(textColor)
            setPadding(0, dp(5), 0, 0)
        })
        root.addView(details, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(16)
        })
        point.phone?.takeIf { it.isNotBlank() }?.let { phone ->
            root.addView(TextView(context).apply {
                text = "Telepon: $phone"
                textSize = 12f
                setTextColor(primary)
                setPadding(0, dp(12), 0, 0)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
                }
            })
        }
        root.addView(View(context).apply { setBackgroundColor(line) }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ).apply { topMargin = dp(18) })
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, 0)
        }
        val directionButton = MaterialButton(context).apply {
            text = "Petunjuk arah"
            isAllCaps = false
            textSize = 12f
            minHeight = dp(46)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(12)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(line)
            strokeWidth = dp(1)
            setTextColor(primary)
            setOnClickListener { openDirections(point) }
        }
        val chooseButton = MaterialButton(context).apply {
            text = "Pilih mitra"
            isAllCaps = false
            textSize = 12f
            minHeight = dp(46)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(12)
            backgroundTintList = ColorStateList.valueOf(primary)
            setTextColor(Color.WHITE)
            setOnClickListener {
                dialog.dismiss()
                showRequestForm("dropoff", point)
            }
        }
        actions.addView(directionButton, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(6) })
        actions.addView(chooseButton, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(6) })
        root.addView(actions)

        dialog.setContentView(root)
        dialog.setOnShowListener {
            dialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
                sheet.background = ColorDrawable(Color.WHITE)
                BottomSheetBehavior.from(sheet).apply {
                    state = BottomSheetBehavior.STATE_EXPANDED
                    skipCollapsed = true
                }
            }
        }
        dialog.show()
    }

    private fun openDirections(point: CollectionPointDto) {
        val latitude = point.latitude
        val longitude = point.longitude
        val label = Uri.encode(point.name ?: "Mitra pengumpulan")
        val uri = if (latitude != null && longitude != null) {
            Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($label)")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(listOfNotNull(point.address, point.city).joinToString(", "))}")
        }
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        }.onFailure {
            Toast.makeText(requireContext(), "Aplikasi peta tidak ditemukan pada perangkat.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestDeviceLocation(onLocation: (LatLng) -> Unit) {
        pendingLocationCallback = onLocation
        val fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            locationPermissionLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
            return
        }
        obtainDeviceLocation()
    }

    private fun obtainDeviceLocation() {
        if (!isAdded) return
        val manager = requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val providers = buildList {
            if (fine && runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }
        if (providers.isEmpty()) {
            pendingLocationCallback = null
            Toast.makeText(requireContext(), "Aktifkan layanan lokasi perangkat terlebih dahulu.", Toast.LENGTH_LONG).show()
            return
        }
        val lastKnown = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < 10 * 60 * 1000L) {
            deliverLocation(lastKnown)
            return
        }

        locationListener?.let { runCatching { manager.removeUpdates(it) } }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                locationTimeoutRunnable?.let { locationTimeoutHandler.removeCallbacks(it) }
                runCatching { manager.removeUpdates(this) }
                locationListener = null
                deliverLocation(location)
            }
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
            @Deprecated("Deprecated in Android")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        locationListener = listener
        var requested = false
        providers.forEach { provider ->
            requested = runCatching {
                manager.requestLocationUpdates(provider, 1000L, 0f, listener, Looper.getMainLooper())
                true
            }.getOrDefault(requested)
        }
        if (!requested) {
            locationListener = null
            pendingLocationCallback = null
            Toast.makeText(requireContext(), "Lokasi belum dapat diakses. Coba lagi.", Toast.LENGTH_SHORT).show()
            return
        }
        locationTimeoutRunnable = Runnable {
            locationListener?.let { runCatching { manager.removeUpdates(it) } }
            locationListener = null
            pendingLocationCallback = null
            if (isAdded) Toast.makeText(requireContext(), "Lokasi belum ditemukan. Pastikan GPS aktif lalu coba lagi.", Toast.LENGTH_LONG).show()
        }
        locationTimeoutHandler.postDelayed(locationTimeoutRunnable!!, 12000L)
    }

    private fun deliverLocation(location: Location) {
        val latLng = LatLng(location.latitude, location.longitude)
        currentLocation = latLng
        val callback = pendingLocationCallback
        pendingLocationCallback = null
        renderMarkers()
        callback?.invoke(latLng)
    }

    private fun centerMapOnLocation(location: LatLng) {
        map?.animateCamera(CameraUpdateFactory.newLatLngZoom(location, 15.0))
        Toast.makeText(requireContext(), "Lokasi perangkat ditemukan.", Toast.LENGTH_SHORT).show()
    }

    private fun resolveAddress(location: LatLng, editText: TextInputEditText) {
        val context = requireContext().applicationContext
        Thread {
            val address = runCatching {
                @Suppress("DEPRECATION")
                Geocoder(context, Locale("id", "ID"))
                    .getFromLocation(location.latitude, location.longitude, 1)
                    ?.firstOrNull()
                    ?.getAddressLine(0)
            }.getOrNull()
            activity?.runOnUiThread {
                if (!isAdded || _binding == null) return@runOnUiThread
                editText.setText(address?.takeIf { it.isNotBlank() } ?:
                    String.format(Locale.US, "Lokasi saya (%.5f, %.5f)", location.latitude, location.longitude))
            }
        }.start()
    }

    private fun showRequestForm(serviceType: String, point: CollectionPointDto?) {
        selectedPhotoUri = null
        activePhotoPreview = null
        activePhotoHint = null
        val context = requireContext()
        val primary = context.getColor(com.example.pilahkita.R.color.dash_primary)
        val textColor = context.getColor(com.example.pilahkita.R.color.dash_text)
        val mutedColor = context.getColor(com.example.pilahkita.R.color.dash_muted)
        val lineColor = context.getColor(com.example.pilahkita.R.color.dash_line)
        val fieldColor = context.getColor(com.example.pilahkita.R.color.dash_field)
        val softGreen = context.getColor(com.example.pilahkita.R.color.dash_tint)

        fun rounded(fill: Int, stroke: Int = Color.TRANSPARENT, radius: Int = 14): GradientDrawable =
            GradientDrawable().apply {
                setColor(fill)
                cornerRadius = dp(radius).toFloat()
                if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
            }

        fun sectionTitle(text: String): TextView = TextView(context).apply {
            this.text = text.uppercase(Locale("id", "ID"))
            textSize = 11f
            letterSpacing = 0.08f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(primary)
            setPadding(0, dp(16), 0, dp(9))
        }

        fun smallCaption(text: String): TextView = TextView(context).apply {
            this.text = text
            textSize = 12f
            includeFontPadding = false
            setTextColor(mutedColor)
            // Match the spacing used by the other form captions above rounded fields.
            setPadding(0, 0, 0, dp(8))
        }

        val dialog = BottomSheetDialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.heightPixels * 0.88f).toInt()
            )
        }

        // Header remains visible while the form content scrolls.
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(17), dp(16), dp(15))
        }
        val headerTexts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerTexts.addView(TextView(context).apply {
            text = if (serviceType == "pickup") "Jadwalkan penjemputan" else "Setor ke mitra"
            textSize = 19f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
        })
        headerTexts.addView(TextView(context).apply {
            text = "Isi detail sampah dan jadwal layanan"
            textSize = 12f
            setTextColor(mutedColor)
            setPadding(0, dp(4), 0, 0)
        })
        header.addView(headerTexts)

        val closeButton = TextView(context).apply {
            text = "×"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(mutedColor)
            background = rounded(fieldColor, lineColor, 24)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            setOnClickListener { dialog.dismiss() }
        }
        header.addView(closeButton)
        root.addView(header)
        root.addView(View(context).apply { setBackgroundColor(lineColor) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))

        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(3), dp(22), dp(20))
        }
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            clipToPadding = false
            addView(form)
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        // Location section
        form.addView(sectionTitle(if (serviceType == "pickup") "Lokasi penjemputan" else "Mitra tujuan"))
        val addressField = createField(
            "Alamat lengkap",
            "Contoh: Jl. Melati No. 10, Pekanbaru",
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        )
        var requestLocation: LatLng? = if (serviceType == "pickup") null else {
            if (point?.latitude != null && point.longitude != null) LatLng(point.latitude, point.longitude) else null
        }
        if (serviceType == "pickup") {
            addField(form, addressField.first)
            val useLocationButton = MaterialButton(context).apply {
                text = "Gunakan lokasi saat ini"
                isAllCaps = false
                textSize = 12f
                minHeight = dp(42)
                insetTop = 0
                insetBottom = 0
                cornerRadius = dp(11)
                backgroundTintList = ColorStateList.valueOf(softGreen)
                setTextColor(primary)
                setOnClickListener {
                    requestDeviceLocation { location ->
                        requestLocation = location
                        resolveAddress(location, addressField.second)
                    }
                }
            }
            form.addView(useLocationButton, fieldParams())
        } else {
            val partnerPanel = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(15), dp(13), dp(15), dp(13))
                background = rounded(softGreen, Color.TRANSPARENT, 14)
            }
            partnerPanel.addView(TextView(context).apply {
                text = point?.name ?: "Mitra pengumpulan"
                textSize = 14f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(textColor)
            })
            partnerPanel.addView(TextView(context).apply {
                text = point?.address.orEmpty()
                textSize = 12f
                setTextColor(mutedColor)
                setPadding(0, dp(4), 0, 0)
            })
            form.addView(partnerPanel, fieldParams())
        }

        // Schedule section
        form.addView(sectionTitle("Jadwal layanan"))
        val schedule = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dateButton = MaterialButton(context).apply {
            text = "▦  ${formatDate(schedule)}"
            isAllCaps = false
            textSize = 12f
            minHeight = dp(50)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(13)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(lineColor)
            strokeWidth = dp(1)
            setTextColor(textColor)
            setOnClickListener {
                DatePickerDialog(context, { _, year, month, day ->
                    schedule.set(Calendar.YEAR, year)
                    schedule.set(Calendar.MONTH, month)
                    schedule.set(Calendar.DAY_OF_MONTH, day)
                    text = "▦  ${formatDate(schedule)}"
                }, schedule.get(Calendar.YEAR), schedule.get(Calendar.MONTH), schedule.get(Calendar.DAY_OF_MONTH)).show()
            }
        }
        val timeButton = MaterialButton(context).apply {
            text = "◷  ${formatTime(schedule)}"
            isAllCaps = false
            textSize = 13f
            minHeight = dp(50)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(13)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(lineColor)
            strokeWidth = dp(1)
            setTextColor(textColor)
            setOnClickListener {
                TimePickerDialog(context, { _, hour, minute ->
                    schedule.set(Calendar.HOUR_OF_DAY, hour)
                    schedule.set(Calendar.MINUTE, minute)
                    text = "◷  ${formatTime(schedule)}"
                }, schedule.get(Calendar.HOUR_OF_DAY), schedule.get(Calendar.MINUTE), true).show()
            }
        }
        val scheduleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(dateButton, LinearLayout.LayoutParams(0, dp(50), 1.35f).apply {
                marginEnd = dp(7)
            })
            addView(timeButton, LinearLayout.LayoutParams(0, dp(50), 0.8f).apply {
                marginStart = dp(7)
            })
        }
        form.addView(scheduleRow, fieldParams())

        // Waste details section
        form.addView(sectionTitle("Detail sampah"))
        val catalog = viewModel.wasteCatalog.value.orEmpty().ifEmpty { fallbackWasteList() }
        val wasteSpinner = Spinner(context).apply {
            adapter = ArrayAdapter(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                catalog.map { it.name ?: "Sampah" }
            )
            setPadding(dp(13), dp(8), dp(13), dp(8))
            background = rounded(fieldColor, lineColor, 13)
        }
        form.addView(smallCaption("Jenis sampah"))
        form.addView(wasteSpinner, fieldParams())

        val quantityField = createField(
            "Jumlah",
            "Masukkan jumlah",
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        quantityField.second.setText("1")
        val unitSpinner = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
                listOf("kg", "liter", "item", "ikat", "lembar"))
            setPadding(dp(13), dp(8), dp(13), dp(8))
            background = rounded(fieldColor, lineColor, 13)
        }
        val quantityUnitRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            // The field is added only to quantityColumn below. Adding it directly
            // to this row first would give it an existing parent and crash the dialog.
            val quantityColumn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(fieldCaption(quantityField.first.tag as? String ?: "Jumlah"))
                addView(quantityField.first, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ))
            }
            // Replace the first child (the direct field) with a labelled column so
            // both quantity and unit controls share the same top alignment.
            removeAllViews()
            addView(quantityColumn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            })
            val unitColumn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(fieldCaption("Satuan"))
                addView(unitSpinner, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)))
            }
            addView(unitColumn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            })
        }
        form.addView(quantityUnitRow, fieldParams())

        val weightField = createField(
            "Estimasi berat (kg)",
            "Contoh: 1,5",
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        )
        addField(form, weightField.first)

        val notesField = createField(
            "Catatan tambahan",
            "Contoh: botol sudah dibilas",
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
            minLines = 2
        )
        addField(form, notesField.first)

        form.addView(sectionTitle("Foto sampah (opsional)"))
        val photoRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val photoPreview = ImageView(context).apply {
            visibility = View.GONE
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(fieldColor, lineColor, 12)
            clipToOutline = true
        }
        activePhotoPreview = photoPreview
        activePhotoHint = TextView(context).apply {
            text = "Tambahkan foto agar mitra dapat mengenali sampah."
            textSize = 11f
            setTextColor(mutedColor)
            setPadding(0, 0, dp(10), 0)
        }
        val photoTexts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            addView(TextView(context).apply {
                text = "Lampirkan foto"
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(textColor)
            })
            addView(activePhotoHint)
        }
        val photoButton = MaterialButton(context).apply {
            text = "Pilih foto"
            isAllCaps = false
            textSize = 11f
            minHeight = dp(40)
            minWidth = dp(88)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(10)
            backgroundTintList = ColorStateList.valueOf(softGreen)
            setTextColor(primary)
            setOnClickListener {
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        photoRow.addView(photoTexts)
        photoRow.addView(photoButton)
        form.addView(photoRow, fieldParams())
        photoPreview.layoutParams = LinearLayout.LayoutParams(dp(92), dp(92)).apply {
            bottomMargin = dp(12)
        }
        form.addView(photoPreview)

        // Fixed action area; only the form body scrolls.
        root.addView(View(context).apply { setBackgroundColor(lineColor) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(16))
            setBackgroundColor(Color.WHITE)
        }
        val cancelButton = MaterialButton(context).apply {
            text = "Batal"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(14)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(lineColor)
            strokeWidth = dp(1)
            setTextColor(textColor)
        }
        val submitButton = MaterialButton(context).apply {
            text = "Kirim"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(14)
            backgroundTintList = ColorStateList.valueOf(primary)
            setTextColor(Color.WHITE)
        }
        actions.addView(cancelButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply {
            marginEnd = dp(6)
        })
        actions.addView(submitButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply {
            marginStart = dp(6)
        })
        root.addView(actions)

        fun submitRequest() {
            val address = if (serviceType == "pickup") {
                addressField.second.text?.toString()?.trim().orEmpty()
            } else {
                point?.address.orEmpty()
            }
            val quantity = quantityField.second.text?.toString()?.toDoubleOrNull()
            val estimatedWeight = weightField.second.text?.toString()?.replace(",", ".")?.toDoubleOrNull()

            if (serviceType == "pickup" && address.length < 8) {
                addressField.second.error = "Masukkan alamat lengkap."
                return
            }
            if (quantity == null || quantity <= 0.0) {
                quantityField.second.error = "Jumlah harus lebih dari 0."
                return
            }
            if (estimatedWeight != null && estimatedWeight < 0.0) {
                weightField.second.error = "Berat tidak boleh negatif."
                return
            }
            if (serviceType == "dropoff" && point?.id.isNullOrBlank()) {
                Toast.makeText(context, "ID mitra belum tersedia di Supabase.", Toast.LENGTH_LONG).show()
                return
            }

            val waste = catalog.getOrNull(wasteSpinner.selectedItemPosition)
            val request = CreateCollectionRequest(
                userId = viewModel.userId().orEmpty(),
                collectionPointId = point?.id,
                serviceType = serviceType,
                scheduledAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("Asia/Jakarta")
                }.format(schedule.time),
                address = address,
                latitude = requestLocation?.latitude,
                longitude = requestLocation?.longitude,
                notes = notesField.second.text?.toString()?.trim()?.takeIf { it.isNotBlank() }
            )
            if (request.userId.isBlank()) {
                Toast.makeText(context, "Sesi login tidak ditemukan. Silakan masuk kembali.", Toast.LENGTH_LONG).show()
                return
            }

            val photoUri = selectedPhotoUri
            dialog.dismiss()
            selectedPhotoUri = null
            activePhotoPreview = null
            activePhotoHint = null
            binding.btnPickupRequest.isEnabled = false
            binding.btnDropoffRequest.isEnabled = false
            viewModel.createRequest(request) { created, error ->
                if (!isAdded || _binding == null) return@createRequest
                if (created?.id.isNullOrBlank()) {
                    binding.btnPickupRequest.isEnabled = true
                    binding.btnDropoffRequest.isEnabled = true
                    Toast.makeText(requireContext(), "Permintaan gagal dibuat. ${error.orEmpty().take(120)}", Toast.LENGTH_LONG).show()
                    return@createRequest
                }

                fun saveRequestItem(photoPath: String?, photoError: String? = null) {
                    val item = CreateRequestItem(
                        requestId = created!!.id!!,
                        wasteId = waste?.id,
                        materialName = waste?.name ?: "Sampah campuran",
                        quantity = quantity,
                        unit = unitSpinner.selectedItem?.toString() ?: "kg",
                        estimatedWeightKg = estimatedWeight,
                        notes = notesField.second.text?.toString()?.trim()?.takeIf { it.isNotBlank() },
                        photoPath = photoPath
                    )
                    viewModel.createRequestItem(item) { itemSaved, itemError ->
                        if (!isAdded || _binding == null) return@createRequestItem
                        binding.btnPickupRequest.isEnabled = true
                        binding.btnDropoffRequest.isEnabled = true
                        val message = when {
                            itemSaved && photoError == null -> "Permintaan dan detail sampah berhasil disimpan."
                            itemSaved && photoError != null -> "Permintaan tersimpan, tetapi foto gagal diunggah. ${photoError.take(70)}"
                            else -> "Permintaan dibuat, tetapi detail sampah belum tersimpan. ${itemError.orEmpty().take(90)}"
                        }
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                    }
                }

                if (photoUri != null) {
                    viewModel.uploadRequestPhoto(created!!.id!!, photoUri) { photoPath, photoError ->
                        if (!isAdded || _binding == null) return@uploadRequestPhoto
                        saveRequestItem(photoPath, photoError)
                    }
                } else {
                    saveRequestItem(null)
                }
            }
        }

        cancelButton.setOnClickListener { dialog.dismiss() }
        submitButton.setOnClickListener { submitRequest() }

        dialog.setContentView(root)
        dialog.setOnDismissListener {
            selectedPhotoUri = null
            activePhotoPreview = null
            activePhotoHint = null
        }
        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.background = rounded(Color.WHITE, Color.TRANSPARENT, 0)
            bottomSheet?.let { sheet ->
                val behavior = BottomSheetBehavior.from(sheet)
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
                behavior.isDraggable = true
                sheet.layoutParams = sheet.layoutParams.apply {
                    height = (resources.displayMetrics.heightPixels * 0.88f).toInt()
                }
            }
            dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        dialog.show()
    }

    private fun createField(label: String, hint: String, inputType: Int, minLines: Int = 1): Pair<TextInputLayout, TextInputEditText> {
        val context = requireContext()
        val fieldColor = context.getColor(com.example.pilahkita.R.color.dash_field)
        val outlineColor = context.getColor(com.example.pilahkita.R.color.dash_line)
        val input = TextInputEditText(context).apply {
            this.hint = hint
            this.inputType = inputType
            // Use the Indonesian decimal separator for numeric fields. This lets
            // the input accept comma as well as dot, and asks compatible keyboards
            // to show the locale-appropriate decimal separator.
            if ((inputType and android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0) {
                keyListener = DigitsKeyListener.getInstance(
                    Locale("id", "ID"),
                    false,
                    true
                )
                imeHintLocales = LocaleList.forLanguageTags("id-ID")
            }
            this.minLines = minLines
            textSize = 14f
            includeFontPadding = false
            gravity = if (minLines > 1) Gravity.TOP else Gravity.CENTER_VERTICAL
            setTextColor(context.getColor(com.example.pilahkita.R.color.dash_text))
            setHintTextColor(context.getColor(com.example.pilahkita.R.color.dash_muted))
            // Remove the platform EditText underline. The rounded surface belongs
            // to the outer TextInputLayout so every field has one consistent shape.
            background = ColorDrawable(Color.TRANSPARENT)
            setPadding(dp(14), if (minLines > 1) dp(15) else dp(12), dp(14), dp(12))
            minHeight = if (minLines > 1) dp(104) else dp(58)
        }
        val wrapper = TextInputLayout(context).apply {
            // The caption is rendered above the field. Keep the hint inside the
            // input and use an explicit rounded background instead of Material's
            // underline-style filled box.
            setHintEnabled(false)
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_NONE
            background = GradientDrawable().apply {
                setColor(fieldColor)
                cornerRadius = dp(13).toFloat()
                setStroke(dp(1), outlineColor)
            }
            tag = label
            clipToOutline = true
            addView(input, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        return wrapper to input
    }

    private fun fieldCaption(text: String): TextView = TextView(requireContext()).apply {
        this.text = text
        textSize = 12f
        includeFontPadding = false
        setTextColor(requireContext().getColor(com.example.pilahkita.R.color.dash_muted))
        setPadding(0, 0, 0, dp(10))
    }

    private fun addField(parent: LinearLayout, field: TextInputLayout) {
        val label = field.tag as? String
        if (!label.isNullOrBlank()) {
            parent.addView(fieldCaption(label), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4)
            })
        }
        parent.addView(field, fieldParams())
    }

    private fun addLabel(parent: LinearLayout, text: String, muted: Boolean = false) {
        parent.addView(TextView(requireContext()).apply {
            this.text = text
            textSize = if (muted) 12f else 13f
            setTextColor(requireContext().getColor(if (muted) com.example.pilahkita.R.color.dash_muted else com.example.pilahkita.R.color.dash_text))
            setPadding(0, dp(5), 0, dp(7))
        }, fieldParams())
    }

    private fun fieldParams() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
        bottomMargin = dp(11)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun formatDate(calendar: Calendar): String = SimpleDateFormat("EEE, dd MMM yyyy", Locale("id", "ID")).format(calendar.time)
    private fun formatTime(calendar: Calendar): String = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(calendar.time)

    private fun fallbackWasteList() = listOf(
        WasteGuideDto(name = "Botol Plastik PET", category = "Plastik"),
        WasteGuideDto(name = "Kardus Bekas", category = "Kertas"),
        WasteGuideDto(name = "Kaleng Minuman", category = "Logam"),
        WasteGuideDto(name = "Sisa Sayur & Buah", category = "Organik"),
        WasteGuideDto(name = "Botol Kaca", category = "Kaca"),
        WasteGuideDto(name = "Minyak Jelantah", category = "Cair")
    )

    override fun onStart() { super.onStart(); _binding?.mapView?.onStart() }
    override fun onResume() { super.onResume(); _binding?.mapView?.onResume() }
    override fun onPause() { _binding?.mapView?.onPause(); super.onPause() }
    override fun onStop() { _binding?.mapView?.onStop(); super.onStop() }
    override fun onLowMemory() { super.onLowMemory(); _binding?.mapView?.onLowMemory() }
    override fun onSaveInstanceState(outState: Bundle) { _binding?.mapView?.onSaveInstanceState(outState); super.onSaveInstanceState(outState) }

    override fun onDestroyView() {
        locationTimeoutRunnable?.let { locationTimeoutHandler.removeCallbacks(it) }
        locationListener?.let { listener ->
            runCatching {
                (requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager).removeUpdates(listener)
            }
        }
        locationListener = null
        pendingLocationCallback = null
        _binding?.mapView?.onDestroy()
        map = null
        mapReady = false
        hasInitialCameraPosition = false
        markerPoints.clear()
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val MAP_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
        // The sample partner directory is centered in Pekanbaru; this is also a useful
        // fallback camera target before the user's device location is requested.
        private val DEFAULT_CENTER = LatLng(0.5073, 101.4478)
    }
}
