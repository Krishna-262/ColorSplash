package com.example.colorsplash

import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import yuku.ambilwarna.AmbilWarnaDialog
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() , View.OnClickListener  {
    private  lateinit var drawingView : DrawingView
    private lateinit var brushButton : ImageButton

    private lateinit var redButton : ImageButton
    private lateinit var greenButton : ImageButton
    private lateinit var orangeButton : ImageButton
    private lateinit var blueButton : ImageButton
    private lateinit var purpleButton : ImageButton
    private lateinit var undoButton : ImageButton
    private lateinit var colorPickerButton : ImageButton
    private lateinit var galleryButton : ImageButton
    private lateinit var saveButton : ImageButton
    private var saveInProgress = false
    private val openGalleryLauncher : ActivityResultLauncher<Intent> = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()){ result ->
        findViewById<ImageView>(R.id.gallery_image).setImageURI(result.data?.data)
    }
    private val requestPermission: ActivityResultLauncher<Array<String>> =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            var readGranted = false
            var writeGranted = false

            permissions.entries.forEach { entry ->
                val permissionName = entry.key
                val isGranted = entry.value

                when (permissionName) {
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    android.Manifest.permission.READ_MEDIA_IMAGES -> {
                        readGranted = isGranted
                    }
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE -> {
                        writeGranted = isGranted
                    }
                }
            }

            // If this was triggered by gallery button
            if (readGranted && !saveInProgress) {
                val pickIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                openGalleryLauncher.launch(pickIntent)
            }

            // If this was triggered by save button
            if (writeGranted && saveInProgress) {
                val layout = findViewById<ConstraintLayout>(R.id.drawing_main_layout)
                val bitmap = getBitMapFromView(layout)
                CoroutineScope(IO).launch {
                    saveImage(bitmap)
                }
            }

            if (!readGranted && !writeGranted) {
                Toast.makeText(this, "Permission Denied", Toast.LENGTH_SHORT).show()
                showDialogRationale()
            }
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        drawingView = findViewById(R.id.drawing_view)
        brushButton = findViewById(R.id.brush_button)
        brushButton.setOnClickListener {
            showBrushChooserDialog()
        }

        redButton = findViewById(R.id.red_button)
        greenButton = findViewById(R.id.green_button)
        orangeButton = findViewById(R.id.orange_button)
        blueButton = findViewById(R.id.blue_button)
        purpleButton = findViewById(R.id.purple_button)
        undoButton = findViewById(R.id.undo_button)
        colorPickerButton = findViewById(R.id.color_picker_button)
        galleryButton = findViewById(R.id.gallery_button)
        saveButton = findViewById(R.id.save_button)


        redButton.setOnClickListener(this)
        greenButton.setOnClickListener(this)
        orangeButton.setOnClickListener(this)
        blueButton.setOnClickListener (this)
        purpleButton.setOnClickListener(this)
        undoButton.setOnClickListener (this)
        colorPickerButton.setOnClickListener(this)
        galleryButton.setOnClickListener(this)
        saveButton.setOnClickListener(this)

    }


    private fun showBrushChooserDialog() {
        val brushDialog = Dialog(this)
        brushDialog.setContentView(R.layout.dialog_brush)
        val seekBarProgress = brushDialog.findViewById<SeekBar>(R.id.dialog_seekBar)
        val showProgress = brushDialog.findViewById<TextView>(R.id.dialog_textView_Progress)
        // just to restore the brushSize in the seekBar
        // initial configuration
        showProgress.text = drawingView.getBrushSize().toInt().toString()
        seekBarProgress.progress = drawingView.getBrushSize().toInt()

        seekBarProgress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener{
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {

                drawingView.changeBrushSize(seekBar.progress.toFloat())
                showProgress.text = seekBar.progress.toString()
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
            }
        })
        brushDialog.show()
    }

    override fun onClick(view: View?) {
        when(view?.id){
            R.id.red_button -> drawingView.changeColor("#F80505")

            R.id.green_button -> drawingView.changeColor("#8BEB1F")

            R.id.orange_button -> drawingView.changeColor("#FB997C")

            R.id.blue_button -> drawingView.changeColor("#0C70F8")

            R.id.purple_button -> drawingView.changeColor("#742CE9")

            R.id.undo_button -> drawingView.undoButton()

            R.id.color_picker_button -> showColorPickerDialog()

            R.id.gallery_button -> {
                saveInProgress = false
                val permissionGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    ActivityCompat.checkSelfPermission(this, android.Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
                } else {
                    ActivityCompat.checkSelfPermission(this, android.Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                }

                if (!permissionGranted) {
                    requestStoragePermission()
                } else {
                    val pickIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                    openGalleryLauncher.launch( pickIntent)
                }
            }
            R.id.save_button -> {
                saveInProgress = true
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    // No need for write permission for Android 10+
                    val layout = findViewById<ConstraintLayout>(R.id.drawing_main_layout)
                    val bitmap = getBitMapFromView(layout)
                    CoroutineScope(IO).launch {
                        saveImage(bitmap)
                    }
                } else {
                    if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        != PackageManager.PERMISSION_GRANTED
                    ) {
                        requestStoragePermission()
                    } else {
                        val layout = findViewById<ConstraintLayout>(R.id.drawing_main_layout)
                        val bitmap = getBitMapFromView(layout)
                        CoroutineScope(IO).launch {
                            saveImage(bitmap)
                        }
                    }
                }
            }
        }
    }

    private fun showColorPickerDialog(){
        val dialog = AmbilWarnaDialog( this,drawingView.getColor(), object : AmbilWarnaDialog.OnAmbilWarnaListener{
            override fun onCancel(dialog: AmbilWarnaDialog?) {
            }

            override fun onOk(dialog: AmbilWarnaDialog?, color: Int) {
                drawingView.changeColor(color)
            }
        })
        dialog.show()

    }

    private fun requestStoragePermission() {
        val permissionsToRequest = mutableListOf<String>()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(android.Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            permissionsToRequest.add(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        requestPermission.launch(permissionsToRequest.toTypedArray())
    }


    private fun showDialogRationale() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Storage Permission")
            .setMessage("Access to storage is required to open or save images.")
            .setPositiveButton(R.string.dialog_yes) { dialog , _ ->
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    requestPermission.launch(arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES,android.Manifest.permission.WRITE_EXTERNAL_STORAGE))
                } else {
                    requestPermission.launch(arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE,android.Manifest.permission.WRITE_EXTERNAL_STORAGE))
                }
                dialog.dismiss()
            }
            .setNegativeButton(R.string.dialog_no){ dialog ,_ ->
                dialog.dismiss()
            }
        builder.create().show()
    }

    private fun getBitMapFromView(view : View) : Bitmap{
        val bitmap = Bitmap.createBitmap(view.width,view.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        view.draw(canvas)
        return bitmap
    }

    private suspend fun saveImage(bitmap: Bitmap) {
        withContext(IO) {
            try {
                val filename = "ColorSplash_${System.currentTimeMillis()}.jpg"
                val fos = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    // For Android 10+
                    val contentValues = android.content.ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ColorSplash")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }

                    val resolver = contentResolver
                    val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    val outputStream = imageUri?.let { resolver.openOutputStream(it) }

                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    if (imageUri != null) {
                        resolver.update(imageUri, contentValues, null, null)
                    }

                    outputStream
                } else {
                    // For Android 9 and below
                    val root = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString()
                    val dir = File("$root/ColorSplash")
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, filename)
                    FileOutputStream(file)
                }

                fos?.use {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)
                }

                withContext(Main) {
                    Toast.makeText(this@MainActivity, "Image saved successfully!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Main) {
                    Toast.makeText(this@MainActivity, "Failed to save image: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}