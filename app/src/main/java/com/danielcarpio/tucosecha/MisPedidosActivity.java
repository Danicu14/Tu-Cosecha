package com.danielcarpio.tucosecha;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.danielcarpio.tucosecha.adapter.PedidoAdapter;
import com.danielcarpio.tucosecha.db.AppDatabase;
import com.danielcarpio.tucosecha.db.PedidoConProductos;
import com.danielcarpio.tucosecha.db.PedidoEntity;
import com.danielcarpio.tucosecha.db.PedidoProductoEntity;
import com.danielcarpio.tucosecha.model.Pedido;
import com.danielcarpio.tucosecha.util.EstadoPedido;
import com.danielcarpio.tucosecha.util.Mensajes;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class MisPedidosActivity extends AppCompatActivity {

    private RecyclerView rvMisPedidos;
    private LinearLayout layoutEmpty, layoutError;
    private TextView tvOfflineNotice;
    private MaterialButton btnCrearMiCesta, btnReintentar;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private ListenerRegistration pedidosListener;
    private PedidoAdapter adapter;
    private final List<Pedido> pedidoList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mis_pedidos);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        MaterialToolbar toolbar = findViewById(R.id.toolbarMisPedidos);
        toolbar.setNavigationOnClickListener(v -> finish());

        rvMisPedidos = findViewById(R.id.rvMisPedidos);
        layoutEmpty = findViewById(R.id.layoutMisPedidosEmpty);
        layoutError = findViewById(R.id.layoutMisPedidosError);
        tvOfflineNotice = findViewById(R.id.tvOfflineNotice);
        btnCrearMiCesta = findViewById(R.id.btnCrearMiCesta);
        btnReintentar = findViewById(R.id.btnReintentarPedidos);

        rvMisPedidos.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PedidoAdapter(pedido -> {
            Intent intent = new Intent(MisPedidosActivity.this, PedidoDetalleActivity.class);
            intent.putExtra("pedido_id", pedido.getId());
            startActivity(intent);
        });
        rvMisPedidos.setAdapter(adapter);

        btnCrearMiCesta.setOnClickListener(v -> finish());
        btnReintentar.setOnClickListener(v -> loadMisPedidos());

        loadMisPedidos();
    }

    private void loadMisPedidos() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            layoutEmpty.setVisibility(View.VISIBLE);
            rvMisPedidos.setVisibility(View.GONE);
            layoutError.setVisibility(View.GONE);
            tvOfflineNotice.setVisibility(View.GONE);
            return;
        }

        layoutError.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);
        rvMisPedidos.setVisibility(View.VISIBLE);

        if (pedidosListener != null) pedidosListener.remove();

        pedidosListener = db.collection("pedidos")
                .whereEqualTo("uid", user.getUid())
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e("MIS_PEDIDOS", "Error al cargar pedidos: " + error.getMessage(), error);
                        // Fallback to Room on error / offline
                        loadFromRoomAndShowOfflineNotice();
                        return;
                    }

                    List<Pedido> firestoreEnCurso = new ArrayList<>();
                    List<Pedido> allFetched = new ArrayList<>();

                    if (value != null) {
                        for (QueryDocumentSnapshot doc : value) {
                            Pedido pedido = doc.toObject(Pedido.class);
                            if (pedido.getId() == null || pedido.getId().isEmpty()) {
                                pedido.setId(doc.getId());
                            }
                            allFetched.add(pedido);

                            String est = pedido.getEstado() != null ? pedido.getEstado().toLowerCase() : EstadoPedido.CONFIRMADO;
                            if (!est.equals(EstadoPedido.ENTREGADO) && !est.equals(EstadoPedido.CANCELADO)) {
                                firestoreEnCurso.add(pedido);
                            }
                        }
                    }

                    // Sync to Room in background
                    guardarEnRoom(user.getUid(), allFetched);

                    // Read "Anteriores" from Room
                    AppDatabase.getInstance(this).pedidoDao().obtenerPedidosPorUid(user.getUid())
                            .observe(this, pedidoConProductosList -> {
                                List<Pedido> anterioresRoom = new ArrayList<>();
                                if (pedidoConProductosList != null) {
                                    for (PedidoConProductos pcp : pedidoConProductosList) {
                                        Pedido p = convertirAmodel(pcp);
                                        String est = p.getEstado() != null ? p.getEstado().toLowerCase() : EstadoPedido.CONFIRMADO;
                                        if (est.equals(EstadoPedido.ENTREGADO) || est.equals(EstadoPedido.CANCELADO)) {
                                            anterioresRoom.add(p);
                                        }
                                    }
                                }

                                pedidoList.clear();
                                pedidoList.addAll(firestoreEnCurso);
                                pedidoList.addAll(anterioresRoom);

                                // Sort client-side by fechaPedido descending
                                Collections.sort(pedidoList, (p1, p2) -> {
                                    Object f1 = p1.getFechaPedido();
                                    Object f2 = p2.getFechaPedido();
                                    long t1 = f1 instanceof com.google.firebase.Timestamp ? ((com.google.firebase.Timestamp) f1).toDate().getTime() : (f1 instanceof Long ? (Long) f1 : 0L);
                                    long t2 = f2 instanceof com.google.firebase.Timestamp ? ((com.google.firebase.Timestamp) f2).toDate().getTime() : (f2 instanceof Long ? (Long) f2 : 0L);
                                    return Long.compare(t2, t1);
                                });

                                adapter.setPedidos(pedidoList);
                                tvOfflineNotice.setVisibility(View.GONE);

                                if (pedidoList.isEmpty()) {
                                    layoutEmpty.setVisibility(View.VISIBLE);
                                    rvMisPedidos.setVisibility(View.GONE);
                                } else {
                                    layoutEmpty.setVisibility(View.GONE);
                                    rvMisPedidos.setVisibility(View.VISIBLE);
                                }
                            });
                });
    }

    private void loadFromRoomAndShowOfflineNotice() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        AppDatabase.getInstance(this).pedidoDao().obtenerPedidosPorUid(user.getUid())
                .observe(this, pedidoConProductosList -> {
                    pedidoList.clear();
                    if (pedidoConProductosList != null) {
                        for (PedidoConProductos pcp : pedidoConProductosList) {
                            pedidoList.add(convertirAmodel(pcp));
                        }
                    }

                    Collections.sort(pedidoList, (p1, p2) -> {
                        Object f1 = p1.getFechaPedido();
                        Object f2 = p2.getFechaPedido();
                        long t1 = f1 instanceof com.google.firebase.Timestamp ? ((com.google.firebase.Timestamp) f1).toDate().getTime() : (f1 instanceof Long ? (Long) f1 : 0L);
                        long t2 = f2 instanceof com.google.firebase.Timestamp ? ((com.google.firebase.Timestamp) f2).toDate().getTime() : (f2 instanceof Long ? (Long) f2 : 0L);
                        return Long.compare(t2, t1);
                    });

                    adapter.setPedidos(pedidoList);
                    tvOfflineNotice.setVisibility(View.VISIBLE);

                    if (pedidoList.isEmpty()) {
                        layoutEmpty.setVisibility(View.VISIBLE);
                        rvMisPedidos.setVisibility(View.GONE);
                    } else {
                        layoutEmpty.setVisibility(View.GONE);
                        rvMisPedidos.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void guardarEnRoom(String uid, List<Pedido> pedidos) {
        Executors.newSingleThreadExecutor().execute(() -> {
            com.danielcarpio.tucosecha.db.PedidoDao dao = AppDatabase.getInstance(MisPedidosActivity.this).pedidoDao();
            List<String> currentIds = new ArrayList<>();
            for (Pedido p : pedidos) {
                String id = p.getId();
                if (id == null || id.isEmpty()) continue;
                currentIds.add(id);

                long fechaPedidoLong = 0;
                if (p.getFechaPedido() instanceof com.google.firebase.Timestamp) {
                    fechaPedidoLong = ((com.google.firebase.Timestamp) p.getFechaPedido()).toDate().getTime();
                } else if (p.getFechaPedido() instanceof Long) {
                    fechaPedidoLong = (Long) p.getFechaPedido();
                }

                String direccionResumen = "";
                if (p.getDireccion() != null) {
                    Object calle = p.getDireccion().get("calle");
                    Object localidad = p.getDireccion().get("localidad");
                    String c = calle != null ? calle.toString() : "";
                    String l = localidad != null ? localidad.toString() : "Talavera de la Reina";
                    direccionResumen = c + ", " + l;
                }

                PedidoEntity entity = new PedidoEntity(
                        id,
                        uid,
                        p.getIdCosecha(),
                        p.getSemana(),
                        p.getPlan(),
                        p.getMetodoEntrega(),
                        direccionResumen,
                        p.getLugarRecogida(),
                        p.getFechaEntrega(),
                        p.getHoraEntrega(),
                        p.getEstado(),
                        fechaPedidoLong,
                        System.currentTimeMillis()
                );

                List<PedidoProductoEntity> productos = new ArrayList<>();
                if (p.getProductos() != null) {
                    for (Map<String, Object> map : p.getProductos()) {
                        String nombre = map.get("nombre") != null ? map.get("nombre").toString() : "";
                        String imagen = map.get("imagen") != null ? map.get("imagen").toString() : "";
                        String unidad = map.get("unidad") != null ? map.get("unidad").toString() : "";
                        double cantidad = 1.0;
                        if (map.get("cantidad") instanceof Number) {
                            cantidad = ((Number) map.get("cantidad")).doubleValue();
                        }
                        productos.add(new PedidoProductoEntity(id, nombre, imagen, unidad, cantidad));
                    }
                }

                dao.upsert(entity, productos);
            }

            List<String> localIds = dao.obtenerIdsPorUid(uid);
            for (String localId : localIds) {
                if (!currentIds.contains(localId)) {
                    dao.eliminar(localId);
                }
            }
        });
    }

    private static Pedido convertirAmodel(PedidoConProductos pConProd) {
        PedidoEntity e = pConProd.pedido;
        Pedido p = new Pedido();
        p.setId(e.getId());
        p.setUid(e.getUid());
        p.setIdCosecha(e.getIdCosecha());
        p.setSemana(e.getSemana());
        p.setPlan(e.getPlan());
        p.setMetodoEntrega(e.getMetodoEntrega());

        Map<String, Object> dir = new HashMap<>();
        if (e.getDireccionResumen() != null) {
            String[] parts = e.getDireccionResumen().split(",");
            dir.put("calle", parts[0].trim());
            if (parts.length > 1) {
                dir.put("localidad", parts[1].trim());
            }
        }
        p.setDireccion(dir);
        p.setLugarRecogida(e.getLugarRecogida());
        p.setFechaEntrega(e.getFechaEntrega());
        p.setHoraEntrega(e.getHoraEntrega());
        p.setEstado(e.getEstado());
        p.setFechaPedido(e.getFechaPedido());

        List<Map<String, Object>> prods = new ArrayList<>();
        if (pConProd.productos != null) {
            for (PedidoProductoEntity pe : pConProd.productos) {
                Map<String, Object> map = new HashMap<>();
                map.put("nombre", pe.getNombre());
                map.put("imagen", pe.getImagen());
                map.put("unidad", pe.getUnidad());
                map.put("cantidad", pe.getCantidad());
                prods.add(map);
            }
        }
        p.setProductos(prods);
        return p;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pedidosListener != null) {
            pedidosListener.remove();
            pedidosListener = null;
        }
    }
}
