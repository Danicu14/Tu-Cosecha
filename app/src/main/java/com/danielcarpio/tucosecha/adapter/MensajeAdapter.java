package com.danielcarpio.tucosecha.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.danielcarpio.tucosecha.R;
import com.danielcarpio.tucosecha.model.Mensaje;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class MensajeAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_ENVIADO = 1;
    private static final int VIEW_TYPE_RECIBIDO = 2;

    private final List<Mensaje> listaMensajes;
    private final String currentUserId;
    private final SimpleDateFormat formatoFecha = new SimpleDateFormat("HH:mm", Locale.getDefault());

    public MensajeAdapter(List<Mensaje> listaMensajes, String currentUserId) {
        this.listaMensajes = listaMensajes;
        this.currentUserId = currentUserId;
    }

    @Override
    public int getItemViewType(int position) {
        Mensaje mensaje = listaMensajes.get(position);
        if (mensaje.getRemitenteId() != null && mensaje.getRemitenteId().equals(currentUserId)) {
            return VIEW_TYPE_ENVIADO;
        } else {
            return VIEW_TYPE_RECIBIDO;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_ENVIADO) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mensaje_enviado, parent, false);
            return new EnviadoViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mensaje_recibido, parent, false);
            return new RecibidoViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Mensaje mensaje = listaMensajes.get(position);
        String fechaStr = "";
        if (mensaje.getFecha() != null) {
            fechaStr = formatoFecha.format(mensaje.getFecha().toDate());
        }

        if (holder instanceof EnviadoViewHolder) {
            EnviadoViewHolder evh = (EnviadoViewHolder) holder;
            evh.tvTexto.setText(mensaje.getTexto());
            evh.tvFecha.setText(fechaStr);
        } else if (holder instanceof RecibidoViewHolder) {
            RecibidoViewHolder rvh = (RecibidoViewHolder) holder;
            rvh.tvTexto.setText(mensaje.getTexto());
            rvh.tvRemitente.setText(mensaje.getRemitenteNombre() != null ? mensaje.getRemitenteNombre() : "Hortelano");
            rvh.tvFecha.setText(fechaStr);
        }
    }

    @Override
    public int getItemCount() {
        return listaMensajes.size();
    }

    static class EnviadoViewHolder extends RecyclerView.ViewHolder {
        TextView tvTexto, tvFecha;
        public EnviadoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTexto = itemView.findViewById(R.id.tvTextoMensaje);
            tvFecha = itemView.findViewById(R.id.tvFechaMensaje);
        }
    }

    static class RecibidoViewHolder extends RecyclerView.ViewHolder {
        TextView tvTexto, tvRemitente, tvFecha;
        public RecibidoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTexto = itemView.findViewById(R.id.tvTextoMensaje);
            tvRemitente = itemView.findViewById(R.id.tvRemitenteMensaje);
            tvFecha = itemView.findViewById(R.id.tvFechaMensaje);
        }
    }
}
