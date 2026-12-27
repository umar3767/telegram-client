package org.thunderdog.challegram

import android.app.Instrumentation
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import java.util.Locale

/** Inspect the installed resources and measure empty forms only, never user input. */
object BrandChecks {
  @JvmStatic fun checkAll(test: Instrumentation) {
    val context = test.targetContext
    val info = context.applicationInfo
    check(info.loadLabel(context.packageManager).toString() == "Unofficial Telegram Z")
    check(info.icon == R.mipmap.app_launcher || info.icon == R.mipmap.app_launcher_round)
    for (id in intArrayOf(R.mipmap.app_launcher, R.mipmap.app_launcher_round)) {
      val icon = context.getDrawable(id) as AdaptiveIconDrawable
      val bg = render(requireNotNull(icon.background))
      check(Color.red(bg.getPixel(54, 8)) > Color.red(bg.getPixel(54, 99)) + 30)
      for (layer in listOf(icon.foreground, icon.monochrome)) {
        val mark = render(requireNotNull(layer))
        check(Color.alpha(mark.getPixel(54, 50)) > 240)
        check(Color.alpha(mark.getPixel(5, 5)) == 0)
        for (y in 0 until 108) for (x in 0 until 108) {
          if (Color.alpha(mark.getPixel(x, y)) > 128)
            check((x - 54) * (x - 54) + (y - 54) * (y - 54) <= 33 * 33)
        }
      }
    }
    var failure: Throwable? = null
    test.runOnMainSync {
      failure = runCatching {
        for (language in listOf("en", "ru", "ar")) checkForm(context, language)
      }.exceptionOrNull()
    }
    failure?.let { throw it }
  }

  private fun render(drawable: Drawable): Bitmap {
    val image = Bitmap.createBitmap(108, 108, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, 108, 108)
    drawable.draw(Canvas(image))
    return image
  }

  private fun checkForm(context: Context, language: String) {
    val config = Configuration(context.resources.configuration).apply {
      setLocale(Locale.forLanguageTag(language))
      fontScale = 1.30f
    }
    val themed = ContextThemeWrapper(context.createConfigurationContext(config), R.style.OrvioSetup)
    val view = LayoutInflater.from(themed).inflate(R.layout.api_setup, null)
    view.layoutDirection = config.layoutDirection
    val density = themed.resources.displayMetrics.density
    val w = (320 * density).toInt()
    val h = (640 * density).toInt()
    view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    view.layout(0, 0, w, h)
    if (language == "ar") check(view.layoutDirection == View.LAYOUT_DIRECTION_RTL)
    if (language == "ru") check(themed.getString(R.string.space_title) == "Приватные чаты")
    if (language == "en") check(themed.getString(R.string.space_title) == "Private chats")
    var bottom = 0
    for (id in intArrayOf(R.id.api_id, R.id.api_hash, R.id.api_save)) {
      val field = view.findViewById<TextView>(id)
      check(field.top >= bottom && field.height >= 48 * density && field.width > 0)
      check(field.left >= 0 && field.right <= w)
      bottom = field.bottom
    }
  }
}
