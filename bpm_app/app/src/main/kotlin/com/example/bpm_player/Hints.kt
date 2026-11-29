package com.example.bpm_player

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources

/** Balão de informação (DESIGN_SYSTEM 4.15): abaixo da âncora, fecha ao tocar fora. */
fun showInfo(anchor: View, text: CharSequence) {
    val context = anchor.context
    val dp = context.resources.displayMetrics.density
    val view = TextView(context).apply {
        this.text = text
        setTextColor(context.getColor(R.color.text_primary))
        textSize = 13f
        setPadding((12 * dp).toInt(), (12 * dp).toInt(), (12 * dp).toInt(), (12 * dp).toInt())
        background = AppCompatResources.getDrawable(context, R.drawable.bg_info_balloon)
    }
    // Largura fixa: com WRAP_CONTENT o Gravity.END não sabe a largura e cola o balão na borda da tela
    val width = (280 * dp).toInt()
    PopupWindow(view, width, ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
        isOutsideTouchable = true
        // Centrado no botão, mas a 16dp das bordas da tela
        val loc = IntArray(2).also { anchor.getLocationOnScreen(it) }
        val margin = (16 * dp).toInt()
        val x = (loc[0] + anchor.width / 2 - width / 2).coerceIn(margin, context.resources.displayMetrics.widthPixels - width - margin)
        // Abaixo do botão; se não couber (botões no rodapé), acima dele
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
        val below = loc[1] + anchor.height
        val y = if (below + view.measuredHeight + margin > context.resources.displayMetrics.heightPixels) loc[1] - view.measuredHeight else below
        showAtLocation(anchor, Gravity.NO_GRAVITY, x, y)
    }
}

/**
 * Toque longo em todo botão de [root] mostra no balão o que ele faz (contentDescription, ou o texto).
 * Chame antes de definir toques longos próprios: eles sobrescrevem este.
 */
fun addHints(root: View) {
    if (root is ViewGroup) for (i in 0 until root.childCount) addHints(root.getChildAt(i))
    // TextView com contentDescription também é botão aqui (ex.: "Ordenar lista")
    if (root !is Button && root !is ImageButton && !(root is TextView && root.contentDescription != null)) return
    root.setOnLongClickListener { v ->
        val hint = v.contentDescription ?: (v as? TextView)?.text
        if (hint.isNullOrBlank()) return@setOnLongClickListener false
        showInfo(v, hint)
        true
    }
}
