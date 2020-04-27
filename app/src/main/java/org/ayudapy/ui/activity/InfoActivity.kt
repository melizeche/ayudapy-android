package org.ayudapy.ui.activity

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import kotlinx.android.synthetic.main.activity_info.*
import org.ayudapy.R

class InfoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_info)
        terms_label.setOnClickListener { startWeb("https://ayudapy.org/legal") }
        faq_label.setOnClickListener { startWeb("https://ayudapy.org/preguntas_frecuentes") }
        ayudapy_label.setOnClickListener { startWeb("https://ayudapy.org") }
        gitlab_label.setOnClickListener { startWeb("https://gitlab.com/rubenlop88/ayudapy") }
    }

    private fun startWeb(url: String) {
        val intent = Intent(this, WebViewActivity::class.java).apply {
            putExtra("pageUrl", url)
        }
        startActivity(intent)
    }
}
