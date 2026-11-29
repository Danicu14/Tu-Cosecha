package com.danielcarpio.tucosecha.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.danielcarpio.tucosecha.R;
import com.danielcarpio.tucosecha.model.Usuario;
import com.google.android.material.chip.Chip;

import java.util.List;
import java.util.Map;

public class UsuarioSuscripcionAdapter extends RecyclerView.Adapter<UsuarioSuscripcionAdapter.UsuarioViewHolder> {

    private final List<Usuario> listaUsuarios;
    private final Map<String, Double> preciosPlanes;

    public UsuarioSuscripcionAdapter(List<Usuario> listaUsuarios, Map<String, Double> preciosPlanes) {
        this.listaUsuarios = listaUsuarios;
        this.preciosPlanes = preciosPlanes;
    }

    @NonNull
    @Override
    public UsuarioViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_usuario_suscripcion, parent, false);
        return new UsuarioViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UsuarioViewHolder holder, int position) {
        Usuario usuario = listaUsuarios.get(position);

        String nombre = usuario.getNombre() != null ? usuario.getNombre() : "";
        String apellidos = usuario.getApellidos() != null ? usuario.getApellidos() : "";
        String nombreCompleto = (nombre + " " + apellidos).trim();
        if (nombreCompleto.isEmpty()) nombreCompleto = "Usuario";

        holder.tvNombre.setText(nombreCompleto);
        holder.tvEmail.setText(usuario.getEmail() != null ? usuario.getEmail() : "");

        String plan = usuario.getPlan() != null ? usuario.getPlan() : "ninguno";
        String planCapitalizado = plan.substring(0, 1).toUpperCase() + plan.substring(1);
        holder.chipPlan.setText("Plan " + planCapitalizado);

        double precio = 0.0;
        if (preciosPlanes.containsKey(plan.toLowerCase())) {
            precio = preciosPlanes.get(plan.toLowerCase());
        } else {
            if (plan.equalsIgnoreCase("basico")) precio = 15.0;
            else if (plan.equalsIgnoreCase("familiar")) precio = 25.0;
            else if (plan.equalsIgnoreCase("premium")) precio = 40.0;
        }
        holder.tvPrecio.setText(String.format("%.2f € / mes", precio));

        // Initials
        String iniciales = "";
        if (!nombre.isEmpty()) iniciales += nombre.substring(0, 1).toUpperCase();
        if (!apellidos.isEmpty()) iniciales += apellidos.substring(0, 1).toUpperCase();
        if (iniciales.isEmpty()) iniciales = "TC";
        holder.tvInitials.setText(iniciales);
    }

    @Override
    public int getItemCount() {
        return listaUsuarios.size();
    }

    static class UsuarioViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvEmail, tvInitials, tvPrecio;
        Chip chipPlan;

        public UsuarioViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvUserNameSub);
            tvEmail = itemView.findViewById(R.id.tvUserEmailSub);
            tvInitials = itemView.findViewById(R.id.tvUserInitialsSub);
            chipPlan = itemView.findViewById(R.id.chipPlanSub);
            tvPrecio = itemView.findViewById(R.id.tvPrecioPlanSub);
        }
    }
}
