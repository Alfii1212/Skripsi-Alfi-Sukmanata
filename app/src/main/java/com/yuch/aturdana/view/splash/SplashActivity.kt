package com.yuch.aturdana.view.splash

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.yuch.aturdana.ui.MotionActivity
import com.google.firebase.auth.FirebaseAuth
import com.yuch.aturdana.databinding.ActivitySplashBinding
import com.yuch.aturdana.view.login.LoginActivity
import com.yuch.aturdana.view.main.MainActivity

class SplashActivity : MotionActivity() {
    override val animateEntrance = true
    private lateinit var binding: ActivitySplashBinding
    private lateinit var auth: FirebaseAuth
    private val handler = Handler(Looper.getMainLooper())
    private val openApp = Runnable {
        startActivity(Intent(this, if (auth.currentUser != null) MainActivity::class.java else LoginActivity::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        auth = FirebaseAuth.getInstance()
        supportActionBar?.hide()

        handler.postDelayed(openApp, if (com.yuch.aturdana.ui.AppMotion.enabled(this)) 400 else 0)
    }

    override fun onDestroy() {
        handler.removeCallbacks(openApp)
        super.onDestroy()
    }
}
