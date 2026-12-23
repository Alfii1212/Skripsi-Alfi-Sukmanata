package com.yuch.aturdana.view

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.yuch.aturdana.ui.MotionActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import com.yuch.aturdana.R
import com.yuch.aturdana.databinding.ActivityScanBinding
import com.yuch.aturdana.scan.ScanDraft
import com.yuch.aturdana.scan.ScanViewModel
import java.io.File
import java.io.IOException

class ScanActivity : MotionActivity() {
    private lateinit var binding: ActivityScanBinding
    private lateinit var model: ScanViewModel

    private val pickImage = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                model.selectImage(uri)
            } catch (exception: SecurityException) {
                Toast.makeText(this, R.string.scan_image_access_error, Toast.LENGTH_LONG).show()
            }
        }
    }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = model.cameraUri?.let(Uri::parse)
        if (saved && uri != null) model.selectImage(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        model = ViewModelProvider(this)[ScanViewModel::class.java]

        binding.btnBack.setOnClickListener { finish() }
        binding.buttonCamera.setOnClickListener { openCamera() }
        binding.buttonGallery.setOnClickListener {
            try {
                pickImage.launch(arrayOf("image/*"))
            } catch (exception: ActivityNotFoundException) {
                Toast.makeText(this, R.string.scan_gallery_unavailable, Toast.LENGTH_LONG).show()
            }
        }
        binding.buttonRead.setOnClickListener { model.scan() }
        binding.buttonManual.setOnClickListener { finish() }

        model.imageUri.observe(this) { value ->
            com.yuch.aturdana.ui.AppMotion.show(binding.imagePreview, value != null)
            if (value != null) Glide.with(this).load(Uri.parse(value)).fitCenter().into(binding.imagePreview)
            binding.buttonRead.isEnabled = value != null && model.loading.value != true
        }
        model.loading.observe(this) { loading ->
            com.yuch.aturdana.ui.AppMotion.show(binding.scanProgress, loading)
            binding.buttonRead.isEnabled = !loading && model.imageUri.value != null
            binding.buttonRead.setText(if (loading) R.string.scan_reading else R.string.scan_read)
            binding.buttonCamera.isEnabled = !loading
            binding.buttonGallery.isEnabled = !loading
        }
        model.error.observe(this) { error ->
            binding.scanError.text = error
            com.yuch.aturdana.ui.AppMotion.show(binding.scanError, error != null)
        }
        model.result.observe(this) { json ->
            if (json != null) {
                setResult(Activity.RESULT_OK, Intent().putExtra(ScanDraft.EXTRA_DRAFT, json))
                finish()
            }
        }
    }

    private fun openCamera() {
        try {
            val directory = File(cacheDir, "scans").apply { mkdirs() }
            directory.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000 }
                ?.forEach { it.delete() }
            val image = File.createTempFile("receipt_", ".jpg", directory)
            val uri = FileProvider.getUriForFile(this, "$packageName.scan-files", image)
            model.cameraUri = uri.toString()
            takePicture.launch(uri)
        } catch (exception: ActivityNotFoundException) {
            Toast.makeText(this, R.string.scan_camera_unavailable, Toast.LENGTH_LONG).show()
        } catch (exception: IOException) {
            Toast.makeText(this, R.string.scan_image_access_error, Toast.LENGTH_LONG).show()
        } catch (exception: SecurityException) {
            Toast.makeText(this, R.string.scan_image_access_error, Toast.LENGTH_LONG).show()
        }
    }
}
