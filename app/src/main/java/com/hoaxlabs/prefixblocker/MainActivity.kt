package com.hoaxlabs.prefixblocker

import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private lateinit var rules: BlockRules
    private lateinit var roleManager: RoleManager

    private lateinit var roleStatus: TextView
    private lateinit var roleButton: Button
    private lateinit var prefixAdapter: ArrayAdapter<String>
    private lateinit var logView: TextView
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        rules = BlockRules(this)
        roleManager = getSystemService(RoleManager::class.java)

        roleStatus = findViewById(R.id.roleStatus)
        roleButton = findViewById(R.id.roleButton)
        logView = findViewById(R.id.logView)
        emptyView = findViewById(R.id.emptyView)

        roleButton.setOnClickListener {
            if (!roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                startActivityForResult(
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), REQ_ROLE
                )
            } else if (!hasContactsPermission()) {
                requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS)
            }
        }

        findViewById<Switch>(R.id.enabledSwitch).apply {
            isChecked = rules.enabled
            setOnCheckedChangeListener { _, on -> rules.enabled = on }
        }
        findViewById<Switch>(R.id.hiddenSwitch).apply {
            isChecked = rules.blockHidden
            setOnCheckedChangeListener { _, on -> rules.blockHidden = on }
        }

        val ccInput = findViewById<EditText>(R.id.countryCodeInput)
        ccInput.setText(rules.countryCode)
        ccInput.setOnFocusChangeListener { _, has -> if (!has) rules.countryCode = ccInput.text.toString() }

        val prefixInput = findViewById<EditText>(R.id.prefixInput)
        findViewById<Button>(R.id.addButton).setOnClickListener {
            rules.countryCode = ccInput.text.toString()
            if (rules.addPrefix(prefixInput.text.toString())) {
                prefixInput.text.clear()
                refresh()
            } else {
                Toast.makeText(this, "Enter a new prefix (digits, optional +)", Toast.LENGTH_SHORT).show()
            }
        }

        prefixAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        findViewById<ListView>(R.id.prefixList).apply {
            adapter = prefixAdapter
            setOnItemClickListener { _, _, pos, _ ->
                val p = prefixAdapter.getItem(pos) ?: return@setOnItemClickListener
                AlertDialog.Builder(this@MainActivity)
                    .setMessage("Stop blocking calls starting with $p?")
                    .setPositiveButton("Remove") { _, _ -> rules.removePrefix(p); refresh() }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        // Quick tester: type a number, see if it would be blocked.
        val testInput = findViewById<EditText>(R.id.testInput)
        findViewById<Button>(R.id.testButton).setOnClickListener {
            rules.countryCode = ccInput.text.toString()
            val hit = rules.matchingPrefix(testInput.text.toString())
            Toast.makeText(
                this,
                if (hit != null) "Would be BLOCKED (prefix $hit)" else "Would be allowed",
                Toast.LENGTH_SHORT
            ).show()
        }

        findViewById<Button>(R.id.clearLogButton).setOnClickListener { rules.clearLog(); refresh() }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun hasContactsPermission() =
        checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        refresh()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_ROLE) {
            if (roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) && !hasContactsPermission())
                requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS)
            refresh()
        }
    }

    private fun refresh() {
        val held = roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        val contacts = hasContactsPermission()
        when {
            !held -> {
                roleStatus.text = "⚠️ Not active — set this app as your call screening app"
                roleButton.text = "Set as call screening app"
            }
            !contacts -> {
                roleStatus.text = "⚠️ Active, but numbers saved in your contacts are NOT screened"
                roleButton.text = "Allow contacts access to screen them too"
            }
            else -> roleStatus.text = "✅ Active — screening all calls, including contacts"
        }
        roleButton.visibility = if (held && contacts) View.GONE else View.VISIBLE

        prefixAdapter.clear()
        prefixAdapter.addAll(rules.prefixes)
        emptyView.visibility = if (rules.prefixes.isEmpty()) View.VISIBLE else View.GONE

        logView.text = rules.log.joinToString("\n").ifEmpty { "No calls blocked yet." }
        findViewById<TextView>(R.id.seenView).text = rules.seen.joinToString("\n").ifEmpty {
            "The app hasn't seen any calls yet. If you got a call after setting it up, " +
            "Android isn't passing calls to this app — see the status at the top."
        }
    }

    companion object {
        private const val REQ_ROLE = 1
        private const val REQ_CONTACTS = 2
    }
}
