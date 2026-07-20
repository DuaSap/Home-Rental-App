package com.example.fyp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import androidx.recyclerview.widget.RecyclerView

class TenantFormAdapter(
    private val list: List<TenantForm>,
    private val onSave: (TenantForm) -> Unit,
    private val onDelete: (TenantForm) -> Unit
) : RecyclerView.Adapter<TenantFormAdapter.VH>() {

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.tvName)
        val room: TextView = v.findViewById(R.id.tvRoom)
        val cccd: TextView = v.findViewById(R.id.tvCccd)
        val btnSave: MaterialButton = v.findViewById(R.id.btnSave)
        val btnDelete: MaterialButton = v.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tenant_form, parent, false)
        return VH(v)
    }

    override fun getItemCount() = list.size

    override fun onBindViewHolder(holder: VH, position: Int) {

        val item = list[position]

        holder.name.text = item.name
        holder.room.text = "Room: ${item.roomName}"
        holder.cccd.text = "CCCD: ${item.cccd}"

        holder.btnSave.setOnClickListener {
            onSave(item)
        }

        holder.btnDelete.setOnClickListener {
            onDelete(item)
        }
    }
}