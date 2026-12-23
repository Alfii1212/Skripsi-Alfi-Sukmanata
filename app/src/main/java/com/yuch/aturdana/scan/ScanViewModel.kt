package com.yuch.aturdana.scan

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.io.IOException

class ScanViewModel(application: Application, private val savedState: SavedStateHandle) : AndroidViewModel(application) {
    val imageUri = savedState.getLiveData<String?>("image_uri")
    val loading = MutableLiveData(false)
    val error = MutableLiveData<String?>(null)
    val result = MutableLiveData<String?>(null)
    var cameraUri: String?
        get() = savedState["camera_uri"]
        set(value) { savedState["camera_uri"] = value }

    fun selectImage(uri: Uri) {
        imageUri.value = uri.toString()
        error.value = null
        result.value = null
    }

    fun scan() {
        val uri = imageUri.value?.let(Uri::parse) ?: return
        if (loading.value == true) return
        loading.value = true
        error.value = null
        viewModelScope.launch {
            try {
                val draft = withContext(Dispatchers.IO) {
                    val bitmap = ScanImageLoader.load(getApplication<Application>().contentResolver, uri)
                    try {
                        ReceiptScanner().extract(bitmap)
                    } finally {
                        bitmap.recycle()
                    }
                }
                result.value = draft.json
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                error.value = when (exception) {
                    is ScanApiException -> when (exception.status) {
                        401, 403 -> "Kunci Gemini tidak valid atau tidak memiliki akses. Periksa konfigurasi API."
                        402, 429 -> "Kuota atau tagihan Gemini bermasalah. Periksa penggunaan API atau coba lagi nanti."
                        else -> "Layanan scan belum dapat diakses. Coba lagi nanti atau catat secara manual."
                    }
                    is java.net.SocketTimeoutException, is java.io.InterruptedIOException ->
                        "Pembacaan terlalu lama. Periksa koneksi lalu coba lagi."
                    is IOException, is SecurityException -> "Gambar atau koneksi tidak dapat diakses. Pilih ulang gambar dan periksa internet."
                    is JSONException -> "Hasil scan belum terbaca dengan benar. Coba gambar yang lebih jelas."
                    is IllegalArgumentException -> exception.message ?: "Data pada gambar belum terbaca."
                    else -> "Scan gagal. Periksa internet, coba lagi, atau catat secara manual."
                }
            } finally {
                loading.value = false
            }
        }
    }
}
