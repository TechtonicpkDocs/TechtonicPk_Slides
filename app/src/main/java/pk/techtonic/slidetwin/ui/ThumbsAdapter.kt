package pk.techtonic.slidetwin.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView
import pk.techtonic.slidetwin.databinding.ItemThumbBinding
import pk.techtonic.slidetwin.model.Deck

/**
 * Horizontal slide thumbnails — mirrors the #thumbs strip in v1.4.
 * Each thumb renders the real slide at small scale (no auto-fit,
 * overflow clips — same as the HTML thumbnails).
 */
class ThumbsAdapter(
    private var deck: Deck,
    private var selected: Int,
    private val onSelect: (Int) -> Unit
) : RecyclerView.Adapter<ThumbsAdapter.Holder>() {

    class Holder(val binding: ItemThumbBinding) : RecyclerView.ViewHolder(binding.root)

    fun update(deck: Deck, selected: Int) {
        this.deck = deck
        this.selected = selected
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemThumbBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val slide = deck.slides[position]
        val stage = holder.binding.thumbStage
        stage.removeAllViews()
        SlideRenderer.render(
            holder.itemView.context, stage, deck, slide,
            position, deck.slides.size,
            widthDp = 112f, sizeScale = 0.32f, fitScale = 1f
        )
        holder.binding.thumbNum.text = (position + 1).toString()
        val border = holder.binding.thumbFrame
        border.setBackgroundColor(
            if (position == selected) deck.theme.goldColor else Color.TRANSPARENT
        )
        holder.itemView.setOnClickListener { onSelect(position) }
    }

    override fun getItemCount(): Int = deck.slides.size
}
