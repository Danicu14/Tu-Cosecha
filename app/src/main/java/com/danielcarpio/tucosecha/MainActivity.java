package com.danielcarpio.tucosecha;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.danielcarpio.tucosecha.ui.fragments.CestaFragment;
import com.danielcarpio.tucosecha.ui.fragments.CuentaFragment;
import com.danielcarpio.tucosecha.ui.fragments.HuertoFragment;
import com.danielcarpio.tucosecha.ui.fragments.NoticiasFragment;
import com.danielcarpio.tucosecha.BuildConfig;
import com.danielcarpio.tucosecha.util.EstadoPedido;
import com.danielcarpio.tucosecha.util.GestorSesion;
import com.danielcarpio.tucosecha.util.Mensajes;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String CLAVE_PESTANA_SELECCIONADA = "pestana_seleccionada";
    private int posicionActual = 0;

    private View tabCesta, tabProductos, tabNoticias, tabZona;
    private ImageView imgCesta, imgProductos, imgNoticias, imgZona;
    private TextView tvCesta, tvProductos, tvNoticias, tvZona;
    private View lineCesta, lineProductos, lineNoticias, lineZona;
    private View badgeNoticias, badgeCosecha;
    private String latestNewsId = null;
    private String latestCosechaId = null;
    private final java.util.List<Runnable> pendientesDialogos = new java.util.ArrayList<>();
    private boolean mostrandoDialogo = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (BuildConfig.DEBUG) {
            com.google.firebase.appcheck.FirebaseAppCheck firebaseAppCheck = com.google.firebase.appcheck.FirebaseAppCheck.getInstance();
            firebaseAppCheck.installAppCheckProviderFactory(
                    com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory.getInstance()
            );
        }

        tabCesta = findViewById(R.id.navCesta);
        tabProductos = findViewById(R.id.navProductos);
        tabNoticias = findViewById(R.id.navNoticias);
        tabZona = findViewById(R.id.navZona);

        imgCesta = findViewById(R.id.imgCesta);
        imgProductos = findViewById(R.id.imgProductos);
        imgNoticias = findViewById(R.id.imgNoticias);
        imgZona = findViewById(R.id.imgZona);

        tvCesta = findViewById(R.id.tvCesta);
        tvProductos = findViewById(R.id.tvProductos);
        tvNoticias = findViewById(R.id.tvNoticias);
        tvZona = findViewById(R.id.tvZona);

        lineCesta = findViewById(R.id.lineCesta);
        lineProductos = findViewById(R.id.lineProductos);
        lineNoticias = findViewById(R.id.lineNoticias);
        lineZona = findViewById(R.id.lineZona);

        badgeNoticias = findViewById(R.id.badgeNoticias);
        badgeCosecha = findViewById(R.id.badgeCosecha);

        tabCesta.setOnClickListener(v -> seleccionar(0));
        tabProductos.setOnClickListener(v -> seleccionar(1));
        tabNoticias.setOnClickListener(v -> seleccionar(2));
        tabZona.setOnClickListener(v -> seleccionar(3));

        crearCanalesNotificacion();
        verificarYPedirPermisoNotificaciones();
        verificarNovedadesYCosechas();

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        boolean esAdminDirecto = currentUser != null && "dcuzqui@gmail.com".equalsIgnoreCase(currentUser.getEmail());

        int pestanaExtra = getIntent().getIntExtra("pestana", -1);

        if (savedInstanceState != null) {
            posicionActual = savedInstanceState.getInt(CLAVE_PESTANA_SELECCIONADA, pestanaExtra >= 0 ? pestanaExtra : (esAdminDirecto ? 3 : 0));
            seleccionar(posicionActual);
        } else {
            seleccionar(pestanaExtra >= 0 ? pestanaExtra : (esAdminDirecto ? 3 : 0));
        }

        if (currentUser != null && !GestorSesion.esInvitado()) {
            android.content.SharedPreferences prefs = getSharedPreferences("prefs_tucosecha", MODE_PRIVATE);
            boolean enabled = prefs.getBoolean("notif_enabled_" + currentUser.getUid(), true);
            if (enabled) {
                com.danielcarpio.tucosecha.util.ComprobarNovedadesWorker.programarTrabajo(this);
            }

            if (!esAdminDirecto) {
                FirebaseFirestore.getInstance().collection("usuarios").document(currentUser.getUid()).get()
                        .addOnSuccessListener(doc -> {
                            if (doc.exists()) {
                                String rol = doc.getString("rol");
                                if ("administrador".equalsIgnoreCase(rol) || "hortelano".equalsIgnoreCase(rol)) {
                                    if (savedInstanceState == null && posicionActual == 0 && pestanaExtra < 0) {
                                        seleccionar(3);
                                    }
                                }
                            }
                        });
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });
    }

    private void crearCanalesNotificacion() {
        android.app.NotificationManager manager = getSystemService(android.app.NotificationManager.class);
        if (manager != null) {
            android.app.NotificationChannel channelNovedades = new android.app.NotificationChannel(
                    "canal_novedades_huerto",
                    "Novedades del huerto",
                    android.app.NotificationManager.IMPORTANCE_DEFAULT
            );
            manager.createNotificationChannel(channelNovedades);

            android.app.NotificationChannel channelPedidos = new android.app.NotificationChannel(
                    "canal_pedidos",
                    "Pedidos",
                    android.app.NotificationManager.IMPORTANCE_HIGH
            );
            manager.createNotificationChannel(channelPedidos);
        }
    }

    private void verificarYPedirPermisoNotificaciones() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (user != null && !GestorSesion.esInvitado()) {
                    android.content.SharedPreferences prefs = getSharedPreferences("prefs_tucosecha", MODE_PRIVATE);
                    boolean dialogShown = prefs.getBoolean("notif_dialog_shown_" + user.getUid(), false);
                    if (!dialogShown) {
                        prefs.edit().putBoolean("notif_dialog_shown_" + user.getUid(), true).apply();
                        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                                .setTitle("Activar notificaciones")
                                .setMessage("Te avisaremos de novedades del huerto y de tus pedidos")
                                .setPositiveButton("Permitir", (d, w) -> androidx.core.app.ActivityCompat.requestPermissions(
                                        this,
                                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                                        1001
                                ))
                                .setNegativeButton("Ahora no", null)
                                .show();
                    }
                }
            }
        }
    }

    private ListenerRegistration listenerNotificacionesPedidos;
    private final Map<String, String> ultimosEstadosPedidos = new HashMap<>();
    private final Map<String, String> ultimaRespuestaCancelacionPedidos = new HashMap<>();
    private boolean esPrimeraCargaPedidos = true;

    @Override
    protected void onStart() {
        super.onStart();
        iniciarEscuchaNotificacionesPedidos();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (listenerNotificacionesPedidos != null) {
            listenerNotificacionesPedidos.remove();
            listenerNotificacionesPedidos = null;
        }
    }

    private void iniciarEscuchaNotificacionesPedidos() {
        FirebaseUser usuario = FirebaseAuth.getInstance().getCurrentUser();
        if (usuario == null || GestorSesion.esInvitado()) return;

        if (listenerNotificacionesPedidos != null) listenerNotificacionesPedidos.remove();
        esPrimeraCargaPedidos = true;
        ultimosEstadosPedidos.clear();
        ultimaRespuestaCancelacionPedidos.clear();

        listenerNotificacionesPedidos = FirebaseFirestore.getInstance()
                .collection("pedidos")
                .whereEqualTo("uid", usuario.getUid())
                .addSnapshotListener((instantaneas, e) -> {
                    if (e != null || instantaneas == null) return;

                    if (esPrimeraCargaPedidos) {
                        for (DocumentSnapshot doc : instantaneas.getDocuments()) {
                            ultimosEstadosPedidos.put(doc.getId(), doc.getString("estado"));
                            Map<String, Object> cancelacion = (Map<String, Object>) doc.get("cancelacion");
                            if (cancelacion != null && cancelacion.get("respuesta") != null) {
                                ultimaRespuestaCancelacionPedidos.put(doc.getId(), String.valueOf(cancelacion.get("respuesta")));
                            }
                        }
                        esPrimeraCargaPedidos = false;
                        return;
                    }

                    for (DocumentChange cambioDoc : instantaneas.getDocumentChanges()) {
                        if (cambioDoc.getType() == DocumentChange.Type.MODIFIED) {
                            DocumentSnapshot doc = cambioDoc.getDocument();
                            String docId = doc.getId();
                            String nuevoEstado = doc.getString("estado");
                            String viejoEstado = ultimosEstadosPedidos.get(docId);

                            Map<String, Object> cancelacion = (Map<String, Object>) doc.get("cancelacion");
                            String nuevaRespuesta = (cancelacion != null && cancelacion.get("respuesta") != null) ? String.valueOf(cancelacion.get("respuesta")) : null;
                            String viejaRespuesta = ultimaRespuestaCancelacionPedidos.get(docId);

                            View anclaje = findViewById(R.id.main);
                            if (anclaje != null) {
                                if (nuevoEstado != null && !nuevoEstado.equalsIgnoreCase(viejoEstado)) {
                                    if (EstadoPedido.CANCELADO.equalsIgnoreCase(nuevoEstado)) {
                                        if ("aceptada".equalsIgnoreCase(nuevaRespuesta)) {
                                            Mensajes.mostrarInfo(anclaje, "Tu cancelación ha sido aceptada");
                                        } else {
                                            Mensajes.mostrarInfo(anclaje, "Pedido cancelado");
                                        }
                                    } else if (EstadoPedido.EN_CAMINO.equalsIgnoreCase(nuevoEstado)) {
                                        Mensajes.mostrarInfo(anclaje, "¡Tu pedido está en camino!");
                                    } else if (EstadoPedido.LISTO_PARA_RECOGER.equalsIgnoreCase(nuevoEstado)) {
                                        Mensajes.mostrarInfo(anclaje, "Tu cesta te espera en el huerto");
                                    } else if (EstadoPedido.PREPARANDO.equalsIgnoreCase(nuevoEstado)) {
                                        Mensajes.mostrarInfo(anclaje, "Estamos preparando tu cesta");
                                    } else if (EstadoPedido.ENTREGADO.equalsIgnoreCase(nuevoEstado)) {
                                        Mensajes.mostrarInfo(anclaje, "¡Cesta entregada! Que aproveche");
                                    } else if (EstadoPedido.CANCELACION_SOLICITADA.equalsIgnoreCase(nuevoEstado)) {
                                        Mensajes.mostrarInfo(anclaje, "Cancelación solicitada");
                                    } else {
                                        Mensajes.mostrarInfo(anclaje, EstadoPedido.getMensajeEstado(nuevoEstado));
                                    }
                                } else if (nuevaRespuesta != null && !nuevaRespuesta.equalsIgnoreCase(viejaRespuesta)) {
                                    if ("rechazada".equalsIgnoreCase(nuevaRespuesta)) {
                                        Mensajes.mostrarInfo(anclaje, "El huerto no ha podido cancelar tu pedido");
                                    } else if ("aceptada".equalsIgnoreCase(nuevaRespuesta)) {
                                        Mensajes.mostrarInfo(anclaje, "Tu cancelación ha sido aceptada");
                                    }
                                }
                            }

                            ultimosEstadosPedidos.put(docId, nuevoEstado);
                            if (nuevaRespuesta != null) {
                                ultimaRespuestaCancelacionPedidos.put(docId, nuevaRespuesta);
                            }
                        }
                    }
                });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle estadoSalida) {
        super.onSaveInstanceState(estadoSalida);
        estadoSalida.putInt(CLAVE_PESTANA_SELECCIONADA, posicionActual);
    }

    private void seleccionar(int posicion) {
        posicionActual = posicion;
        Fragment fragmento;

        if (posicion == 2) {
            if (badgeNoticias != null) badgeNoticias.setVisibility(View.GONE);
            if (latestNewsId != null) {
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (user != null) {
                    getSharedPreferences("prefs_novedades_" + user.getUid(), MODE_PRIVATE)
                            .edit().putString("last_seen_news_id", latestNewsId).apply();
                }
            }
        } else if (posicion == 1 || posicion == 0) {
            if (badgeCosecha != null) badgeCosecha.setVisibility(View.GONE);
            if (latestCosechaId != null) {
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (user != null) {
                    getSharedPreferences("prefs_novedades_" + user.getUid(), MODE_PRIVATE)
                            .edit().putString("last_seen_cosecha_id", latestCosechaId).apply();
                }
            }
        }

        switch (posicion) {
            case 0:
                fragmento = new CestaFragment();
                break;
            case 1:
                fragmento = new HuertoFragment();
                break;
            case 2:
                fragmento = new NoticiasFragment();
                break;
            case 3:
            default:
                fragmento = new CuentaFragment();
                break;
        }

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.navHostFragment, fragmento)
                .commit();

        actualizarInterfazNavegacion(posicion);
    }

    private void verificarNovedadesYCosechas() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || GestorSesion.esInvitado()) return;

        boolean esAdminDirecto = "dcuzqui@gmail.com".equalsIgnoreCase(user.getEmail());
        if (esAdminDirecto) return;

        FirebaseFirestore.getInstance().collection("usuarios").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String rol = doc.getString("rol");
                        if ("administrador".equalsIgnoreCase(rol) || "hortelano".equalsIgnoreCase(rol)) {
                            return;
                        }
                    }
                    ejecutarVerificacionNovedadesYCosechas(user.getUid());
                })
                .addOnFailureListener(e -> ejecutarVerificacionNovedadesYCosechas(user.getUid()));
    }

    private void ejecutarVerificacionNovedadesYCosechas(String uid) {
        android.content.SharedPreferences prefs = getSharedPreferences("prefs_novedades_" + uid, MODE_PRIVATE);

        FirebaseFirestore.getInstance().collection("noticias")
                .orderBy("fecha", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .addOnSuccessListener(newsSnap -> {
                    if (newsSnap != null && !newsSnap.isEmpty()) {
                        DocumentSnapshot doc = newsSnap.getDocuments().get(0);
                        latestNewsId = doc.getId();
                        String lastSeenNews = prefs.getString("last_seen_news_id", null);
                        if (lastSeenNews == null) {
                            prefs.edit().putString("last_seen_news_id", latestNewsId).apply();
                        } else if (!latestNewsId.equals(lastSeenNews)) {
                            if (badgeNoticias != null) badgeNoticias.setVisibility(View.VISIBLE);
                            agregarDialogoNoticiaPendiente();
                        }
                    }
                });

        FirebaseFirestore.getInstance().collection("cosechas")
                .whereEqualTo("activa", true)
                .limit(1)
                .get()
                .addOnSuccessListener(cosechaSnap -> {
                    if (cosechaSnap != null && !cosechaSnap.isEmpty()) {
                        DocumentSnapshot doc = cosechaSnap.getDocuments().get(0);
                        latestCosechaId = doc.getId();
                        String lastSeenCosecha = prefs.getString("last_seen_cosecha_id", null);
                        if (lastSeenCosecha == null) {
                            prefs.edit().putString("last_seen_cosecha_id", latestCosechaId).apply();
                        } else if (!latestCosechaId.equals(lastSeenCosecha)) {
                            if (badgeCosecha != null) badgeCosecha.setVisibility(View.VISIBLE);
                            agregarDialogoCosechaPendiente();
                        }
                    }
                });
    }

    private void agregarDialogoNoticiaPendiente() {
        pendientesDialogos.add(() -> {
            if (!isFinishing()) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(MainActivity.this)
                        .setTitle("Novedades")
                        .setMessage("Hay noticias nuevas del huerto")
                        .setPositiveButton("Ver", (d, w) -> {
                            seleccionar(2);
                            ejecutarSiguienteDialogo();
                        })
                        .setNegativeButton("Cancelar", (d, w) -> ejecutarSiguienteDialogo())
                        .setOnCancelListener(d -> ejecutarSiguienteDialogo())
                        .show();
            }
        });
        procesarSiguienteDialogo();
    }

    private void agregarDialogoCosechaPendiente() {
        pendientesDialogos.add(() -> {
            if (!isFinishing()) {
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(MainActivity.this)
                        .setTitle("Nueva Cosecha")
                        .setMessage("Hay una nueva cosecha disponible")
                        .setPositiveButton("Ver", (d, w) -> {
                            seleccionar(1);
                            ejecutarSiguienteDialogo();
                        })
                        .setNegativeButton("Cancelar", (d, w) -> ejecutarSiguienteDialogo())
                        .setOnCancelListener(d -> ejecutarSiguienteDialogo())
                        .show();
            }
        });
        procesarSiguienteDialogo();
    }

    private void procesarSiguienteDialogo() {
        if (!mostrandoDialogo && !pendientesDialogos.isEmpty()) {
            mostrandoDialogo = true;
            Runnable r = pendientesDialogos.remove(0);
            r.run();
        }
    }

    private void ejecutarSiguienteDialogo() {
        mostrandoDialogo = false;
        procesarSiguienteDialogo();
    }

    private void actualizarInterfazNavegacion(int posActiva) {
        int colorTextoActivo = Color.parseColor("#1F5A2A");
        int colorTextoInactivo = Color.parseColor("#6B7A5E");

        // Elemento 0: Cesta
        boolean esCesta = (posActiva == 0);
        animarElemento(imgCesta, esCesta);
        tvCesta.setTextColor(esCesta ? colorTextoActivo : colorTextoInactivo);
        tvCesta.getPaint().setFakeBoldText(esCesta);
        lineCesta.setVisibility(esCesta ? View.VISIBLE : View.INVISIBLE);

        // Elemento 1: Productos
        boolean esProductos = (posActiva == 1);
        animarElemento(imgProductos, esProductos);
        tvProductos.setTextColor(esProductos ? colorTextoActivo : colorTextoInactivo);
        tvProductos.getPaint().setFakeBoldText(esProductos);
        lineProductos.setVisibility(esProductos ? View.VISIBLE : View.INVISIBLE);

        // Elemento 2: Noticias
        boolean esNoticias = (posActiva == 2);
        animarElemento(imgNoticias, esNoticias);
        tvNoticias.setTextColor(esNoticias ? colorTextoActivo : colorTextoInactivo);
        tvNoticias.getPaint().setFakeBoldText(esNoticias);
        lineNoticias.setVisibility(esNoticias ? View.VISIBLE : View.INVISIBLE);

        // Elemento 3: Mi Zona
        boolean esZona = (posActiva == 3);
        animarElemento(imgZona, esZona);
        tvZona.setTextColor(esZona ? colorTextoActivo : colorTextoInactivo);
        tvZona.getPaint().setFakeBoldText(esZona);
        lineZona.setVisibility(esZona ? View.VISIBLE : View.INVISIBLE);
    }

    private void animarElemento(View vistaIcono, boolean activo) {
        float escala = activo ? 1.1f : 1.0f;
        float alfa = activo ? 1.0f : 0.7f;

        vistaIcono.animate()
                .scaleX(escala)
                .scaleY(escala)
                .alpha(alfa)
                .setDuration(150)
                .start();
    }
}
