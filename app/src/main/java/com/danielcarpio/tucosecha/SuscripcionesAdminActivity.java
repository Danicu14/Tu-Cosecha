package com.danielcarpio.tucosecha;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.danielcarpio.tucosecha.adapter.UsuarioSuscripcionAdapter;
import com.danielcarpio.tucosecha.model.Plan;
import com.danielcarpio.tucosecha.model.Usuario;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SuscripcionesAdminActivity extends AppCompatActivity {

    private RecyclerView rvUsuarios;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvTotalSubs, tvTotalIngresos, tvBreakdownPlanes;
    private MaterialToolbar toolbar;

    private FirebaseFirestore db;
    private List<Usuario> listaSuscritos;
    private UsuarioSuscripcionAdapter adapter;
    private final Map<String, Double> preciosPlanes = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_suscripciones_admin);

        db = FirebaseFirestore.getInstance();

        toolbar = findViewById(R.id.toolbarSuscripciones);
        toolbar.setNavigationOnClickListener(v -> finish());

        rvUsuarios = findViewById(R.id.rvUsuariosSubscritos);
        progressBar = findViewById(R.id.progressSubsLoading);
        tvEmpty = findViewById(R.id.tvSubsEmpty);
        tvTotalSubs = findViewById(R.id.tvTotalSubs);
        tvTotalIngresos = findViewById(R.id.tvTotalIngresos);
        tvBreakdownPlanes = findViewById(R.id.tvBreakdownPlanes);

        rvUsuarios.setLayoutManager(new LinearLayoutManager(this));
        listaSuscritos = new ArrayList<>();
        adapter = new UsuarioSuscripcionAdapter(listaSuscritos, preciosPlanes);
        rvUsuarios.setAdapter(adapter);

        preciosPlanes.put("basico", 15.0);
        preciosPlanes.put("familiar", 25.0);
        preciosPlanes.put("premium", 40.0);

        cargarPreciosPlanesYUsuarios();
    }

    private void cargarPreciosPlanesYUsuarios() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        db.collection("planes").get()
                .addOnSuccessListener(planSnapshots -> {
                    if (planSnapshots != null) {
                        for (QueryDocumentSnapshot doc : planSnapshots) {
                            Plan plan = doc.toObject(Plan.class);
                            if (plan.getId() != null) {
                                preciosPlanes.put(plan.getId().toLowerCase(), plan.getPrecioMensual());
                            }
                        }
                    }
                    cargarUsuariosSuscritos();
                })
                .addOnFailureListener(e -> cargarUsuariosSuscritos());
    }

    private void cargarUsuariosSuscritos() {
        db.collection("usuarios").get()
                .addOnSuccessListener(snapshots -> {
                    progressBar.setVisibility(View.GONE);
                    if (snapshots == null) return;

                    listaSuscritos.clear();
                    int countBasico = 0;
                    int countFamiliar = 0;
                    int countPremium = 0;
                    double totalIngresos = 0.0;

                    for (QueryDocumentSnapshot doc : snapshots) {
                        Usuario usuario = doc.toObject(Usuario.class);
                        String plan = usuario.getPlan() != null ? usuario.getPlan().toLowerCase() : "ninguno";

                        if (!plan.equalsIgnoreCase("ninguno") && !plan.equalsIgnoreCase("invitado") && !plan.isEmpty()) {
                            listaSuscritos.add(usuario);

                            double precio = preciosPlanes.containsKey(plan) ? preciosPlanes.get(plan) : 0.0;
                            totalIngresos += precio;

                            if (plan.contains("basico")) countBasico++;
                            else if (plan.contains("familiar")) countFamiliar++;
                            else if (plan.contains("premium")) countPremium++;
                        }
                    }

                    adapter.notifyDataSetChanged();

                    int totalSubs = listaSuscritos.size();
                    tvTotalSubs.setText(String.valueOf(totalSubs));
                    tvTotalIngresos.setText(String.format("%.2f €", totalIngresos));
                    tvBreakdownPlanes.setText("Básico: " + countBasico + " | Familiar: " + countFamiliar + " | Premium: " + countPremium);

                    if (listaSuscritos.isEmpty()) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        rvUsuarios.setVisibility(View.GONE);
                    } else {
                        tvEmpty.setVisibility(View.GONE);
                        rvUsuarios.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                    tvEmpty.setText("Error al cargar los usuarios");
                });
    }
}
