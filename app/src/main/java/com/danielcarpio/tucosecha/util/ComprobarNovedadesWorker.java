package com.danielcarpio.tucosecha.util;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.danielcarpio.tucosecha.MainActivity;
import com.danielcarpio.tucosecha.PedidoDetalleActivity;
import com.danielcarpio.tucosecha.PedidosAdminActivity;
import com.danielcarpio.tucosecha.R;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class ComprobarNovedadesWorker extends Worker {

    public static final String WORK_NAME = "comprobar_novedades_work";
    private static final String TAG = "ComprobarNovedadesWorker";

    private static final String CHANNEL_NOVEDADES = "canal_novedades_huerto";
    private static final String CHANNEL_PEDIDOS = "canal_pedidos";

    private static final AtomicInteger notificationIdCounter = new AtomicInteger(1000);

    public ComprobarNovedadesWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    public static void programarTrabajo(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                ComprobarNovedadesWorker.class, 15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request);

        // Disparar comprobación inmediata al iniciar/loguearse para que salgan en pantalla directamente
        OneTimeWorkRequest oneTimeWork = new OneTimeWorkRequest.Builder(ComprobarNovedadesWorker.class)
                .setConstraints(constraints)
                .build();
        WorkManager.getInstance(context).enqueue(oneTimeWork);
    }

    public static void cancelarTrabajo(Context context, String uid) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
        if (uid != null) {
            context.getSharedPreferences("prefs_notif_data_" + uid, Context.MODE_PRIVATE).edit().clear().apply();
            context.getSharedPreferences("prefs_tucosecha", Context.MODE_PRIVATE).edit().remove("notif_enabled_" + uid).apply();
        }
    }

    @NonNull
    @Override
    public Result doWork() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || GestorSesion.esInvitado()) {
            return Result.success();
        }

        String uid = user.getUid();
        Context context = getApplicationContext();

        SharedPreferences generalPrefs = context.getSharedPreferences("prefs_tucosecha", Context.MODE_PRIVATE);
        boolean enabled = generalPrefs.getBoolean("notif_enabled_" + uid, true);
        if (!enabled) {
            return Result.success();
        }

        SharedPreferences prefs = context.getSharedPreferences("prefs_notif_data_" + uid, Context.MODE_PRIVATE);
        boolean isFirstRun = prefs.getBoolean("is_first_run", true);

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        try {
            // 1. Noticias
            TaskQueryHelper<QuerySnapshot> newsTask = new TaskQueryHelper<>(db.collection("noticias").orderBy("fecha", Query.Direction.DESCENDING).limit(1).get());
            QuerySnapshot newsSnap = newsTask.await();
            if (newsSnap != null && !newsSnap.isEmpty()) {
                DocumentSnapshot doc = newsSnap.getDocuments().get(0);
                String newsId = doc.getId();
                String newsTitle = doc.getString("titulo");

                String lastNewsId = prefs.getString("last_news_id", "");
                if (isFirstRun) {
                    prefs.edit().putString("last_news_id", newsId).apply();
                } else {
                    if (!newsId.equals(lastNewsId)) {
                        prefs.edit().putString("last_news_id", newsId).apply();
                        Intent intent = new Intent(context, MainActivity.class);
                        intent.putExtra("pestana", 2); // Noticias tab
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        mostrarNotificacion(context, CHANNEL_NOVEDADES, "Nueva noticia en el huerto", newsTitle != null ? newsTitle : "Hay una nueva noticia", intent);
                    }
                }
            }

            // 2. Cosecha
            TaskQueryHelper<QuerySnapshot> cosechaTask = new TaskQueryHelper<>(db.collection("cosechas").whereEqualTo("activa", true).limit(1).get());
            QuerySnapshot cosechaSnap = cosechaTask.await();
            if (cosechaSnap != null && !cosechaSnap.isEmpty()) {
                DocumentSnapshot docCosecha = cosechaSnap.getDocuments().get(0);
                String cosechaId = docCosecha.getId();

                String lastCosechaId = prefs.getString("last_cosecha_id", "");
                if (isFirstRun) {
                    prefs.edit().putString("last_cosecha_id", cosechaId).apply();
                } else {
                    if (!cosechaId.equals(lastCosechaId)) {
                        prefs.edit().putString("last_cosecha_id", cosechaId).apply();
                        Intent intent = new Intent(context, MainActivity.class);
                        intent.putExtra("pestana", 0); // Cesta/Huerto tab
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                        mostrarNotificacion(context, CHANNEL_NOVEDADES, "Nueva cosecha", "¡Nueva cosecha disponible! Ya puedes crear tu cesta", intent);
                    }
                }
            }

            // 3. Suscriptor (Pedidos)
            TaskQueryHelper<QuerySnapshot> pedidosTask = new TaskQueryHelper<>(db.collection("pedidos").whereEqualTo("uid", uid).get());
            QuerySnapshot pedidosSnap = pedidosTask.await();
            if (pedidosSnap != null) {
                for (DocumentSnapshot docPedido : pedidosSnap.getDocuments()) {
                    String pedidoId = docPedido.getId();
                    String estado = docPedido.getString("estado");
                    String lastEstado = prefs.getString("order_status_" + pedidoId, null);

                    if (isFirstRun) {
                        if (estado != null) {
                            prefs.edit().putString("order_status_" + pedidoId, estado).apply();
                        }
                    } else {
                        if (lastEstado != null && estado != null && !estado.equalsIgnoreCase(lastEstado)) {
                            prefs.edit().putString("order_status_" + pedidoId, estado).apply();
                            Intent intent = new Intent(context, PedidoDetalleActivity.class);
                            intent.putExtra("pedido_id", pedidoId);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            String mensajeEstado = EstadoPedido.getMensajeEstado(estado);
                            mostrarNotificacion(context, CHANNEL_PEDIDOS, "Actualización de pedido", mensajeEstado, intent);
                        } else if (lastEstado == null && estado != null) {
                            prefs.edit().putString("order_status_" + pedidoId, estado).apply();
                        }
                    }
                }
            }

            // 4. Administrador check
            boolean isAdmin = "dcuzqui@gmail.com".equalsIgnoreCase(user.getEmail());
            if (!isAdmin) {
                try {
                    TaskQueryHelper<DocumentSnapshot> userDocTask = new TaskQueryHelper<>(db.collection("usuarios").document(uid).get());
                    DocumentSnapshot userDoc = userDocTask.await();
                    if (userDoc != null && userDoc.exists()) {
                        String rol = userDoc.getString("rol");
                        isAdmin = "administrador".equalsIgnoreCase(rol) || "hortelano".equalsIgnoreCase(rol);
                    }
                } catch (Exception ignored) {}
            }

            if (isAdmin) {
                TaskQueryHelper<QuerySnapshot> adminPedidosTask = new TaskQueryHelper<>(db.collection("pedidos").whereEqualTo("estado", EstadoPedido.CONFIRMADO).get());
                QuerySnapshot adminPedidosSnap = adminPedidosTask.await();
                if (adminPedidosSnap != null) {
                    int currentConfCount = adminPedidosSnap.size();
                    int lastConfCount = prefs.getInt("last_confirmado_count", -1);
                    if (isFirstRun) {
                        prefs.edit().putInt("last_confirmado_count", currentConfCount).apply();
                    } else {
                        if (lastConfCount >= 0 && currentConfCount > lastConfCount) {
                            Intent intent = new Intent(context, PedidosAdminActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            mostrarNotificacion(context, CHANNEL_PEDIDOS, "Nuevos pedidos", "Tienes " + currentConfCount + " pedidos nuevos por preparar", intent);
                        }
                        prefs.edit().putInt("last_confirmado_count", currentConfCount).apply();
                    }
                }

                TaskQueryHelper<QuerySnapshot> adminCancelTask = new TaskQueryHelper<>(db.collection("pedidos").whereEqualTo("estado", EstadoPedido.CANCELACION_SOLICITADA).get());
                QuerySnapshot adminCancelSnap = adminCancelTask.await();
                if (adminCancelSnap != null) {
                    int currentCancCount = adminCancelSnap.size();
                    int lastCancCount = prefs.getInt("last_cancel_count", -1);
                    if (isFirstRun) {
                        prefs.edit().putInt("last_cancel_count", currentCancCount).apply();
                    } else {
                        if (lastCancCount >= 0 && currentCancCount > lastCancCount) {
                            Intent intent = new Intent(context, PedidosAdminActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            mostrarNotificacion(context, CHANNEL_PEDIDOS, "Cancelaciones", "Solicitud de cancelación pendiente", intent);
                        }
                        prefs.edit().putInt("last_cancel_count", currentCancCount).apply();
                    }
                }
            }

            if (isFirstRun) {
                prefs.edit().putBoolean("is_first_run", false).apply();
            }

            return Result.success();

        } catch (Exception e) {
            Log.e(TAG, "Error en ComprobarNovedadesWorker: " + (e.getMessage() != null ? e.getMessage() : "unknown"), e);
            return Result.retry();
        }
    }

    private void mostrarNotificacion(Context context, String channelId, String title, String message, Intent intent) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager == null) return;

        int notifId = notificationIdCounter.incrementAndGet();

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_cesta)
                .setContentTitle(title)
                .setContentText(message)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        notificationManager.notify(notifId, builder.build());
    }

    private static class TaskQueryHelper<T> {
        private final com.google.android.gms.tasks.Task<T> task;

        public TaskQueryHelper(com.google.android.gms.tasks.Task<T> task) {
            this.task = task;
        }

        public T await() throws Exception {
            return Tasks.await(task, 15, TimeUnit.SECONDS);
        }
    }
}
