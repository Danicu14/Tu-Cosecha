package com.danielcarpio.tucosecha.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.danielcarpio.tucosecha.R;
import com.danielcarpio.tucosecha.model.ChatResumen;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ChatAdminAdapter extends RecyclerView.Adapter<ChatAdminAdapter.ChatViewHolder> {

    public interface OnChatClickListener {
        void onChatClick(ChatResumen chat);
        void onChatDelete(ChatResumen chat);
    }

    private final List<ChatResumen> listaChats;
    private final OnChatClickListener listener;
    private final SimpleDateFormat formatoFecha = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());

    public ChatAdminAdapter(List<ChatResumen> listaChats, OnChatClickListener listener) {
        this.listaChats = listaChats;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_admin, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatResumen chat = listaChats.get(position);

        String nombre = chat.getUserName() != null ? chat.getUserName() : "Usuario";
        holder.tvUserName.setText(nombre);
        holder.tvLastMessage.setText(chat.getLastMessage() != null ? chat.getLastMessage() : "");

        // Unread red dot
        if (chat.isUnreadAdmin()) {
            holder.viewUnreadDot.setVisibility(View.VISIBLE);
        } else {
            holder.viewUnreadDot.setVisibility(View.GONE);
        }

        String iniciales = "U";
        if (!nombre.trim().isEmpty()) {
            String[] partes = nombre.trim().split("\\s+");
            if (partes.length >= 2) {
                iniciales = ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase();
            } else if (!partes[0].isEmpty()) {
                iniciales = partes[0].substring(0, Math.min(2, partes[0].length())).toUpperCase();
            }
        }
        holder.tvInitials.setText(iniciales);

        if (chat.getLastUpdated() != null) {
            holder.tvTime.setText(formatoFecha.format(chat.getLastUpdated().toDate()));
        } else {
            holder.tvTime.setText("");
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onChatClick(chat);
        });

        holder.btnDeleteChat.setOnClickListener(v -> {
            if (listener != null) listener.onChatDelete(chat);
        });
    }

    @Override
    public int getItemCount() {
        return listaChats.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        TextView tvUserName, tvLastMessage, tvTime, tvInitials;
        View viewUnreadDot;
        MaterialButton btnDeleteChat;

        public ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUserName = itemView.findViewById(R.id.tvUserNameChat);
            tvLastMessage = itemView.findViewById(R.id.tvLastMessage);
            tvTime = itemView.findViewById(R.id.tvChatTime);
            tvInitials = itemView.findViewById(R.id.tvUserChatInitials);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
            btnDeleteChat = itemView.findViewById(R.id.btnDeleteChat);
        }
    }
}
