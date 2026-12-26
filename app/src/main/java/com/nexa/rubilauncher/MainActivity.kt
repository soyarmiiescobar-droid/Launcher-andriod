package com.nexa.rubilauncher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private lateinit var appDrawerOverlay: View
    private lateinit var drawerSearchInput: EditText
    private lateinit var appsRecyclerView: RecyclerView
    private lateinit var appAdapter: AppAdapter
    private var allApps: List<AppInfo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        appDrawerOverlay = findViewById(R.id.appDrawerOverlay)
        drawerSearchInput = findViewById(R.id.drawerSearchInput)
        appsRecyclerView = findViewById(R.id.appsRecyclerView)

        setupAppDrawer()
        setupHomeButtons()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (appDrawerOverlay.visibility == View.VISIBLE) {
                    closeDrawer()
                }
            }
        })
    }

    private fun setupAppDrawer() {
        allApps = loadInstalledApps()
        appAdapter = AppAdapter(allApps) { app ->
            launchPackage(app.packageName)
            closeDrawer()
        }
        appsRecyclerView.layoutManager = GridLayoutManager(this, 4)
        appsRecyclerView.adapter = appAdapter

        findViewById<View>(R.id.btnCloseDrawer).setOnClickListener { closeDrawer() }

        drawerSearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase() ?: ""
                val filtered = if (query.isEmpty()) {
                    allApps
                } else {
                    allApps.filter { it.label.lowercase().contains(query) }
                }
                appAdapter.updateList(filtered)
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupHomeButtons() {
        // Clima
        findViewById<View>(R.id.weatherCard).setOnClickListener {
            openUrl("https://www.google.com/search?q=clima")
        }

        // Fila de favoritos
        findViewById<View>(R.id.btnStore).setOnClickListener {
            if (!launchAnyPackage(listOf("com.sec.android.app.samsungapps", "com.android.vending"))) {
                openDrawer()
            }
        }
        findViewById<View>(R.id.btnPlayStore).setOnClickListener {
            if (!launchAnyPackage(listOf("com.android.vending"))) {
                openUrl("https://play.google.com/store")
            }
        }
        findViewById<View>(R.id.btnApps).setOnClickListener {
            openDrawer()
        }
        findViewById<View>(R.id.btnWhatsApp).setOnClickListener {
            if (!launchAnyPackage(listOf("com.whatsapp", "com.whatsapp.w4b"))) {
                Toast.makeText(this, "WhatsApp no está instalado", Toast.LENGTH_SHORT).show()
            }
        }

        // Buscador
        findViewById<View>(R.id.searchBar).setOnClickListener {
            openDrawer()
            drawerSearchInput.requestFocus()
        }
        findViewById<View>(R.id.btnVoiceSearch).setOnClickListener {
            openUrl("https://www.google.com")
        }

        // Dock inferior
        findViewById<View>(R.id.dockPhone).setOnClickListener {
            tryStartActivity(Intent(Intent.ACTION_DIAL))
        }
        findViewById<View>(R.id.dockMessages).setOnClickListener {
            val smsIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MESSAGING)
            }
            if (!tryStartActivity(smsIntent)) {
                launchAnyPackage(listOf("com.google.android.apps.messaging", "com.samsung.android.messaging"))
            }
        }
        findViewById<View>(R.id.dockBrowser).setOnClickListener {
            if (!launchAnyPackage(listOf("com.android.chrome"))) {
                openUrl("https://www.google.com")
            }
        }
        findViewById<View>(R.id.dockCamera).setOnClickListener {
            val camIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            if (!tryStartActivity(camIntent)) {
                Toast.makeText(this, "No se encontró la cámara", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openDrawer() {
        allApps = loadInstalledApps()
        appAdapter.updateList(allApps)
        drawerSearchInput.setText("")
        appDrawerOverlay.visibility = View.VISIBLE
    }

    private fun closeDrawer() {
        appDrawerOverlay.visibility = View.GONE
    }

    private fun loadInstalledApps(): List<AppInfo> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = pm.queryIntentActivities(intent, 0)
        return activities
            .filter { it.activityInfo.packageName != packageName }
            .map { resolveInfo ->
                AppInfo(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = resolveInfo.activityInfo.packageName,
                    icon = resolveInfo.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private fun launchPackage(pkg: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return tryStartActivity(intent)
    }

    private fun launchAnyPackage(packages: List<String>): Boolean {
        for (pkg in packages) {
            if (launchPackage(pkg)) return true
        }
        return false
    }

    private fun openUrl(url: String) {
        tryStartActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    private fun tryStartActivity(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}
