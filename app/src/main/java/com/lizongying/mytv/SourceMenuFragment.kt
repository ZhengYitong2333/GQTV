package com.lizongying.mytv

import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import com.lizongying.mytv.databinding.SourceMenuBinding
import com.lizongying.mytv.databinding.SourceMenuRowBinding
import java.util.Locale
import kotlin.math.roundToInt

class SourceMenuFragment : DialogFragment() {
    private var binding: SourceMenuBinding? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setStyle(STYLE_NO_TITLE, 0)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        val ui = SourceMenuBinding.inflate(inflater, container, false)
        binding = ui
        val player = (requireActivity() as MainActivity).playbackSettings()
        val choices = player.sourceChoices()
            .sortedByDescending { it.index }
        ui.details.text = getString(R.string.source_menu_details, choices.size)
        ui.details.isVisible = choices.isNotEmpty()
        if (choices.isEmpty()) {
            val empty = inflater.inflate(R.layout.resolution_choice, ui.options, false) as Button
            empty.text = getString(R.string.source_switch_failed)
            empty.setOnClickListener { dismiss() }
            ui.options.addView(empty)
            return ui.root
        }
        choices.forEach { choice ->
            val row = SourceMenuRowBinding.inflate(inflater, ui.options, false)
            val duration = choice.frameMs?.let { String.format(Locale.ROOT, "%.2fs", it / 1000.0) }
                ?: getString(R.string.source_unmeasured)
            row.source.text = getString(R.string.source_menu_number, choice.index + 1)
            row.address.text = sourceName(choice.url)
            row.frame.text = duration
            row.root.setOnClickListener {
                player.switchSourceTo(choice.index)
                dismiss()
            }
            ui.options.addView(row.root)
        }
        return ui.root
    }

    private fun sourceName(url: String): String {
        val withoutScheme = url.substringAfter("://", url)
        val host = withoutScheme.substringBefore('/').substringBefore('?')
        val path = withoutScheme.substringAfter('/', "").substringBefore('?')
        val tail = path.substringAfterLast('/').takeIf { it.isNotBlank() }
        return if (tail == null) host else "$host/$tail"
    }

    override fun onStart() {
        super.onStart()
        styleSettingsWindow()
        val metrics = resources.displayMetrics
        val width = (metrics.widthPixels * .42f).roundToInt()
            .coerceAtLeast((520 * metrics.density).roundToInt())
            .coerceAtMost((metrics.widthPixels * .72f).toInt())
        requireDialog().window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        val options = requireView().findViewById<ViewGroup>(R.id.options)
        options.getChildAt(0)?.requestFocus()
        requireDialog().setOnKeyListener { _, code, event ->
            if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_ESCAPE || code == KeyEvent.KEYCODE_MENU) {
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) dismiss()
                true
            } else false
        }
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    companion object { const val TAG = "SourceMenuFragment" }
}
