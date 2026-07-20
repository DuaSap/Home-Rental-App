package com.example.fyp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TenantAdapter(
    private var tenantList: List<Tenant> = emptyList(),
    private val onKickClick: ((Tenant) -> Unit)? = null
) : RecyclerView.Adapter<TenantAdapter.TenantViewHolder>() {

    class TenantViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tvTenantName)
        val tvEmail: TextView = itemView.findViewById(R.id.tvTenantEmail)
        val btnKick: Button = itemView.findViewById(R.id.btnKick)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TenantViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tenant, parent, false)
        return TenantViewHolder(view)
    }

    override fun onBindViewHolder(holder: TenantViewHolder, position: Int) {
        val tenant = tenantList[position]

        holder.tvName.text = tenant.name
        holder.tvEmail.text = tenant.email


        holder.btnKick.setOnClickListener {
            onKickClick?.invoke(tenant)
        }
    }

    override fun getItemCount(): Int = tenantList.size

    fun updateList(newList: List<Tenant>) {
        tenantList = newList
        notifyDataSetChanged()
    }
}