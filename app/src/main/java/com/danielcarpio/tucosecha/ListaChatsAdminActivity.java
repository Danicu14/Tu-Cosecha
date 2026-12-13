package com.danielcarpio.tucosecha;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.danielcarpio.tucosecha.adapter.ChatAdminAdapter;
import com.danielcarpio.tucosecha.model.ChatResumen;
import com.danielcarpio.tucosecha.util.Mensajes;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ListaChatsAdminActivity extends AppCompatActivity {

    private RecyclerView rvChats;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    private FirebaseFirestore db;
    private List<ChatResumen> listaChats;
    private ChatAdminAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_chats_admin);

        db = FirebaseFirestore.getInstance();

        MaterialToolbar toolbar = findViewById(R.id.toolbarListaChats);
        toolbar.setNavigationOnClickListener(v -> finish());

        rvChats = findViewById(R.id.rvListaChats);
        progressBar = findViewById(R.id.progressChatsLoading);
        tvEmpty = findViewById(R.id.tvChatsEmpty);

        rvChats.setLayoutManager(new LinearLayoutManager(this));
        listaChats = new ArrayList<>();
        adapter = new ChatAdminAdapter(listaChats, new ChatAdminAdapter.OnChatClickListener() {
            @Override
            public void onChatClick(ChatResumen chat) {
                Intent intent = new Intent(ListaChatsAdminActivity.this, ChatActivity.class);
                intent.putExtra("chat_user_uid", chat.getUserId());
                intent.putExtra("chat_user_name", chat.getUserName());
                startActivity(intent);
            }

            @Override
            public void onChatDelete(ChatResumen chat) {
                new MaterialAlertDialogBuilder(ListaChatsAdminActivity.this)
                        .setTitle("Eliminar chat")
                        .setMessage("¿Estás seguro de que deseas eliminar este chat con " + chat.getUserName() + "?")
                        .setPositiveButton("Eliminar", (dialog, which) -> {
                            db.collection("chats").document(chat.getUserId()).delete()
                                    .addOnSuccessListener(aVoid -> Mensajes.mostrarExito(rvChats, "Chat eliminado"))
                                    .addOnFailureListener(e -> Mensajes.mostrarError(rvChats, "Error al eliminar: " + e.getMessage()));
                        })
                        .setNegativeButton("Cancelar", null)
                        .show();
            }
        });
        rvChats.setAdapter(adapter);

        cargarChatsEnTiempoReal();
    }

    private void cargarChatsEnTiempoReal() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        rvChats.setVisibility(View.GONE);

        db.collection("chats")
                .orderBy("lastUpdated", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (isFinishing() || isDestroyed()) return;

                    progressBar.setVisibility(View.GONE);
                    if (error != null) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        tvEmpty.setText("Error al cargar los chats");
                        return;
                    }

                    if (value != null) {
                        List<ChatResumen> tempChats = new ArrayList<>();
                        for (QueryDocumentSnapshot doc : value) {
                            ChatResumen chat = doc.toObject(ChatResumen.class);
                            if (chat.getUserId() == null || chat.getUserId().isEmpty()) {
                                chat.setUserId(doc.getId());
                            }
                            tempChats.add(chat);
                        }

                        if (tempChats.isEmpty()) {
                            listaChats.clear();
                            adapter.notifyDataSetChanged();
                            tvEmpty.setVisibility(View.VISIBLE);
                            rvChats.setVisibility(View.GONE);
                        } else {
                            List<ChatResumen> resultList = new ArrayList<>();
                            final int totalChats = tempChats.size();
                            final int[] loadedCount = {0};

                            for (ChatResumen chat : tempChats) {
                                db.collection("usuarios").document(chat.getUserId()).get()
                                        .addOnSuccessListener(userDoc -> {
                                            if (isFinishing() || isDestroyed()) return;
                                            if (userDoc.exists()) {
                                                String nombre = userDoc.getString("nombre");
                                                String apellidos = userDoc.getString("apellidos");
                                                if (nombre != null && !nombre.isEmpty()) {
                                                    String fullName = nombre + (apellidos != null ? " " + apellidos : "");
                                                    chat.setUserName(fullName);
                                                }
                                            }
                                            resultList.add(chat);
                                            loadedCount[0]++;
                                            if (loadedCount[0] == totalChats) {
                                                resultList.sort((c1, c2) -> {
                                                    if (c1.getLastUpdated() == null && c2.getLastUpdated() == null) return 0;
                                                    if (c1.getLastUpdated() == null) return 1;
                                                    if (c2.getLastUpdated() == null) return -1;
                                                    return c2.getLastUpdated().compareTo(c1.getLastUpdated());
                                                });
                                                listaChats.clear();
                                                listaChats.addAll(resultList);
                                                adapter.notifyDataSetChanged();
                                                tvEmpty.setVisibility(View.GONE);
                                                rvChats.setVisibility(View.VISIBLE);
                                            }
                                        })
                                        .addOnFailureListener(e -> {
                                            if (isFinishing() || isDestroyed()) return;
                                            resultList.add(chat);
                                            loadedCount[0]++;
                                            if (loadedCount[0] == totalChats) {
                                                listaChats.clear();
                                                listaChats.addAll(resultList);
                                                adapter.notifyDataSetChanged();
                                                tvEmpty.setVisibility(View.GONE);
                                                rvChats.setVisibility(View.VISIBLE);
                                            }
                                        });
                            }
                        }
                    }
                });
    }
}
