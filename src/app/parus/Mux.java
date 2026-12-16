package app.parus;

import android.media.*;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.*;

/** Перекладывает видео и звук в mp4 без перекодирования. */
class Mux implements Loader.Muxer {
    public File mux(File video, File audio, File out) throws Exception {
        if (!P.b("dMux") && audio == null) return null;
        ArrayList<MediaExtractor> ex = new ArrayList<MediaExtractor>(); MediaMuxer m = null; boolean ok = false;
        try {
            m = new MediaMuxer(out.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); ArrayList<Integer> dst = new ArrayList<Integer>();
            boolean hasV = false, hasA = false; int max = 2 << 20;
            for (File f : audio == null ? new File[]{video} : new File[]{video, audio}) {
                MediaExtractor p = new MediaExtractor(); p.setDataSource(f.getPath());
                for (int i = 0; i < p.getTrackCount(); i++) {
                    MediaFormat mf = p.getTrackFormat(i); String mime = mf.getString(MediaFormat.KEY_MIME); boolean v = mime.startsWith("video/"), a = mime.startsWith("audio/");
                    if (!(v && !hasV && f == video) && !(a && !hasA && (audio == null || f == audio))) continue;
                    MediaExtractor e = new MediaExtractor(); e.setDataSource(f.getPath()); e.selectTrack(i); ex.add(e); dst.add(m.addTrack(mf)); if (v) hasV = true; else hasA = true;
                    if (mf.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) max = Math.max(max, mf.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE));
                }
                p.release();
            }
            if (ex.isEmpty() || (audio != null && !(hasA && hasV))) return null;
            m.start(); ByteBuffer b = ByteBuffer.allocateDirect(max); MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            long base = Long.MAX_VALUE; for (MediaExtractor e : ex) if (e.getSampleTime() >= 0) base = Math.min(base, e.getSampleTime());
            // звук в отдельном плейлисте может иметь своё начало отсчёта
            long[] off = new long[ex.size()]; for (int i = 0; i < off.length; i++) off[i] = audio != null && Math.abs(ex.get(i).getSampleTime() - base) > 5000000L ? ex.get(i).getSampleTime() : base;
            long n = 0;
            while (true) {
                int k = -1; long best = Long.MAX_VALUE;
                for (int i = 0; i < ex.size(); i++) { long t = ex.get(i).getSampleTime(); if (t >= 0 && t - off[i] < best) { best = t - off[i]; k = i; } }
                if (k < 0) break; MediaExtractor e = ex.get(k); b.clear(); int sz = e.readSampleData(b, 0); if (sz < 0) { e.unselectTrack(e.getSampleTrackIndex()); continue; }
                bi.set(0, sz, Math.max(0, best), (e.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0 ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0); m.writeSampleData(dst.get(k), b, bi); e.advance(); n++;
            }
            m.stop(); ok = n > 0 && out.length() > video.length() / 3; return ok ? out : null;
        } finally { for (MediaExtractor e : ex) e.release(); if (m != null) try { m.release(); } catch (Exception ignored) { } if (!ok) out.delete(); }
    }
}
