package ua.turskyi.travelling.utils.extensions

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.view.View
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.fragment.app.Fragment
import com.facebook.share.model.ShareHashtag
import com.facebook.share.model.ShareMediaContent
import com.facebook.share.model.SharePhoto
import com.facebook.share.widget.ShareDialog
import com.google.android.material.snackbar.Snackbar
import ua.turskyi.travelling.BuildConfig.APPLICATION_ID
import ua.turskyi.travelling.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun View.setDynamicVisibility(visibility: Boolean) = if (visibility) {
    this.animate().alpha(1.0f).duration = 2000
} else {
    this.animate().alpha(0.0f).duration = 200
}

fun View.convertViewToBitmap(): Bitmap {
    val bitmap: Bitmap = createBitmap(this.width, this.height)
    val canvas = Canvas(bitmap)
    this.draw(canvas)
    return bitmap
}

fun View.getScreenShot(): Bitmap = Bitmap.createBitmap(convertViewToBitmap())

/**
 * Show a snackbar with [messageRes]
 */
fun View.showShortMsg(@StringRes messageRes: Int, duration: Int = Snackbar.LENGTH_SHORT) {
    val mSnackbar: Snackbar = Snackbar.make(this, messageRes, duration)
    mSnackbar.config(this.context)
    mSnackbar.show()
}

fun View.showSnackBar(@StringRes msgString: Int): Unit = showShortMsg(msgString)

inline fun View.longSnackWithAction(
    message: String,
    length: Int = Snackbar.LENGTH_LONG,
    function: Snackbar.() -> Unit
) {
    val snack = Snackbar.make(this, message, length)
    snack.config(this.context)
    val snackView = snack.view
    val snackTextView =
        snackView.findViewById<TextView>(R.id.snackbar_text)
    snackTextView?.setTextColor(Color.RED)
    snack.function()
    snack.show()
}

inline fun View.showSnackWithAction(
    message: String,
    length: Int = Snackbar.LENGTH_LONG,
    function: Snackbar.() -> Unit
): Unit = longSnackWithAction(message, length, function)

fun View.toast(@StringRes msgResId: Int) = context.toast(context.getString(msgResId))

fun View.getShareBannerBitmap(): Bitmap {
    val originalBitmap = BitmapFactory.decodeResource(
        resources,
        R.drawable.img_traveler_feature_graphic_1024x500
    ) ?: return getScreenShot()

    val bitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(bitmap)

    val countText = (this as? ua.turskyi.travelling.widgets.multilinecollapsingtoolbar.CollapsingToolbarLayoutExtension)?.title?.toString()
        ?: context.getString(R.string.app_name)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2C221E")
        textSize = 38f
        typeface = Typeface.create("casual", Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    val textBounds = Rect()
    textPaint.getTextBounds(countText, 0, countText.length, textBounds)
    val textWidth = textPaint.measureText(countText)
    val textHeight = textBounds.height().toFloat()

    val paddingHorizontal = 40f
    val paddingVertical = 20f

    val badgeWidth = textWidth + (paddingHorizontal * 2f)
    val badgeHeight = textHeight + (paddingVertical * 2f)

    val centerX = bitmap.width / 2f
    val topY = 28f

    val rectLeft = centerX - (badgeWidth / 2f)
    val rectTop = topY
    val rectRight = centerX + (badgeWidth / 2f)
    val rectBottom = topY + badgeHeight

    // Card shadow
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33000000")
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(RectF(rectLeft, rectTop + 4f, rectRight, rectBottom + 4f), 20f, 20f, shadowPaint)

    // Cream paper background card
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F8F4EE")
        style = Paint.Style.FILL
    }
    val cardRect = RectF(rectLeft, rectTop, rectRight, rectBottom)
    canvas.drawRoundRect(cardRect, 20f, 20f, bgPaint)

    // Card border
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D4C7B8")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    canvas.drawRoundRect(cardRect, 20f, 20f, strokePaint)

    // Text centered in card
    val textY = rectTop + paddingVertical + textHeight - (textBounds.bottom.toFloat() / 2f)
    canvas.drawText(countText, centerX, textY, textPaint)

    return bitmap
}

fun View.shareImageViaChooser() {
    val fileName: String = resources.getString(
        R.string.picture_file_name,
        SimpleDateFormat(context.getString(R.string.day_month_year), Locale.ENGLISH).format(Date())
    )
    val bitmap: Bitmap = getShareBannerBitmap()
    val file: File = bitmap.convertBitmapToFile(context, fileName)
    val uri: Uri =
        FileProvider.getUriForFile(
            context, resources.getString(R.string.authority_name, context.packageName.toString()),
            file
        )


    val intentImage = Intent()
    intentImage.action = Intent.ACTION_SEND
    intentImage.type = resources.getString(R.string.image_type)
    intentImage.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    intentImage.putExtra(Intent.EXTRA_SUBJECT, R.string.app_name)
    intentImage.putExtra(
        Intent.EXTRA_TEXT,
        resources.getString(R.string.share_massage, APPLICATION_ID)
    )
    intentImage.putExtra(Intent.EXTRA_STREAM, uri)
    try {
        context.startActivity(
            Intent.createChooser(
                intentImage,
                context.getString(R.string.share_title)
            )
        )
    } catch (exception: ActivityNotFoundException) {
        exception.printStackTrace()
        toast(R.string.msg_no_app_installed)
    }
}


fun View.shareViaFacebook(fragment: Fragment) {
    val webAddress =
        ShareHashtag.Builder()
            .setHashtag(resources.getString(R.string.share_massage, APPLICATION_ID))
            .build()
    val bitmap: Bitmap = getShareBannerBitmap()
    val sharePhoto: SharePhoto = SharePhoto.Builder().setBitmap(bitmap).setCaption(
        resources.getString(
            R.string.picture_name, SimpleDateFormat(
                context.getString(R.string.day_month_year),
                Locale.ENGLISH
            ).format(Date())
        )
    )
        .build()
    val mediaContent: ShareMediaContent = ShareMediaContent.Builder()
        .addMedium(sharePhoto)
        .setShareHashtag(webAddress)
        .build()
    ShareDialog.show(fragment, mediaContent)
}

