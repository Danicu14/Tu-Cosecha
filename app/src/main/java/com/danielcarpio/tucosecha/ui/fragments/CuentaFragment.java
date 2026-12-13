package com.danielcarpio.tucosecha.ui.fragments;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.danielcarpio.tucosecha.LoginActivity;
import com.danielcarpio.tucosecha.MiPlanActivity;
import com.danielcarpio.tucosecha.R;
import com.danielcarpio.tucosecha.RegistroActivity;
import com.danielcarpio.tucosecha.model.Usuario;
import com.danielcarpio.tucosecha.util.GestorSesion;
import com.danielcarpio.tucosecha.util.Mensajes;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class CuentaFragment extends Fragment {

    private TextView tvUserName, tvUserEmail, tvUserInitials, tvBadgeCancelaciones, tvBadgeChatsUnread;
    private Chip chipPlan;
    private MaterialButton btnLogout;
    private View btnMyPlan, btnMisDatos, btnMisPedidos;
    private View cardPanelHortelano;
    private View cardOptionMiPlan, cardOptionMisDatos, cardOptionMisPedidos;
    private View btnOptionPedidosAdmin;
    private View layoutGuestAccount, layoutLoggedAccount;
    private MaterialButton btnLoginFromAccount, btnRegisterFromAccount;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private ListenerRegistration cancelacionesListener;
    private ListenerRegistration chatsUnreadListener;
    private boolean esAdmin = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_cuenta, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        layoutGuestAccount = view.findViewById(R.id.layoutGuestAccount);
        layoutLoggedAccount = view.findViewById(R.id.layoutLoggedAccount);

        tvUserName = view.findViewById(R.id.tvUserName);
        tvUserEmail = view.findViewById(R.id.tvUserEmail);
        tvUserInitials = view.findViewById(R.id.tvUserInitials);
        chipPlan = view.findViewById(R.id.chipPlan);
        btnLogout = view.findViewById(R.id.btnLogout);
        btnMyPlan = view.findViewById(R.id.btnMyPlan);
        btnMisDatos = view.findViewById(R.id.btnMisDatos);
        btnMisPedidos = view.findViewById(R.id.btnMisPedidos);
        cardOptionMiPlan = view.findViewById(R.id.cardOptionMiPlan);
        cardOptionMisDatos = view.findViewById(R.id.cardOptionMisDatos);
        cardOptionMisPedidos = view.findViewById(R.id.cardOptionMisPedidos);
        cardPanelHortelano = view.findViewById(R.id.cardPanelHortelano);
        btnOptionPedidosAdmin = view.findViewById(R.id.btnOptionPedidosAdmin);
        tvBadgeCancelaciones = view.findViewById(R.id.tvBadgeCancelaciones);
        tvBadgeChatsUnread = view.findViewById(R.id.tvBadgeChatsUnread);
        btnLoginFromAccount = view.findViewById(R.id.btnLoginFromAccount);
        btnRegisterFromAccount = view.findViewById(R.id.btnRegisterFromAccount);

        if (GestorSesion.esInvitado()) {
            if (layoutGuestAccount != null) layoutGuestAccount.setVisibility(View.VISIBLE);
            if (layoutLoggedAccount != null) layoutLoggedAccount.setVisibility(View.GONE);

            if (btnLoginFromAccount != null) {
                btnLoginFromAccount.setOnClickListener(v -> {
                    startActivity(new Intent(getActivity(), LoginActivity.class));
                    if (getActivity() != null) getActivity().finish();
                });
            }

            if (btnRegisterFromAccount != null) {
                btnRegisterFromAccount.setOnClickListener(v -> {
                    startActivity(new Intent(getActivity(), RegistroActivity.class));
                });
            }
        } else {
            if (layoutGuestAccount != null) layoutGuestAccount.setVisibility(View.GONE);
            if (layoutLoggedAccount != null) layoutLoggedAccount.setVisibility(View.VISIBLE);
            cargarDatosUsuario();
        }

        if (btnMyPlan != null) {
            btnMyPlan.setOnClickListener(v -> {
                if (GestorSesion.esInvitado()) {
                    mostrarDialogoAccesoInvitado();
                } else {
                    startActivity(new Intent(getActivity(), MiPlanActivity.class));
                }
            });
        }

        if (btnMisDatos != null) {
            btnMisDatos.setOnClickListener(v -> {
                if (GestorSesion.esInvitado()) {
                    mostrarDialogoAccesoInvitado();
                } else {
                    startActivity(new Intent(getActivity(), com.danielcarpio.tucosecha.MisDatosActivity.class));
                }
            });
        }

        if (btnMisPedidos != null) {
            btnMisPedidos.setOnClickListener(v -> {
                if (GestorSesion.esInvitado()) {
                    mostrarDialogoAccesoInvitado();
                } else {
                    startActivity(new Intent(getActivity(), com.danielcarpio.tucosecha.MisPedidosActivity.class));
                }
            });
        }

        if (cardOptionMiPlan != null) cardOptionMiPlan.setOnClickListener(v -> {
            if (btnMyPlan != null) btnMyPlan.performClick();
        });

        if (cardOptionMisDatos != null) cardOptionMisDatos.setOnClickListener(v -> {
            if (btnMisDatos != null) btnMisDatos.performClick();
        });

        if (cardOptionMisPedidos != null) cardOptionMisPedidos.setOnClickListener(v -> {
            if (btnMisPedidos != null) btnMisPedidos.performClick();
        });

        View btnChatHortelano = view.findViewById(R.id.btnChatHortelano);
        View cardOptionChat = view.findViewById(R.id.cardOptionChat);
        View.OnClickListener listenerChat = v -> {
            if (GestorSesion.esInvitado()) {
                mostrarDialogoAccesoInvitado();
            } else {
                if (esAdmin) {
                    startActivity(new Intent(getActivity(), com.danielcarpio.tucosecha.ListaChatsAdminActivity.class));
                } else {
                    startActivity(new Intent(getActivity(), com.danielcarpio.tucosecha.ChatActivity.class));
                }
            }
        };
        if (btnChatHortelano != null) btnChatHortelano.setOnClickListener(listenerChat);
        if (cardOptionChat != null) cardOptionChat.setOnClickListener(listenerChat);

        View cardOptionPedidosAdmin = view.findViewById(R.id.cardOptionPedidosAdmin);
        View.OnClickListener listenerPedidosAdmin = v -> startActivity(new Intent(getActivity(), com.danielcarpio.tucosecha.PedidosAdminActivity.class));
        if (cardOptionPedidosAdmin != null) cardOptionPedidosAdmin.setOnClickListener(listenerPedidosAdmin);
        if (btnOptionPedidosAdmin != null) btnOptionPedidosAdmin.setOnClickListener(listenerPedidosAdmin);

        View cardOptionCosechaAdmin = view.findViewById(R.id.cardOptionCosechaAdmin);
        View btnOptionCosechaAdmin = view.findViewById(R.id.btnOptionCosechaAdmin);
        View.OnClickListener listenerCosecha = v -> startActivity(new Intent(getActivity(), com.danielcarpio.tucosecha.PublicarCosechaActivity.class));
        if (cardOptionCosechaAdmin != null) cardOptionCosechaAdmin.setOnClickListener(listenerCosecha);
        if (btnOptionCosechaAdmin != null) btnOptionCosechaAdmin.setOnClickListener(listenerCosecha);

        View cardOptionCultivosAdmin = view.findViewById(R.id.cardOptionCultivosAdmin);
        View btnOptionCultivosAdmin = view.findViewById(R.id.btnOptionCultivosAdmin);
        View.OnClickListener listenerCultivos = v -> startActivity(new Intent(getActivity(), com.danielcarpio.tucosecha.GestionCultivosActivity.class));
        if (cardOptionCultivosAdmin != null) cardOptionCultivosAdmin.setOnClickListener(listenerCultivos);
        if (btnOptionCultivosAdmin != null) btnOptionCultivosAdmin.setOnClickListener(listenerCultivos);

        View cardOptionSuscripcionesAdmin = view.findViewById(R.id.cardOptionSuscripcionesAdmin);
        View.OnClickListener listenerSuscripciones = v -> startActivity(new Intent(getActivity(), com.danielcarpio.tucosecha.SuscripcionesAdminActivity.class));
        if (cardOptionSuscripcionesAdmin != null) cardOptionSuscripcionesAdmin.setOnClickListener(listenerSuscripciones);
        View btnOptionSuscripcionesAdmin = view.findViewById(R.id.btnOptionSuscripcionesAdmin);
        if (btnOptionSuscripcionesAdmin != null) btnOptionSuscripcionesAdmin.setOnClickListener(listenerSuscripciones);

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                FirebaseUser user = mAuth.getCurrentUser();
                String uid = user != null ? user.getUid() : null;
                com.danielcarpio.tucosecha.util.ComprobarNovedadesWorker.cancelarTrabajo(requireContext(), uid);
                mAuth.signOut();
                GestorSesion.setEsInvitado(false);
                Intent intent = new Intent(getActivity(), LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                if (getActivity() != null) {
                    getActivity().finish();
                }
            });
        }

        return view;
    }

    private void mostrarDialogoAccesoInvitado() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Acceso requerido")
                .setMessage("Para acceder a esta función debes iniciar sesión o crear una cuenta.")
                .setPositiveButton("Iniciar sesión", (dialog, which) -> {
                    startActivity(new Intent(getActivity(), LoginActivity.class));
                    if (getActivity() != null) getActivity().finish();
                })
                .setNegativeButton("Registrarse", (dialog, which) -> {
                    startActivity(new Intent(getActivity(), RegistroActivity.class));
                })
                .setNeutralButton("Cancelar", null)
                .show();
    }

    private void aplicarModoAdmin(boolean esAdmin) {
        if (esAdmin) {
            if (chipPlan != null) chipPlan.setVisibility(View.GONE);
            if (cardOptionMiPlan != null) cardOptionMiPlan.setVisibility(View.GONE);
            if (cardOptionMisDatos != null) cardOptionMisDatos.setVisibility(View.GONE);
            if (cardOptionMisPedidos != null) cardOptionMisPedidos.setVisibility(View.GONE);
            if (cardPanelHortelano != null) cardPanelHortelano.setVisibility(View.VISIBLE);
            escucharSolicitudesCancelacion();
            escucharChatsSinLeer();
        } else {
            if (chipPlan != null) chipPlan.setVisibility(View.VISIBLE);
            if (cardOptionMiPlan != null) cardOptionMiPlan.setVisibility(View.VISIBLE);
            if (cardOptionMisDatos != null) cardOptionMisDatos.setVisibility(View.VISIBLE);
            if (cardOptionMisPedidos != null) cardOptionMisPedidos.setVisibility(View.VISIBLE);
            if (cardPanelHortelano != null) cardPanelHortelano.setVisibility(View.GONE);
            detenerEscuchaCancelaciones();
            detenerEscuchaChats();
        }
    }

    private void cargarDatosUsuario() {
        FirebaseUser usuarioActual = mAuth.getCurrentUser();
        if (usuarioActual != null) {
            String uid = usuarioActual.getUid();
            boolean esAdminDirecto = "dcuzqui@gmail.com".equalsIgnoreCase(usuarioActual.getEmail());
            if (esAdminDirecto) {
                aplicarModoAdmin(true);
            }
            db.collection("usuarios").document(uid).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            Usuario usuario = documentSnapshot.toObject(Usuario.class);
                            if (usuario != null) {
                                String nombre = usuario.getNombre() != null ? usuario.getNombre() : "";
                                String apellidos = usuario.getApellidos() != null ? usuario.getApellidos() : "";

                                if (tvUserName != null) tvUserName.setText(nombre + " " + apellidos);
                                if (tvUserEmail != null) tvUserEmail.setText(usuario.getEmail());

                                esAdmin = usuario.esAdministrador() || esAdminDirecto;
                                aplicarModoAdmin(esAdmin);

                                if (!esAdmin) {
                                    String plan = usuario.getPlan() != null ? usuario.getPlan() : "ninguno";
                                    if (chipPlan != null) {
                                        chipPlan.setText("Plan: " + plan);
                                        if (plan.equalsIgnoreCase("ninguno")) {
                                            chipPlan.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#E0E0E0")));
                                            chipPlan.setTextColor(Color.parseColor("#424242"));
                                        } else {
                                            chipPlan.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#C8E6C9")));
                                            chipPlan.setTextColor(Color.parseColor("#1F5A2A"));
                                        }
                                    }
                                }

                                String iniciales = "";
                                if (!nombre.isEmpty()) {
                                    iniciales += nombre.substring(0, 1).toUpperCase();
                                }
                                if (!apellidos.isEmpty()) {
                                    iniciales += apellidos.substring(0, 1).toUpperCase();
                                }
                                if (iniciales.isEmpty()) {
                                    iniciales = "TC";
                                }
                                if (tvUserInitials != null) tvUserInitials.setText(iniciales);
                            }
                        } else {
                            if (tvUserName != null) tvUserName.setText("No se encontró información del usuario.");
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e("CARGA_DATOS", "Error al cargar datos de usuario: " + e.getMessage(), e);
                        if (tvUserName != null) Mensajes.mostrarError(tvUserName, "Error al cargar datos: " + e.getMessage());
                    });
        }
    }

    private void escucharSolicitudesCancelacion() {
        if (cancelacionesListener != null) cancelacionesListener.remove();
        cancelacionesListener = db.collection("pedidos")
                .addSnapshotListener((value, error) -> {
                    if (!isAdded()) return;
                    if (value != null && tvBadgeCancelaciones != null) {
                        int count = 0;
                        for (QueryDocumentSnapshot doc : value) {
                            String est = doc.getString("estado");
                            if (est != null && (est.equalsIgnoreCase(com.danielcarpio.tucosecha.util.EstadoPedido.CONFIRMADO)
                                    || est.equalsIgnoreCase(com.danielcarpio.tucosecha.util.EstadoPedido.CANCELACION_SOLICITADA))) {
                                count++;
                            }
                        }
                        if (count > 0) {
                            tvBadgeCancelaciones.setText(String.valueOf(count));
                            tvBadgeCancelaciones.setVisibility(View.VISIBLE);
                        } else {
                            tvBadgeCancelaciones.setVisibility(View.GONE);
                        }
                    }
                });
    }

    private void detenerEscuchaCancelaciones() {
        if (cancelacionesListener != null) {
            cancelacionesListener.remove();
            cancelacionesListener = null;
        }
    }

    private void escucharChatsSinLeer() {
        if (chatsUnreadListener != null) chatsUnreadListener.remove();
        chatsUnreadListener = db.collection("chats")
                .whereEqualTo("unreadAdmin", true)
                .addSnapshotListener((value, error) -> {
                    if (!isAdded() || tvBadgeChatsUnread == null) return;
                    if (value != null && !value.isEmpty()) {
                        int count = value.size();
                        tvBadgeChatsUnread.setText(String.valueOf(count));
                        tvBadgeChatsUnread.setVisibility(View.VISIBLE);
                    } else {
                        tvBadgeChatsUnread.setVisibility(View.GONE);
                    }
                });
    }

    private void detenerEscuchaChats() {
        if (chatsUnreadListener != null) {
            chatsUnreadListener.remove();
            chatsUnreadListener = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        detenerEscuchaCancelaciones();
        detenerEscuchaChats();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!GestorSesion.esInvitado()) {
            cargarDatosUsuario();
        }
    }
}
