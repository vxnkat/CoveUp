package com.vxnkat.coveup

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.IntentCompat
import com.vxnkat.coveup.ui.CoveUpApp

class MainActivity : ComponentActivity() {

    private lateinit var state: AppState

    private val pickFiles = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) state.onPicked(uris)
    }
    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        state.onPhotoResult(ok)
    }
    private val createZip = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        state.onZipTarget(uri)
    }
    private val createFile = registerForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        state.onFileTarget(uri)
    }
    private val pickZip = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        state.restore(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        state = AppState(this).also { s ->
            s.launchPick = { pickFiles.launch(arrayOf("*/*")) }
            s.launchCamera = { uri ->
                try {
                    takePhoto.launch(uri)
                } catch (e: ActivityNotFoundException) {
                    s.toast("No camera app found")
                    s.onPhotoResult(false)
                }
            }
            s.launchCreateZip = { name -> createZip.launch(name) }
            s.launchCreateFile = { name -> createFile.launch(name) }
            s.launchRestore = { pickZip.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) }
        }
        setContent { CoveUpApp(state) }
        handleIncoming(intent)
        addOnNewIntentListener { handleIncoming(it) }
    }

    override fun onStart() {
        super.onStart()
        if (::state.isInitialized) state.onForeground()
    }

    override fun onStop() {
        super.onStop()
        if (::state.isInitialized) state.onBackground()
    }

    private fun handleIncoming(i: Intent?) {
        if (i == null) return
        val uris = ArrayList<Uri>()
        when (i.action) {
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java)?.let { uris.add(it) }
            Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java)?.let { uris.addAll(it) }
        }
        if (uris.isNotEmpty()) {
            i.action = null // handle once
            state.onSharedIn(uris)
        }
    }
}
