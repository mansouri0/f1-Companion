package isetb.tp4.f1companion

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

class StandingAdapter(
    private var items: List<Standing>,
    private val onLongClick: (Standing) -> Unit
) : RecyclerView.Adapter<StandingAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardBadge: MaterialCardView = view.findViewById(R.id.cardBadge)
        val tvPosition: TextView = view.findViewById(R.id.tvPosition)
        val tvDriver: TextView = view.findViewById(R.id.tvDriver)
        val tvTeam: TextView = view.findViewById(R.id.tvTeam)
        val tvFavorite: TextView = view.findViewById(R.id.tvFavorite)
        val tvPoints: TextView = view.findViewById(R.id.tvPoints)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.standing_item, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvPosition.text = item.position.toString()
        holder.tvDriver.text = item.driver
        holder.tvTeam.text = item.team
        holder.tvPoints.text = item.points.toString().removeSuffix(".0")
        holder.tvFavorite.visibility = if (item.favorite) View.VISIBLE else View.INVISIBLE

        val badgeColor = when (item.position) {
            1 -> R.color.podium_gold
            2 -> R.color.podium_silver
            3 -> R.color.podium_bronze
            else -> R.color.badge_default
        }
        holder.cardBadge.setCardBackgroundColor(
            ContextCompat.getColor(holder.itemView.context, badgeColor)
        )

        holder.itemView.setOnLongClickListener {
            onLongClick(item)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<Standing>) {
        items = newItems
        notifyDataSetChanged()
    }
}