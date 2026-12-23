package com.yuch.aturdana.view

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.storage.FirebaseStorage
import com.yuch.aturdana.R
import com.yuch.aturdana.data.pref.UserModel
import com.yuch.aturdana.databinding.ActivityEditProfileBinding
import com.yuch.aturdana.ui.MotionActivity
import com.yuch.aturdana.ui.MotionDialogBuilder
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditProfileActivity : MotionActivity() {
    private lateinit var binding: ActivityEditProfileBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val database by lazy { FirebaseDatabase.getInstance().getReference("users") }
    private val storage by lazy { FirebaseStorage.getInstance().getReference("images") }
    private var originalUser: UserModel? = null
    private var uri: Uri? = null
    private var saving = false
    private var restoredName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        restoredName = savedInstanceState?.getString("draft_name")
        uri = savedInstanceState?.getString("draft_photo")?.let(Uri::parse)

        val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { selected ->
            if (selected != null) {
                uri = selected
                showPhoto(selected)
                binding.photoStatus.setText(R.string.profile_photo_selected)
            }
        }
        binding.btnChangePhoto.setOnClickListener { pickImage.launch("image/*") }
        binding.btnBack.setOnClickListener { leaveEditor() }
        binding.btnCancel.setOnClickListener { leaveEditor() }
        binding.btnRetry.setOnClickListener { loadProfile() }
        binding.btnSave.setOnClickListener { saveProfile() }
        binding.etNama.doAfterTextChanged { binding.nameLayout.error = null }
        binding.etNama.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) {
                if (!saving && originalUser != null) saveProfile()
                true
            } else false
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = leaveEditor()
        })
        loadProfile()
    }

    private fun loadProfile() {
        val currentUser = auth.currentUser
        setEditable(false)
        binding.btnRetry.visibility = View.GONE
        if (currentUser == null) {
            showLoadError(R.string.profile_session_expired, retry = false)
            return
        }
        binding.progressBar.visibility = View.VISIBLE
        showStatus(R.string.profile_loading)
        database.child(currentUser.uid).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isFinishing || isDestroyed) return
                val user = snapshot.getValue(UserModel::class.java)
                if (user == null) {
                    showLoadError(R.string.profile_missing, retry = false)
                    return
                }
                originalUser = user
                binding.etNama.setText(restoredName ?: user.username)
                restoredName = null
                binding.tvEmail.text = user.email.ifBlank { currentUser.email.orEmpty() }
                showPhoto(uri ?: user.avatarUrl)
                binding.photoStatus.setText(
                    if (uri == null) R.string.profile_photo_hint else R.string.profile_photo_selected
                )
                binding.progressBar.visibility = View.GONE
                binding.statusMessage.visibility = View.GONE
                setEditable(true)
            }

            override fun onCancelled(error: DatabaseError) {
                if (!isFinishing && !isDestroyed) showLoadError(R.string.profile_load_error)
            }
        })
    }

    private fun showPhoto(source: Any?) {
        Glide.with(this).load(source)
            .placeholder(R.drawable.baseline_person_24)
            .error(R.drawable.baseline_person_24)
            .into(binding.ivAvatar)
    }

    private fun showLoadError(@StringRes message: Int, retry: Boolean = true) {
        binding.progressBar.visibility = View.GONE
        showStatus(message, error = true)
        binding.btnRetry.visibility = if (retry) View.VISIBLE else View.GONE
    }

    private fun setEditable(editable: Boolean) {
        binding.etNama.isEnabled = editable
        binding.btnChangePhoto.isEnabled = editable
        binding.btnSave.isEnabled = editable
    }

    private fun showStatus(@StringRes message: Int, error: Boolean = false) {
        binding.statusMessage.setText(message)
        binding.statusMessage.setTextColor(getColor(if (error) R.color.negative_text else R.color.text_secondary))
        binding.statusMessage.visibility = View.VISIBLE
    }

    private fun hasChanges(): Boolean = originalUser?.let {
        binding.etNama.text.toString().trim() != it.username || uri != null
    } ?: false

    private fun leaveEditor() {
        if (saving) return
        if (!hasChanges()) {
            finish()
            return
        }
        MotionDialogBuilder(this)
            .setTitle(R.string.profile_discard_title)
            .setMessage(R.string.profile_discard_message)
            .setNegativeButton(R.string.profile_keep_editing, null)
            .setPositiveButton(R.string.profile_discard) { _, _ -> finish() }
            .show()
    }

    private fun saveProfile() {
        if (saving || originalUser == null) return
        val name = binding.etNama.text.toString().trim()
        if (name.isBlank()) {
            binding.nameLayout.error = getString(R.string.profile_name_required)
            binding.etNama.requestFocus()
            return
        }
        if (!hasChanges()) {
            showStatus(R.string.profile_unchanged)
            return
        }
        val userId = auth.currentUser?.uid
        if (userId == null) {
            showStatus(R.string.profile_session_expired, error = true)
            return
        }
        saving = true
        setEditable(false)
        binding.btnBack.isEnabled = false
        binding.btnCancel.isEnabled = false
        binding.btnSave.setText(R.string.profile_saving)
        binding.progressBar.visibility = View.VISIBLE
        val photo = uri
        if (photo == null) {
            writeProfile(userId, name, null)
            return
        }
        showStatus(R.string.profile_uploading)
        lifecycleScope.launch {
            val bytes = try {
                withContext(Dispatchers.IO) { compressImage(photo) }
            } catch (exception: Exception) {
                if (exception is kotlinx.coroutines.CancellationException) throw exception
                saveFailed(R.string.profile_photo_error)
                return@launch
            }
            val imageRef = storage.child("$userId/avatar.jpg")
            imageRef.putBytes(bytes).addOnSuccessListener {
                imageRef.downloadUrl.addOnSuccessListener { downloadUrl ->
                    writeProfile(userId, name, downloadUrl.toString())
                }.addOnFailureListener { saveFailed(R.string.profile_photo_save_error) }
            }.addOnFailureListener { saveFailed(R.string.profile_photo_save_error) }
        }
    }

    private fun writeProfile(userId: String, name: String, avatarUrl: String?) {
        showStatus(R.string.profile_saving)
        val changes = mutableMapOf<String, Any>("username" to name)
        if (avatarUrl != null) changes["avatarUrl"] = avatarUrl
        database.child(userId).updateChildren(changes)
            .addOnSuccessListener {
                Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { saveFailed(R.string.profile_save_error) }
    }

    private fun saveFailed(@StringRes message: Int) {
        if (isFinishing || isDestroyed) return
        saving = false
        setEditable(true)
        binding.btnBack.isEnabled = true
        binding.btnCancel.isEnabled = true
        binding.btnSave.setText(R.string.profile_save)
        binding.progressBar.visibility = View.GONE
        showStatus(message, error = true)
    }

    private fun compressImage(photo: Uri): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(photo).use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (bounds.outWidth / inSampleSize > 1024 || bounds.outHeight / inSampleSize > 1024) {
                inSampleSize *= 2
            }
        }
        val bitmap = contentResolver.openInputStream(photo).use {
            requireNotNull(BitmapFactory.decodeStream(it, null, options))
        }
        return try {
            ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (originalUser != null) outState.putString("draft_name", binding.etNama.text.toString())
        outState.putString("draft_photo", uri?.toString())
        super.onSaveInstanceState(outState)
    }

    override fun onSupportNavigateUp(): Boolean {
        leaveEditor()
        return true
    }
}
