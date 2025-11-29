package com.example.mapariesgosyanahuara;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class ReporteAdapter extends RecyclerView.Adapter<ReporteAdapter.ViewHolder> {

    private List<Reporte> listaReportes;
    private Context context;

    public ReporteAdapter(List<Reporte> listaReportes, Context context) {
        this.listaReportes = listaReportes;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_reporte, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Reporte reporte = listaReportes.get(position);
        holder.tvTipo.setText(reporte.getTipo());
        holder.tvSeveridad.setText("Severidad: " + reporte.getSeveridad());
        holder.tvDescripcion.setText(reporte.getDescripcion());

        // Mostrar latitud y longitud como "dirección" simplificada
        String direccion = "Ubicación: " + reporte.getLatitud() + ", " + reporte.getLongitud();
        holder.tvDireccion.setText(direccion);

        if (reporte.getFotoUrl() != null && !reporte.getFotoUrl().isEmpty()) {
            Glide.with(context)
                    .load(reporte.getFotoUrl())
                    .placeholder(R.drawable.placeholder_image)
                    .into(holder.imgReporte);
        } else {
            holder.imgReporte.setImageResource(R.drawable.placeholder_image);
        }
    }

    @Override
    public int getItemCount() {
        return listaReportes.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgReporte;
        TextView tvTipo, tvDireccion, tvSeveridad, tvDescripcion;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgReporte = itemView.findViewById(R.id.imgReporte);
            tvTipo = itemView.findViewById(R.id.tvTipo);
            tvDireccion = itemView.findViewById(R.id.tvDireccion);
            tvSeveridad = itemView.findViewById(R.id.tvSeveridad);
            tvDescripcion = itemView.findViewById(R.id.tvDescripcion);
        }
    }
}

