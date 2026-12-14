package com.example.doan1.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.doan1.R
import com.example.doan1.activity.FavoriteManager
import com.example.doan1.model.Food
import java.util.Locale

class FoodAdapter(
    private val foodList: List<Food>,
    private val userId: Int = 1,
    // Gọi khi bấm tim: (món, đang là yêu thích hay không)
    private val onFavoriteChanged: ((Food, Boolean) -> Unit)? = null,
    private val onOrderClick: (Food, Int) -> Unit
) : RecyclerView.Adapter<FoodAdapter.FoodViewHolder>() {

    class FoodViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgFood: ImageView = itemView.findViewById(R.id.imgFood)
        val tvFoodName: TextView = itemView.findViewById(R.id.tvFoodName)
        val tvFoodPrice: TextView = itemView.findViewById(R.id.tvFoodPrice)
        val edtQuantity: EditText = itemView.findViewById(R.id.edtQuantity)
        val btnOrder: Button = itemView.findViewById(R.id.btnOrder)
        val btnFavorite: ImageButton = itemView.findViewById(R.id.btnFavorite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FoodViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_food, parent, false)
        return FoodViewHolder(view)
    }

    override fun onBindViewHolder(holder: FoodViewHolder, position: Int) {
        val food = foodList[position]
        val context = holder.itemView.context

        holder.tvFoodName.text = food.name
        holder.tvFoodPrice.text = String.format(Locale.getDefault(), "%,.0f đ", food.price)

        Glide.with(context)
            .load(food.image)
            .placeholder(R.drawable.ic_launcher_foreground)
            .error(R.drawable.ic_launcher_foreground)
            .into(holder.imgFood)

        // Trạng thái tim: đỏ nếu đã yêu thích
        fun renderHeart(isFav: Boolean) {
            holder.btnFavorite.setImageResource(
                if (isFav) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline
            )
        }
        renderHeart(FavoriteManager.isFavorite(context, userId, food.id))

        holder.btnFavorite.setOnClickListener {
            val nowFav = FavoriteManager.toggle(context, userId, food.id)
            renderHeart(nowFav)
            onFavoriteChanged?.invoke(food, nowFav)
        }

        holder.btnOrder.setOnClickListener {
            val quantityStr = holder.edtQuantity.text.toString().trim()
            val quantity = quantityStr.toIntOrNull() ?: 1

            if (quantity <= 0) {
                Toast.makeText(context, "Số lượng phải lớn hơn 0", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            onOrderClick(food, quantity)
        }
    }

    override fun getItemCount(): Int = foodList.size
}
