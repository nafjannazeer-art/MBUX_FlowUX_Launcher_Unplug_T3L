package com.custom.mbuxlauncher

import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2

class MainActivity : AppCompatActivity() {

    data class HomeTile(
        val title: String,
        val subtitle: String,
        val iconRes: Int,
        val action: () -> Unit
    )

    data class AppEntry(
        val label: String,
        val packageName: String,
        val icon: Drawable
    )

    private lateinit var tilePager: ViewPager2
    private lateinit var pageDotsRow: LinearLayout
    private lateinit var appDrawerOverlay: LinearLayout
    private lateinit var settingsOverlay: LinearLayout
    private lateinit var etSearchApps: EditText
    private lateinit var rvAllApps: RecyclerView
    private lateinit var btnAccentToggle: TextView
    private lateinit var btnDockDefaultHome: TextView

    private val allApps = mutableListOf<AppEntry>()
    private lateinit var appDrawerAdapter: AppDrawerAdapter

    private val accents = listOf(
        "BLUE" to "#00A8FF",
        "CYAN" to "#00E5FF",
        "AMBER" to "#FF9E00",
        "VIOLET" to "#B44CFF"
    )
    private var accentIdx = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tilePager = findViewById(R.id.tilePager)
        pageDotsRow = findViewById(R.id.pageDotsRow)
        appDrawerOverlay = findViewById(R.id.appDrawerOverlay)
        settingsOverlay = findViewById(R.id.settingsOverlay)
        etSearchApps = findViewById(R.id.etSearchApps)
        rvAllApps = findViewById(R.id.rvAllApps)
        btnAccentToggle = findViewById(R.id.btnAccentToggle)
        btnDockDefaultHome = findViewById(R.id.btnDockDefaultHome)

        setupCarouselPages()
        setupAppDrawer()
        setupControls()
    }

    private fun setupCarouselPages() {
        // FlowUX Synesthesia-inspired 3-page tile set
        val page1 = listOf(
            HomeTile("RADIO", "FM / AM Tuner", R.drawable.ic_radio) { launchFirstInstalled(listOf("com.ts.radio", "com.xyauto.radio", "com.tw.radio")) },
            HomeTile("NAVIGATION", "Maps & GPS", R.drawable.ic_nav) { launchFirstInstalled(listOf("com.google.android.apps.maps", "com.waze")) },
            HomeTile("MUSIC", "MBUX Media", R.drawable.ic_music) { launchFirstInstalled(listOf("com.custom.mbuxmusic", "com.google.android.apps.youtube.music", "com.ts.music")) },
            HomeTile("PHONE", "Bluetooth Call", R.drawable.ic_phone) { launchFirstInstalled(listOf("com.xyauto.bt", "com.ts.bt", "com.tw.bt", "com.goodocom.gocsdk")) }
        )

        val page2 = listOf(
            HomeTile("VEHICLE", "Car Info", R.drawable.ic_car) { launchFirstInstalled(listOf("com.ts.can", "com.xyauto.carinfo", "com.tw.carinfo")) },
            HomeTile("VIDEO", "Media Player", R.drawable.ic_video) { launchFirstInstalled(listOf("com.ts.video", "com.xyauto.video", "org.videolan.vlc")) },
            HomeTile("DASHCAM", "DVR / Camera", R.drawable.ic_dashcam) { launchFirstInstalled(listOf("com.ts.dvr", "com.xyauto.dvr", "com.android.camera2")) },
            HomeTile("STORE", "Play Store", R.drawable.ic_store) { launchFirstInstalled(listOf("com.android.vending")) }
        )

        val page3 = listOf(
            HomeTile("FAVORITES", "All Apps", R.drawable.ic_star) { openAppDrawer() },
            HomeTile("DSP / EQ", "Audio Tuning", R.drawable.ic_eq) { openEq() },
            HomeTile("CAR SYSTEM", "System Info", R.drawable.ic_system) { startActivity(Intent(Settings.ACTION_SETTINGS)) },
            HomeTile("SETTINGS", "Launcher Setup", R.drawable.ic_settings) { settingsOverlay.visibility = View.VISIBLE }
        )

        val pages = listOf(page1, page2, page3)
        tilePager.adapter = TilePagerAdapter(pages)
        renderDots(pages.size, 0)

        tilePager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                renderDots(pages.size, position)
            }
        })
    }

    private fun renderDots(count: Int, selected: Int) {
        pageDotsRow.removeAllViews()
        for (i in 0 until count) {
            val dot = View(this)
            val isSel = i == selected
            val lp = LinearLayout.LayoutParams(
                if (isSel) dp(24) else dp(7),
                dp(7)
            ).apply { marginEnd = dp(8) }
            dot.layoutParams = lp
            dot.setBackgroundResource(if (isSel) R.drawable.bg_dot_active else R.drawable.bg_dot_inactive)
            pageDotsRow.addView(dot)
        }
    }

    private fun setupAppDrawer() {
        loadInstalledApps()
        appDrawerAdapter = AppDrawerAdapter(allApps) { entry ->
            val launch = packageManager.getLaunchIntentForPackage(entry.packageName)
            if (launch != null) {
                startActivity(launch)
                appDrawerOverlay.visibility = View.GONE
            }
        }
        rvAllApps.layoutManager = GridLayoutManager(this, 6)
        rvAllApps.adapter = appDrawerAdapter

        etSearchApps.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase().orEmpty()
                val filtered = if (query.isEmpty()) allApps else allApps.filter { it.label.lowercase().contains(query) }
                appDrawerAdapter.updateList(filtered)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun loadInstalledApps() {
        allApps.clear()
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val infos: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)
        for (ri in infos) {
            val pkg = ri.activityInfo.packageName
            if (pkg == packageName) continue
            allApps.add(
                AppEntry(
                    label = ri.loadLabel(packageManager).toString(),
                    packageName = pkg,
                    icon = ri.loadIcon(packageManager)
                )
            )
        }
        allApps.sortBy { it.label.lowercase() }
    }

    private fun setupControls() {
        findViewById<ImageButton>(R.id.btnTopHome).setOnClickListener {
            appDrawerOverlay.visibility = View.GONE
            settingsOverlay.visibility = View.GONE
            tilePager.currentItem = 0
        }
        findViewById<LinearLayout>(R.id.searchBar).setOnClickListener { openAppDrawer() }
        findViewById<ImageButton>(R.id.btnAppDrawer).setOnClickListener { openAppDrawer() }
        findViewById<TextView>(R.id.btnCloseDrawer).setOnClickListener { appDrawerOverlay.visibility = View.GONE }

        findViewById<ImageButton>(R.id.btnDockNav).setOnClickListener { launchFirstInstalled(listOf("com.google.android.apps.maps", "com.waze")) }
        findViewById<ImageButton>(R.id.btnDockMusic).setOnClickListener { launchFirstInstalled(listOf("com.custom.mbuxmusic", "com.google.android.apps.youtube.music", "com.ts.music")) }
        findViewById<ImageButton>(R.id.btnDockPhone).setOnClickListener { launchFirstInstalled(listOf("com.xyauto.bt", "com.ts.bt", "com.tw.bt")) }
        findViewById<ImageButton>(R.id.btnDockSettings).setOnClickListener { settingsOverlay.visibility = View.VISIBLE }
        findViewById<TextView>(R.id.btnCloseSettings).setOnClickListener { settingsOverlay.visibility = View.GONE }

        val cycleAccent = {
            accentIdx = (accentIdx + 1) % accents.size
            val (name, hex) = accents[accentIdx]
            btnAccentToggle.text = name
            val c = Color.parseColor(hex)
            btnAccentToggle.setTextColor(c)
            btnDockDefaultHome.setTextColor(c)
        }
        btnAccentToggle.setOnClickListener { cycleAccent() }
        findViewById<Button>(R.id.btnCycleAccentSettings).setOnClickListener { cycleAccent() }

        val openHomePicker = {
            try {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }
        btnDockDefaultHome.setOnClickListener { openHomePicker() }
        findViewById<Button>(R.id.btnSetDefaultLauncher).setOnClickListener { openHomePicker() }

        findViewById<Button>(R.id.btnOpenAndroidSettings).setOnClickListener { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        findViewById<Button>(R.id.btnOpenEqSettings).setOnClickListener { openEq() }
    }

    private fun openAppDrawer() {
        settingsOverlay.visibility = View.GONE
        appDrawerOverlay.visibility = View.VISIBLE
    }

    private fun openEq() {
        val eqPackages = listOf("com.ts.main", "com.xyauto.eq", "com.tw.eq", "com.android.musicfx")
        for (pkg in eqPackages) {
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                startActivity(intent)
                return
            }
        }
        try {
            startActivity(Intent("android.media.action.DISPLAY_AUDIO_EFFECT_CONTROL_PANEL"))
        } catch (_: Exception) {
            Toast.makeText(this, "No DSP app found on head unit", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchFirstInstalled(candidates: List<String>) {
        for (pkg in candidates) {
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                startActivity(intent)
                return
            }
        }
        Toast.makeText(this, "App not installed — pick it from All Apps", Toast.LENGTH_SHORT).show()
        openAppDrawer()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onBackPressed() {
        when {
            appDrawerOverlay.visibility == View.VISIBLE -> appDrawerOverlay.visibility = View.GONE
            settingsOverlay.visibility == View.VISIBLE -> settingsOverlay.visibility = View.GONE
            else -> tilePager.currentItem = 0
        }
    }

    class TilePagerAdapter(private val pages: List<List<HomeTile>>) : RecyclerView.Adapter<TilePagerAdapter.PageVH>() {
        class PageVH(view: View) : RecyclerView.ViewHolder(view) {
            val rv: RecyclerView = view.findViewById(R.id.rvPageGrid)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageVH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_tile_page, parent, false)
            return PageVH(v)
        }

        override fun onBindViewHolder(holder: PageVH, position: Int) {
            holder.rv.layoutManager = GridLayoutManager(holder.itemView.context, 4)
            holder.rv.adapter = HomeTileAdapter(pages[position])
        }

        override fun getItemCount(): Int = pages.size
    }

    class HomeTileAdapter(private val items: List<HomeTile>) : RecyclerView.Adapter<HomeTileAdapter.TileVH>() {
        class TileVH(view: View) : RecyclerView.ViewHolder(view) {
            val ivIcon: ImageView = view.findViewById(R.id.ivTileIcon)
            val tvTitle: TextView = view.findViewById(R.id.tvTileTitle)
            val tvSub: TextView = view.findViewById(R.id.tvTileSubtitle)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TileVH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_home_tile, parent, false)
            return TileVH(v)
        }

        override fun onBindViewHolder(holder: TileVH, position: Int) {
            val item = items[position]
            holder.ivIcon.setImageResource(item.iconRes)
            holder.tvTitle.text = item.title
            holder.tvSub.text = item.subtitle
            holder.itemView.setOnClickListener { item.action() }
        }

        override fun getItemCount(): Int = items.size
    }

    class AppDrawerAdapter(
        private var items: List<AppEntry>,
        private val onClick: (AppEntry) -> Unit
    ) : RecyclerView.Adapter<AppDrawerAdapter.AppVH>() {
        class AppVH(view: View) : RecyclerView.ViewHolder(view) {
            val ivIcon: ImageView = view.findViewById(R.id.ivAppIcon)
            val tvLabel: TextView = view.findViewById(R.id.tvAppLabel)
        }

        fun updateList(newList: List<AppEntry>) {
            items = newList
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppVH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app_drawer, parent, false)
            return AppVH(v)
        }

        override fun onBindViewHolder(holder: AppVH, position: Int) {
            val item = items[position]
            holder.ivIcon.setImageDrawable(item.icon)
            holder.tvLabel.text = item.label
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
