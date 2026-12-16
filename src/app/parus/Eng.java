package app.parus;

import android.content.Context;
import android.media.audiofx.LoudnessEnhancer;
import android.net.Uri;
import android.os.Handler;
import android.view.TextureView;
import com.google.android.exoplayer2.*;
import com.google.android.exoplayer2.audio.AudioAttributes;
import com.google.android.exoplayer2.source.*;
import com.google.android.exoplayer2.source.dash.*;
import com.google.android.exoplayer2.source.hls.*;
import com.google.android.exoplayer2.source.smoothstreaming.*;
import com.google.android.exoplayer2.text.*;
import com.google.android.exoplayer2.trackselection.*;
import com.google.android.exoplayer2.upstream.*;
import com.google.android.exoplayer2.video.VideoListener;
import java.io.*;
import java.util.*;

/** Свой движок воспроизведения на ExoPlayer с ускоренной подгрузкой. */
class Eng extends Ctl {
    static final int AUTO = 0, HLS = 1, DASH = 2, SS = 3;
    private final SimpleExoPlayer p; private final DefaultTrackSelector sel; private final Fast fast; private final MediaSource src; private LoudnessEnhancer loud; private int boost, fails; private boolean dead, started; private final Handler hd = new Handler();

    /** Оценка скорости сети по реально полученным байтам: нужна для выбора качества. */
    static class Meter implements BandwidthMeter {
        private long b0 = Fast.bytes.get(), t0 = Fast.busyMs(), est = 0;
        public synchronized long getBitrateEstimate() { long b = Fast.bytes.get() - b0, t = Fast.busyMs() - t0; if (t > 400 && b > 100000) { long now = b * 8000 / t; est = est == 0 ? now : (est * 2 + now) / 3; b0 += b; t0 += t; last = est; } return est > 0 ? est : last; }
        static volatile long last = 3000000;
        public TransferListener getTransferListener() { return null; } public void addEventListener(Handler h, EventListener l) { } public void removeEventListener(EventListener l) { }
    }
    class Src extends BaseDataSource {
        private final boolean man; private Fast.Stream s; private InputStream mem; private Uri u;
        Src(boolean man) { super(true); this.man = man; }
        public long open(DataSpec d) throws IOException {
            u = d.uri; String x = u.toString(); transferInitializing(d); long len;
            if (man || x.startsWith("file:")) {
                String[] f = new String[1]; String t = Net.text(x, hdr, 12 << 20, f); if (f[0] != null) u = Uri.parse(f[0]); if (t.trim().startsWith("#EXTM3U")) try { fast.playlist(Hls.parse(t, u.toString())); } catch (Exception ignored) { }
                byte[] b = t.getBytes("UTF-8"); mem = new ByteArrayInputStream(b); len = b.length;
            } else { try { s = fast.open(x, d.position, d.length == C.LENGTH_UNSET ? -1 : d.length); } catch (EOFException e) { throw new DataSourceException(DataSourceException.POSITION_OUT_OF_RANGE); } len = s.length < 0 ? C.LENGTH_UNSET : s.length; if (s.url != null) u = Uri.parse(s.url); }
            transferStarted(d); return len;
        }
        public int read(byte[] b, int o, int n) throws IOException { if (n == 0) return 0; int r = mem != null ? mem.read(b, o, n) : s.read(b, o, n); if (r < 0) return C.RESULT_END_OF_INPUT; bytesTransferred(r); return r; }
        public Uri getUri() { return u; }
        public void close() { if (s != null || mem != null) { if (s != null) s.close(); s = null; mem = null; transferEnded(); } }
    }
    /** Файл из торрента, который ещё качается: bt:код/номер. */
    static class BtSrc extends BaseDataSource {
        private Uri u; private long at, left; private int i; private Bt.Swarm s; private boolean on; BtSrc() { super(true); }
        public long open(DataSpec d) throws IOException { u = d.uri; transferInitializing(d); String[] x = u.getSchemeSpecificPart().split("/"); s = Bt.live.get(x[0]); if (s == null) s = Bt.known.get(x[0]); i = Integer.parseInt(x[1]); if (s == null || s.meta == null) throw new IOException("Раздача остановлена"); long len = s.meta.files.get(i).len; if (d.position > len) throw new DataSourceException(DataSourceException.POSITION_OUT_OF_RANGE); at = d.position; left = d.length == C.LENGTH_UNSET ? len - at : d.length; on = true; transferStarted(d); return left; }
        public int read(byte[] b, int o, int n) throws IOException { if (n == 0) return 0; if (left == 0) return C.RESULT_END_OF_INPUT; int r = s.read(i, at, b, o, (int) Math.min(n, left)); if (r < 0) return C.RESULT_END_OF_INPUT; at += r; left -= r; bytesTransferred(r); return r; }
        public Uri getUri() { return u; } public void close() { if (on) { on = false; transferEnded(); } }
    }
    private final Net.Hdr hdr;

    Eng(Context c, String url, Uri data, int kind, Net.Hdr h, long at, boolean play) {
        hdr = h == null ? new Net.Hdr() : h; fast = new Fast(hdr); Meter m = new Meter(); sel = new DefaultTrackSelector(new AdaptiveTrackSelection.Factory()); sel.setParameters(sel.buildUponParameters().setPreferredAudioLanguage("ru").build());
        DefaultLoadControl lc = new DefaultLoadControl.Builder().setAllocator(new DefaultAllocator(true, 65536)).setBufferDurationsMs(40000, 120000, 500, 1500).setTargetBufferBytes(48 << 20).setPrioritizeTimeOverSizeThresholds(false).setBackBuffer(15000, true).createDefaultLoadControl();
        p = ExoPlayerFactory.newSimpleInstance(c, new DefaultRenderersFactory(c), sel, lc, null, m); p.setSeekParameters(SeekParameters.CLOSEST_SYNC); p.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.CONTENT_TYPE_MOVIE).build(), true);
        DataSource.Factory f = new DataSource.Factory() { public DataSource createDataSource() { return new Src(false); } }, mf = new DataSource.Factory() { public DataSource createDataSource() { return new Src(true); } };
        if (url != null && url.startsWith("bt:")) src = new ExtractorMediaSource.Factory(new DataSource.Factory() { public DataSource createDataSource() { return new BtSrc(); } }).createMediaSource(Uri.parse(url));
        else if (url != null && (url.startsWith("http") || url.startsWith("file:"))) {
            Uri u = Uri.parse(url); if (kind == HLS) src = new HlsMediaSource.Factory(new HlsDataSourceFactory() { public DataSource createDataSource(int t) { return new Src(t == C.DATA_TYPE_MANIFEST); } }).setAllowChunklessPreparation(true).createMediaSource(u);
            else if (kind == DASH) src = new DashMediaSource.Factory(new DefaultDashChunkSource.Factory(f), mf).createMediaSource(u); else if (kind == SS) src = new SsMediaSource.Factory(new DefaultSsChunkSource.Factory(f), mf).createMediaSource(u); else src = new ExtractorMediaSource.Factory(f).createMediaSource(u);
        } else src = new ExtractorMediaSource.Factory(new DefaultDataSourceFactory(c, "Parus")).createMediaSource(data != null ? data : Uri.fromFile(new File(url)));
        p.addListener(new Player.EventListener() {
            public void onPlayerStateChanged(boolean w, int s) { if (dead) return; if (s == Player.STATE_READY) { fails = 0; started = true; if (boost > 0) boost(boost); } L x = l; if (x == null) return; x.changed(); if (s == Player.STATE_ENDED && l != null) l.ended(); }
            public void onPlayerError(ExoPlaybackException e) { fail(e); }
        });
        p.addVideoListener(new VideoListener() { public void onVideoSizeChanged(int a, int b, int r, float k) { if (dead || a <= 0 || b <= 0) return; Eng.this.w = Math.round(a * k); Eng.this.h = b; if (l != null) l.size(Eng.this.w, Eng.this.h); } });
        p.addTextOutput(new TextOutput() { public void onCues(List<Cue> q) { StringBuilder b = new StringBuilder(); for (Cue x : q) if (x.text != null) b.append(b.length() > 0 ? "\n" : "").append(x.text); if (l != null) l.cues(b.toString()); } });
        p.setPlayWhenReady(play); if (at > 0) p.seekTo(at); p.prepare(src, at <= 0, true);
    }
    private void fail(final ExoPlaybackException e) {
        if (dead) return; Throwable t = e.getCause(); int code = 0; String m = null; for (Throwable x = e; x != null; x = x.getCause()) { if (x instanceof Fast.Bad) code = ((Fast.Bad) x).code; if (x instanceof BehindLiveWindowException) { p.seekToDefaultPosition(); p.prepare(src, false, false); return; } if (x instanceof UnrecognizedInputFormatException) m = "Неизвестный формат видео."; }
        if (e.type == ExoPlaybackException.TYPE_SOURCE && m == null && code != 403 && code != 404 && code != 410 && ++fails <= 3) { hd.postDelayed(new Runnable() { public void run() { if (!dead) p.prepare(src, false, false); } }, 600 * fails); return; }
        if (e.type == ExoPlaybackException.TYPE_RENDERER && ++fails <= 1) { p.prepare(src, false, false); return; }
        if (m == null) m = e.type == ExoPlaybackException.TYPE_RENDERER ? "Телефон не смог показать этот формат." : code == 403 ? "Сайт не отдал видео (403). Ссылка могла устареть." : code == 404 || code == 410 ? "Видео удалено или ссылка устарела." : "Не удалось загрузить видео: " + (t == null ? "" : t.getMessage()); if (l != null) l.error(m);
    }
    boolean playing() { return p.getPlayWhenReady() && p.getPlaybackState() != Player.STATE_ENDED && p.getPlaybackState() != Player.STATE_IDLE; }
    boolean loading() { return p.getPlaybackState() == Player.STATE_BUFFERING; }
    long pos() { return Math.max(0, p.getCurrentPosition()); } long dur() { long d = p.getDuration(); return d == C.TIME_UNSET || p.isCurrentWindowDynamic() ? -1 : d; } long buf() { return p.getBufferedPosition(); }
    void play() { if (p.getPlaybackState() == Player.STATE_ENDED) p.seekTo(0); if (p.getPlaybackState() == Player.STATE_IDLE) p.prepare(src, false, false); p.setPlayWhenReady(true); } void pause() { p.setPlayWhenReady(false); }
    void seek(long ms) { p.seekTo(Math.max(0, ms)); } void speed(float f) { p.setPlaybackParameters(new PlaybackParameters(f)); } void loop(boolean b) { p.setRepeatMode(b ? Player.REPEAT_MODE_ONE : Player.REPEAT_MODE_OFF); }
    void boost(int pct) { boost = pct; try { if (loud == null && pct > 0 && p.getAudioSessionId() != 0) loud = new LoudnessEnhancer(p.getAudioSessionId()); if (loud != null) { loud.setTargetGain(pct * 15); loud.setEnabled(pct > 0); } } catch (Exception ignored) { } }
    void attach(TextureView v) { p.setVideoTextureView(v); }

    private int rend(int kind) { MappingTrackSelector.MappedTrackInfo i = sel.getCurrentMappedTrackInfo(); int t = kind == VIDEO ? C.TRACK_TYPE_VIDEO : kind == AUDIO ? C.TRACK_TYPE_AUDIO : C.TRACK_TYPE_TEXT; if (i != null) for (int r = 0; r < i.getRendererCount(); r++) if (i.getRendererType(r) == t && i.getTrackGroups(r).length > 0) return r; return -1; }
    @Override ArrayList<Opt> opts(int kind) {
        ArrayList<Opt> o = new ArrayList<Opt>(); int r = rend(kind); if (r < 0) return o; TrackGroupArray g = sel.getCurrentMappedTrackInfo().getTrackGroups(r); DefaultTrackSelector.Parameters pr = sel.getParameters(); DefaultTrackSelector.SelectionOverride ov = pr.hasSelectionOverride(r, g) ? pr.getSelectionOverride(r, g) : null; TrackSelection cur = p.getCurrentTrackSelections().get(r); HashSet<String> seen = new HashSet<String>(); int n = 0;
        for (int a = 0; a < g.length; a++) for (int b = 0; b < g.get(a).length; b++) {
            if (sel.getCurrentMappedTrackInfo().getTrackSupport(r, a, b) != RendererCapabilities.FORMAT_HANDLED) continue; Format f = g.get(a).getFormat(b); n++; String s; boolean on = ov != null ? ov.groupIndex == a && ov.containsTrack(b) : kind != VIDEO && cur != null && cur.getSelectedFormat() == f;
            if (kind == VIDEO) { int q = Math.min(f.width, f.height); s = q > 0 ? q + "p" : f.bitrate > 0 ? f.bitrate / 1000 + " кбит/с" : "Видео " + n; } else { String lg = f.language == null || f.language.equals("und") ? "" : new Locale(f.language).getDisplayLanguage(new Locale("ru")); s = f.label != null ? f.label : !lg.isEmpty() ? lg : (kind == AUDIO ? "Дорожка " : "Субтитры ") + n; if (kind == AUDIO && f.label != null && !lg.isEmpty() && !f.label.toLowerCase().contains(lg)) s += " · " + lg; }
            if (kind != VIDEO) { String z = s; for (int k = 2; !seen.add(z); k++) z = s + " " + k; s = z; } else if (!seen.add(s)) continue; o.add(new Opt(s, new int[]{a, b}, on));
        }
        if (kind == VIDEO) { Collections.sort(o, new Comparator<Opt>() { int v(Opt x) { try { return Integer.parseInt(x.label.replaceAll("\\D", "")); } catch (Exception e) { return 0; } } public int compare(Opt x, Opt y) { return v(y) - v(x); } }); if (o.size() > 1) o.add(0, new Opt("Авто", null, ov == null)); }
        if (kind == TEXT && o.size() > 0) { boolean any = false; for (Opt x : o) any |= x.on; o.add(0, new Opt("Выключить", null, !any)); } return o;
    }
    @Override void choose(int kind, Opt o) { int r = rend(kind); if (r < 0) return; TrackGroupArray g = sel.getCurrentMappedTrackInfo().getTrackGroups(r); DefaultTrackSelector.ParametersBuilder b = sel.buildUponParameters().clearSelectionOverrides(r); if (o.tag != null) { int[] t = (int[]) o.tag; b.setRendererDisabled(r, false).setSelectionOverride(r, g, new DefaultTrackSelector.SelectionOverride(t[0], t[1])); } else if (kind == TEXT) b.setRendererDisabled(r, true); sel.setParameters(b); if (kind == TEXT && o.tag == null && l != null) l.cues(""); }
    void release() { if (dead) return; dead = true; l = null; hd.removeCallbacksAndMessages(null); if (loud != null) try { loud.release(); } catch (Exception ignored) { } p.release(); new Thread() { public void run() { fast.close(); } }.start(); }
}
