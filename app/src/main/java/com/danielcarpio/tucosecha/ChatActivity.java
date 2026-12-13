package com.danielcarpio.tucosecha;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.danielcarpio.tucosecha.adapter.MensajeAdapter;
import com.danielcarpio.tucosecha.model.Mensaje;
import com.danielcarpio.tucosecha.util.Mensajes;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView rvMensajes;
    private TextInputEditText etMensaje;
    private MaterialButton btnEnviar;
    private MaterialToolbar toolbar;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private List<Mensaje> listaMensajes;
    private MensajeAdapter adapter;
    private String chatUserId;
    private String chatUserName;
    private String currentUserId;
    private String currentUserName = "Usuario";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }
        currentUserId = currentUser.getUid();

        chatUserId = getIntent().getStringExtra("chat_user_uid");
        chatUserName = getIntent().getStringExtra("chat_user_name");

        if (chatUserId == null || chatUserId.isEmpty()) {
            chatUserId = currentUserId;
            chatUserName = "Soporte Tu Cosecha";
        } else {
            // El admin ha abierto este chat, marcar como leído
            db.collection("chats").document(chatUserId).update("unreadAdmin", false);
        }

        toolbar = findViewById(R.id.toolbarChat);
        toolbar.setNavigationOnClickListener(v -> finish());
        if (chatUserName != null && !chatUserName.isEmpty()) {
            toolbar.setTitle(chatUserName);
        }

        rvMensajes = findViewById(R.id.rvMensajes);
        etMensaje = findViewById(R.id.etMensaje);
        btnEnviar = findViewById(R.id.btnEnviarMensaje);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvMensajes.setLayoutManager(layoutManager);

        listaMensajes = new ArrayList<>();
        adapter = new MensajeAdapter(listaMensajes, currentUserId);
        rvMensajes.setAdapter(adapter);

        obtenerNombreRemitenteYcargarMensajes();

        btnEnviar.setOnClickListener(v -> enviarMensaje());
    }

    private void obtenerNombreRemitenteYcargarMensajes() {
        db.collection("usuarios").document(currentUserId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String nombre = documentSnapshot.getString("nombre");
                        String apellidos = documentSnapshot.getString("apellidos");
                        if (nombre != null) {
                            currentUserName = nombre + (apellidos != null ? " " + apellidos : "");
                        }
                    }

                    if (chatUserId != null && !chatUserId.equals(currentUserId)) {
                        db.collection("usuarios").document(chatUserId).get()
                                .addOnSuccessListener(userDoc -> {
                                    if (userDoc.exists()) {
                                        String uNombre = userDoc.getString("nombre");
                                        String uApellidos = userDoc.getString("apellidos");
                                        if (uNombre != null) {
                                            chatUserName = uNombre + (uApellidos != null ? " " + uApellidos : "");
                                            if (toolbar != null) toolbar.setTitle(chatUserName);
                                        }
                                    }
                                    cargarMensajesEnTiempoReal();
                                })
                                .addOnFailureListener(e -> cargarMensajesEnTiempoReal());
                    } else {
                        // Si es el usuario normal escribiendo, asegurarse de que su chatMeta tenga su nombre real
                        Map<String, Object> initialMeta = new HashMap<>();
                        initialMeta.put("userId", currentUserId);
                        initialMeta.put("userName", currentUserName);
                        db.collection("chats").document(currentUserId).set(initialMeta, SetOptions.merge());
                        cargarMensajesEnTiempoReal();
                    }
                })
                .addOnFailureListener(e -> cargarMensajesEnTiempoReal());
    }

    private void cargarMensajesEnTiempoReal() {
        db.collection("chats").document(chatUserId).collection("mensajes")
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e("CHAT_ERROR", "Error al cargar mensajes: " + error.getMessage(), error);
                        return;
                    }

                    if (value != null) {
                        listaMensajes.clear();
                        for (QueryDocumentSnapshot doc : value) {
                            Mensaje mensaje = doc.toObject(Mensaje.class);
                            mensaje.setId(doc.getId());
                            listaMensajes.add(mensaje);
                        }

                        // Ordenar en memoria por fecha (de más antiguo a más reciente)
                        listaMensajes.sort((m1, m2) -> {
                            if (m1.getFecha() == null && m2.getFecha() == null) return 0;
                            if (m1.getFecha() == null) return 1;
                            if (m2.getFecha() == null) return -1;
                            return m1.getFecha().compareTo(m2.getFecha());
                        });

                        adapter.notifyDataSetChanged();
                        if (!listaMensajes.isEmpty()) {
                            rvMensajes.scrollToPosition(listaMensajes.size() - 1);
                        }
                    }
                });
    }

    private void enviarMensaje() {
        String texto = etMensaje.getText() != null ? etMensaje.getText().toString().trim() : "";
        if (TextUtils.isEmpty(texto)) return;

        etMensaje.setText("");

        Map<String, Object> mensajeMap = new HashMap<>();
        mensajeMap.put("remitenteId", currentUserId);
        mensajeMap.put("remitenteNombre", currentUserName);
        mensajeMap.put("texto", texto);
        mensajeMap.put("fecha", FieldValue.serverTimestamp());

        boolean esUsuarioNormal = chatUserId.equals(currentUserId);

        Map<String, Object> chatMeta = new HashMap<>();
        chatMeta.put("userId", chatUserId);
        chatMeta.put("userName", chatUserName != null ? chatUserName : currentUserName);
        chatMeta.put("lastMessage", texto);
        chatMeta.put("lastUpdated", FieldValue.serverTimestamp());
        chatMeta.put("unreadAdmin", esUsuarioNormal);

        db.collection("chats").document(chatUserId).set(chatMeta, SetOptions.merge())
                .addOnFailureListener(e -> Log.e("CHAT_ERROR", "Error al actualizar metadatos del chat: " + e.getMessage(), e));

        db.collection("chats").document(chatUserId).collection("mensajes").add(mensajeMap)
                .addOnFailureListener(e -> {
                    Log.e("CHAT_ERROR", "Error al enviar mensaje: " + e.getMessage(), e);
                    Mensajes.mostrarError(btnEnviar, "Error al enviar mensaje: " + e.getMessage());
                });
    }
}
