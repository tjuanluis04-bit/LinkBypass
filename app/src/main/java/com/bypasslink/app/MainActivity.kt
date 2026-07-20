package com.bypasslink.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bypasslink.app.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var lastResolvedUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnResolve.setOnClickListener {
            resolveCurrentInput()
        }

        binding.btnOpen.setOnClickListener {
            lastResolvedUrl?.let { url ->
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                startActivity(intent)
            }
        }

        binding.btnCopy.setOnClickListener {
            lastResolvedUrl?.let { url ->
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("URL", url))
                Toast.makeText(this, getString(R.string.copied), Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnShare.setOnClickListener {
            lastResolvedUrl?.let { url ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, url)
                }
                startActivity(Intent.createChooser(shareIntent, getString(R.string.btn_share)))
            }
        }

        handleIncomingIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    /** Si la app se abrió desde "Compartir" con un enlace, lo carga y resuelve automáticamente. */
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            val extractedUrl = sharedText?.let { extractUrl(it) }
            if (extractedUrl != null) {
                binding.editUrl.setText(extractedUrl)
                resolveCurrentInput()
            }
        }
    }

    private fun extractUrl(text: String): String? {
        val regex = Regex("""https?://\S+""")
        return regex.find(text)?.value ?: text.trim().ifEmpty { null }
    }

    private fun resolveCurrentInput() {
        val input = binding.editUrl.text?.toString()?.trim().orEmpty()
        if (input.isEmpty()) {
            binding.urlInputLayout.error = getString(R.string.error_invalid_url)
            return
        }
        binding.urlInputLayout.error = null
        setLoading(true)

        lifecycleScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                UrlResolver.resolve(input)
            }
            setLoading(false)
            when (outcome) {
                is ResolveOutcome.Success -> showResult(outcome.result)
                is ResolveOutcome.Failure -> showError(outcome.message)
            }
        }
    }

    private fun showResult(result: ResolveResult) {
        lastResolvedUrl = result.finalUrl
        binding.labelResult.visibility = View.VISIBLE
        binding.textResult.visibility = View.VISIBLE
        binding.resultActions.visibility = View.VISIBLE
        binding.textResult.text = result.finalUrl

        binding.textHops.text = if (result.hops.size > 1) {
            "Saltos: " + result.hops.joinToString(" → ")
        } else {
            ""
        }
    }

    private fun showError(message: String) {
        binding.labelResult.visibility = View.GONE
        binding.textResult.visibility = View.GONE
        binding.resultActions.visibility = View.GONE
        binding.textHops.text = ""
        Toast.makeText(this, getString(R.string.error_resolve, message), Toast.LENGTH_LONG).show()
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnResolve.isEnabled = !loading
    }
}
