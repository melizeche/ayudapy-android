package org.ayudapy.ui.activity

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        binding = ActivityInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            windowInsets
        }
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
