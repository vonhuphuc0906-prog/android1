package com.example.doan1.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button // Hoặc ImageView nút xóa
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.doan1.R
import com.example.doan1.api.CartItem

class CartAdapter(
    private val cartList: List<CartItem>,
    private val onDeleteClick: (Int) -> Unit // Callback nhận vào cart_id khi bấm xóa
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgFood: ImageView = itemView.findViewById(R.id.imgFood)
        val tvFoodName: TextView = itemView.findViewById(R.id.tvFoodName)
        val tvQuantity: TextView = itemView.findViewById(R.id.tvQuantity)
        val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        val btnDelete: View = itemView.findViewById(R.id.btnDelete) // Nút xóa trên item_cart.xml
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val item = cartList[position]
        holder.tvFoodName.text = item.name
        holder.tvQuantity.text = "SL: ${item.quantity}"
        val totalItemPrice = item.price * item.quantity
        holder.tvPrice.text = "$totalItemPrice đ"

        if (!item.image.isNullOrEmpty()) {
            Glide.with(holder.itemView.context)
                .load(item.image)
                .placeholder(R.drawable.ic_launcher_foreground)
                .error(R.drawable.ic_launcher_foreground)
                .into(holder.imgFood)
        } else {
            holder.imgFood.setImageResource(R.drawable.ic_launcher_foreground)
        }

        // Bắt sự kiện bấm nút xóa item
        holder.btnDelete.setOnClickListener {
            onDeleteClick(item.cart_id)
        }
    }

    override fun getItemCount(): Int = cartList.size
}
