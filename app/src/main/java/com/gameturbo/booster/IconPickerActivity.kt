package com.gameturbo.booster

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

class IconPickerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "image/*" }
            startActivityForResult(intent, 1001)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Intent.ACTION_PICK); fallback.type = "image/*"
                startActivityForResult(fallback, 1001)
            } catch (_: Exception) { Toast.makeText(this, "Gallery open nahi ho payi", Toast.LENGTH_SHORT).show(); finish() }
        }
    }
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == RESULT_OK && data?.data != null) {
            try {
                val uri: Uri = data.data!!
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                if (bmp != null) {
                    val scaled = Bitmap.createScaledBitmap(bmp, 220, 220, true)
                    val file = File(filesDir, "custom_gt_icon.png")
                    FileOutputStream(file).use { out -> scaled.compress(Bitmap.CompressFormat.PNG, 95, out) }
                    FloatingPanelService.instance?.reloadCustomIcon()
                    Toast.makeText(this, "✅ Panel Icon Change Ho Gaya!", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(this, "Photo load nahi hui", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(this, "Photo set karne me error", Toast.LENGTH_SHORT).show() }
        }
        finish()
    }
}
