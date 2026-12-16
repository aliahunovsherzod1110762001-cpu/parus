package app.parus;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.*;

/** Держит загрузки и фоновое воспроизведение живыми. */
public class WorkService extends Service {
    static WorkService me; static boolean playing, main; static String playTitle = ""; private final Handler h = new Handler(Looper.getMainLooper()); private PowerManager.WakeLock wl; private static boolean chan;
    static void start(Context c) { Intent i = new Intent(c, WorkService.class); if (Ref.callOn(Context.class, c, "startForegroundService", new Class[]{Intent.class}, i) == null) try { c.startService(i); } catch (Exception ignored) { } }
    static void kick() { App.ui.post(new Runnable() { public void run() { if (me != null) me.tick(); else if (Dm.waiting() > 0) start(App.me); } }); }

    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onCreate() { me = this; channels(this); wl = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "parus:work"); wl.setReferenceCounted(false); }
    static void channels(Context c) {
        if (chan) return; chan = true; NotificationManager m = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel a = new NotificationChannel("dl", "Загрузка файлов", 2), b = new NotificationChannel("done", "Готовые загрузки", 3); a.setShowBadge(false); b.setSound(null, null);
        Ref.callOn(NotificationManager.class, m, "createNotificationChannel", new Class[]{NotificationChannel.class}, a); Ref.callOn(NotificationManager.class, m, "createNotificationChannel", new Class[]{NotificationChannel.class}, b);
    }
    static Notification.Builder nb(Context c, String ch) { Notification.Builder b = new Notification.Builder(c); Ref.call(b, "setChannelId", new Class[]{String.class}, ch); return b.setSmallIcon(R.drawable.ic_note).setColor(0xFF0B6FB8); }

    @Override public int onStartCommand(Intent i, int f, int id) {
        me = this; startForeground(1, note());
        String a = i == null ? null : i.getStringExtra("act");
        if ("add".equals(a)) Dm.add(i);
        else if ("pauseAll".equals(a)) for (Loader.Task t : Dm.all()) Dm.pause(t);
        else if ("stopPlay".equals(a)) { if (main) { if (MainActivity.me != null) MainActivity.me.inl.close(); } else if (PlayerActivity.me != null) PlayerActivity.me.finishAll(); playing = false; }
        tick(); return START_NOT_STICKY;
    }
    private final Runnable loop = new Runnable() { public void run() { tick(); } };
    void tick() {
        h.removeCallbacks(loop); int run = Dm.pump();
        if (run == 0 && !playing && (Dm.waiting() == 0 || !P.b("dWifi"))) { if (wl.isHeld()) wl.release(); stopForeground(true); stopSelf(); me = null; return; }
        if (!wl.isHeld()) wl.acquire(6 * 3600000L);
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(1, note()); h.postDelayed(loop, run > 0 ? 1000 : 5000);
    }
    private Notification note() {
        int n = 0, pct = 0, known = 0; long sp = 0; Loader.Task one = null;
        for (Loader.Task t : Dm.all()) if (t.active) { n++; sp += t.speed; one = t; if (t.percent() >= 0) { pct += t.percent(); known++; } }
        Notification.Builder b = nb(this, "dl").setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false);
        int F = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        if (n == 0 && playing) {
            return b.setContentTitle(playTitle).setContentText("Играет в фоне").setContentIntent(PendingIntent.getActivity(this, 3, new Intent(this, main ? MainActivity.class : PlayerActivity.class).putExtra("back", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), F))
                    .addAction(new Notification.Action.Builder(null, "Остановить", PendingIntent.getService(this, 4, new Intent(this, WorkService.class).putExtra("act", "stopPlay"), F)).build()).build();
        }
        b.setContentIntent(PendingIntent.getActivity(this, 1, new Intent(this, DownloadsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), F));
        if (n == 0) return b.setContentTitle("Загрузки").setContentText(Dm.waiting() > 0 ? "Ждём Wi-Fi" : "Подготовка").build();
        b.setContentTitle(n == 1 ? one.name : "Загружается файлов: " + n).setContentText((one.muxing && n == 1 ? "Сборка файла" : (known > 0 ? pct / known + "% · " : "") + Ui.size(sp) + "/с")).setProgress(100, known > 0 ? pct / known : 0, known == 0);
        return b.addAction(new Notification.Action.Builder(null, "Пауза", PendingIntent.getService(this, 2, new Intent(this, WorkService.class).putExtra("act", "pauseAll"), F)).build()).build();
    }
    static void done(final Loader.Task t) {
        if (!P.b("dNotify")) return; final Context c = App.me; channels(c);
        Notification.Builder b = nb(c, "done").setAutoCancel(true).setContentTitle(t.secret ? "Загрузка завершена" : t.name).setContentText("Загружено, " + Ui.size(t.done)).setContentIntent(PendingIntent.getActivity(c, (int) t.id, new Intent(c, DownloadsActivity.class).putExtra("open", t.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        ((NotificationManager) c.getSystemService(NOTIFICATION_SERVICE)).notify((int) (t.id % 1000000) + 10, b.build());
    }
    @Override public void onDestroy() { h.removeCallbacks(loop); if (wl != null && wl.isHeld()) wl.release(); if (me == this) me = null; }
}
