package com.derestrictbanks.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class AppPickerActivity : AppCompatActivity() {

    private lateinit var store: SavedStateStore
    private lateinit var adapter: AppListAdapter
    private lateinit var allApps: List<AppEntry>
    private lateinit var tvEmpty: TextView
    private lateinit var chipUpi: Chip
    private lateinit var chipAll: Chip

    private var searchQuery: String = ""
    private var filterUpiOnly: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_picker)

        store = SavedStateStore(this)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        tvEmpty = findViewById(R.id.tvEmpty)
        chipUpi = findViewById(R.id.chipUpi)
        chipAll = findViewById(R.id.chipAll)
        val chipGroup = findViewById<ChipGroup>(R.id.chipGroupFilter)
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val rvApps = findViewById<RecyclerView>(R.id.rvApps)

        adapter = AppListAdapter { entry ->
            store.selectedApp = SelectedApp(entry.packageName, entry.label)
            setResult(RESULT_OK)
            finish()
        }
        rvApps.layoutManager = LinearLayoutManager(this)
        rvApps.adapter = adapter

        allApps = SystemInspector.listLaunchableApps(this)
        val upiCount = allApps.count { it.isUpiApp }
        chipUpi.text = getString(R.string.filter_upi) + " ($upiCount)"
        chipAll.text = getString(R.string.filter_all) + " (${allApps.size})"

        // Default to UPI apps when any are installed, otherwise fall back to All Apps.
        if (upiCount == 0) {
            filterUpiOnly = false
            chipAll.isChecked = true
        }

        chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            filterUpiOnly = checkedIds.contains(R.id.chipUpi)
            applyFilter()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim().orEmpty().lowercase()
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        applyFilter()
    }

    private fun applyFilter() {
        val filtered = allApps.filter { app ->
            val matchesTab = !filterUpiOnly || app.isUpiApp
            val matchesQuery = searchQuery.isEmpty() ||
                app.label.lowercase().contains(searchQuery) ||
                app.packageName.lowercase().contains(searchQuery)
            matchesTab && matchesQuery
        }
        adapter.submit(filtered)
        tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private class AppListAdapter(
        private val onSelect: (AppEntry) -> Unit
    ) : RecyclerView.Adapter<AppListAdapter.Holder>() {

        private var items: List<AppEntry> = emptyList()

        fun submit(newItems: List<AppEntry>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_app_row, parent, false)
            return Holder(view)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.icon.setImageDrawable(item.icon)
            holder.name.text = item.label
            holder.pkg.text = item.packageName
            holder.badge.visibility = if (item.isUpiApp) View.VISIBLE else View.GONE
            holder.itemView.setOnClickListener { onSelect(item) }
        }

        override fun getItemCount(): Int = items.size

        class Holder(view: View) : RecyclerView.ViewHolder(view) {
            val icon: ImageView = view.findViewById(R.id.ivAppIcon)
            val name: TextView = view.findViewById(R.id.tvAppName)
            val pkg: TextView = view.findViewById(R.id.tvAppPackage)
            val badge: TextView = view.findViewById(R.id.tvUpiBadge)
        }
    }
}
