package org.ayudapy.ui.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import org.ayudapy.databinding.ActivityInfoBinding

class InfoActivity : AppCompatActivity() {

    companion object {
        fun start(context: Context) {
            val intent = Intent(context, InfoActivity::class.java)
            context.startActivity(intent)
        }
    }

    private lateinit var binding: ActivityInfoBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.termsLabel.setOnClickListener {
            WebActivity.start(this, "https://ayudapy.org/legal")
        }
        binding.faqLabel.setOnClickListener {
            WebActivity.start(this, "https://ayudapy.org/preguntas_frecuentes")
        }
        binding.ayudapyLabel.setOnClickListener {
            WebActivity.start(this, "https://ayudapy.org")
        }
        binding.gitlabLabel.setOnClickListener {
            WebActivity.start(this, "https://gitlab.com/rubenlop88/ayudapy")
        }
    }
}
