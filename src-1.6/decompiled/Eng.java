package app.parus;

import android.content.Context;
import android.media.audiofx.LoudnessEnhancer;
import android.net.Uri;
import android.os.Handler;
import android.view.TextureView;
import app.parus.Bt;
import app.parus.Ctl;
import app.parus.Fast;
import app.parus.Net;
import com.google.android.exoplayer2.C;
import com.google.android.exoplayer2.DefaultLoadControl;
import com.google.android.exoplayer2.DefaultRenderersFactory;
import com.google.android.exoplayer2.ExoPlaybackException;
import com.google.android.exoplayer2.ExoPlayerFactory;
import com.google.android.exoplayer2.Format;
import com.google.android.exoplayer2.PlaybackParameters;
import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.SeekParameters;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.audio.AudioAttributes;
import com.google.android.exoplayer2.drm.DrmSessionManager;
import com.google.android.exoplayer2.drm.FrameworkMediaCrypto;
import com.google.android.exoplayer2.source.BehindLiveWindowException;
import com.google.android.exoplayer2.source.ExtractorMediaSource;
import com.google.android.exoplayer2.source.MediaSource;
import com.google.android.exoplayer2.source.TrackGroupArray;
import com.google.android.exoplayer2.source.UnrecognizedInputFormatException;
import com.google.android.exoplayer2.source.dash.DashMediaSource;
import com.google.android.exoplayer2.source.dash.DefaultDashChunkSource;
import com.google.android.exoplayer2.source.hls.HlsDataSourceFactory;
import com.google.android.exoplayer2.source.hls.HlsMediaSource;
import com.google.android.exoplayer2.source.smoothstreaming.DefaultSsChunkSource;
import com.google.android.exoplayer2.source.smoothstreaming.SsMediaSource;
import com.google.android.exoplayer2.text.Cue;
import com.google.android.exoplayer2.text.TextOutput;
import com.google.android.exoplayer2.text.ttml.TtmlNode;
import com.google.android.exoplayer2.trackselection.AdaptiveTrackSelection;
import com.google.android.exoplayer2.trackselection.DefaultTrackSelector;
import com.google.android.exoplayer2.trackselection.MappingTrackSelector;
import com.google.android.exoplayer2.trackselection.TrackSelection;
import com.google.android.exoplayer2.upstream.BandwidthMeter;
import com.google.android.exoplayer2.upstream.BaseDataSource;
import com.google.android.exoplayer2.upstream.DataSource;
import com.google.android.exoplayer2.upstream.DataSourceException;
import com.google.android.exoplayer2.upstream.DataSpec;
import com.google.android.exoplayer2.upstream.DefaultAllocator;
import com.google.android.exoplayer2.upstream.DefaultDataSourceFactory;
import com.google.android.exoplayer2.upstream.TransferListener;
import com.google.android.exoplayer2.video.VideoListener;
import java.io.ByteArrayInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/* loaded from: /tmp/w/classes.dex */
class Eng extends Ctl {
    static final int AUTO = 0;
    static final int DASH = 2;
    static final int HLS = 1;
    static final int SS = 3;
    private boolean again;
    private int boost;
    private boolean dead;
    private int fails;
    private final Fast fast;
    private final Handler hd = new Handler();
    private final Net.Hdr hdr;
    private LoudnessEnhancer loud;
    private final SimpleExoPlayer p;
    private final DefaultTrackSelector sel;
    private final MediaSource src;
    boolean started;
    private final String url0;

    static class Meter implements BandwidthMeter {
        static volatile long last = 3000000;
        private long b0 = Fast.bytes.get();
        private long t0 = Fast.busyMs();
        private long est = 0;

        Meter() {
        }

        @Override // com.google.android.exoplayer2.upstream.BandwidthMeter
        public synchronized long getBitrateEstimate() {
            long j = Fast.bytes.get() - this.b0;
            long busyMs = Fast.busyMs() - this.t0;
            if (busyMs > 400 && j > 100000) {
                long j2 = (8000 * j) / busyMs;
                if (this.est != 0) {
                    j2 = (j2 + (this.est * 2)) / 3;
                }
                this.est = j2;
                this.b0 += j;
                this.t0 += busyMs;
                last = this.est;
            }
            return this.est > 0 ? this.est : last;
        }

        @Override // com.google.android.exoplayer2.upstream.BandwidthMeter
        public void addEventListener(Handler handler, BandwidthMeter.EventListener eventListener) {
        }

        @Override // com.google.android.exoplayer2.upstream.BandwidthMeter
        public TransferListener getTransferListener() {
            return null;
        }

        @Override // com.google.android.exoplayer2.upstream.BandwidthMeter
        public void removeEventListener(BandwidthMeter.EventListener eventListener) {
        }
    }

    class Src extends BaseDataSource {
        private final boolean man;
        private InputStream mem;
        private Fast.Stream s;
        private Uri u;

        Src(boolean z) {
            super(true);
            this.man = z;
        }

        @Override // com.google.android.exoplayer2.upstream.DataSource
        public long open(DataSpec dataSpec) throws IOException {
            long length;
            this.u = dataSpec.uri;
            String uri = this.u.toString();
            transferInitializing(dataSpec);
            if (this.man || uri.startsWith("file:")) {
                String[] strArr = new String[1];
                String text = Net.text(uri, Eng.this.hdr, 12582912, strArr);
                if (strArr[0] != null) {
                    this.u = Uri.parse(strArr[0]);
                }
                if (text.trim().startsWith("#EXTM3U")) {
                    try {
                        Eng.this.fast.playlist(Hls.parse(text, this.u.toString()));
                    } catch (Exception e) {
                    }
                }
                byte[] bytes = text.getBytes(C.UTF8_NAME);
                this.mem = new ByteArrayInputStream(bytes);
                length = bytes.length;
            } else {
                try {
                    this.s = Eng.this.fast.open(uri, dataSpec.position, dataSpec.length == -1 ? -1L : dataSpec.length);
                    length = this.s.length < 0 ? -1L : this.s.length;
                    if (this.s.url != null) {
                        this.u = Uri.parse(this.s.url);
                    }
                } catch (EOFException e2) {
                    throw new DataSourceException(0);
                }
            }
            transferStarted(dataSpec);
            return length;
        }

        @Override // com.google.android.exoplayer2.upstream.DataSource
        public int read(byte[] bArr, int i, int i2) throws IOException {
            if (i2 == 0) {
                return 0;
            }
            int read = this.mem != null ? this.mem.read(bArr, i, i2) : this.s.read(bArr, i, i2);
            if (read < 0) {
                return -1;
            }
            bytesTransferred(read);
            return read;
        }

        @Override // com.google.android.exoplayer2.upstream.DataSource
        public Uri getUri() {
            return this.u;
        }

        @Override // com.google.android.exoplayer2.upstream.DataSource
        public void close() {
            if (this.s == null && this.mem == null) {
                return;
            }
            if (this.s != null) {
                this.s.close();
            }
            this.s = null;
            this.mem = null;
            transferEnded();
        }
    }

    static class BtSrc extends BaseDataSource {
        private long at;
        private int i;
        private long left;
        private boolean on;
        private Bt.Swarm s;
        private Uri u;

        BtSrc() {
            super(true);
        }

        @Override // com.google.android.exoplayer2.upstream.DataSource
        public long open(DataSpec dataSpec) throws IOException {
            this.u = dataSpec.uri;
            transferInitializing(dataSpec);
            String[] split = this.u.getSchemeSpecificPart().split("/");
            this.s = Bt.live.get(split[0]);
            if (this.s == null) {
                this.s = Bt.known.get(split[0]);
            }
            this.i = Integer.parseInt(split[1]);
            if (this.s == null || this.s.meta == null) {
                throw new IOException("Раздача остановлена");
            }
            long j = this.s.meta.files.get(this.i).len;
            if (dataSpec.position > j) {
                throw new DataSourceException(0);
            }
            this.at = dataSpec.position;
            this.left = dataSpec.length == -1 ? j - this.at : dataSpec.length;
            this.on = true;
            transferStarted(dataSpec);
            return this.left;
        }

        @Override // com.google.android.exoplayer2.upstream.DataSource
        public int read(byte[] bArr, int i, int i2) throws IOException {
            int read;
            if (i2 == 0) {
                return 0;
            }
            if (this.left != 0 && (read = this.s.read(this.i, this.at, bArr, i, (int) Math.min(i2, this.left))) >= 0) {
                this.at += read;
                this.left -= read;
                bytesTransferred(read);
                return read;
            }
            return -1;
        }

        @Override // com.google.android.exoplayer2.upstream.DataSource
        public void close() {
            if (this.on) {
                this.on = false;
                transferEnded();
            }
        }

        @Override // com.google.android.exoplayer2.upstream.DataSource
        public Uri getUri() {
            return this.u;
        }
    }

    Eng(Context context, String str, Uri uri, int i, Net.Hdr hdr, long j, boolean z) {
        this.url0 = str;
        this.hdr = hdr == null ? new Net.Hdr() : hdr;
        this.fast = new Fast(this.hdr);
        Meter meter = new Meter();
        this.sel = new DefaultTrackSelector(new AdaptiveTrackSelection.Factory());
        this.sel.setParameters(this.sel.buildUponParameters().setPreferredAudioLanguage("ru").build());
        this.p = ExoPlayerFactory.newSimpleInstance(context, new DefaultRenderersFactory(context), this.sel, new DefaultLoadControl.Builder().setAllocator(new DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE)).setBufferDurationsMs(40000, 120000, 500, 1500).setTargetBufferBytes(50331648).setPrioritizeTimeOverSizeThresholds(false).setBackBuffer(DefaultLoadControl.DEFAULT_MIN_BUFFER_MS, true).createDefaultLoadControl(), (DrmSessionManager<FrameworkMediaCrypto>) null, meter);
        this.p.setSeekParameters(SeekParameters.CLOSEST_SYNC);
        this.p.setAudioAttributes(new AudioAttributes.Builder().setUsage(1).setContentType(3).build(), true);
        DataSource.Factory factory = new DataSource.Factory() { // from class: app.parus.Eng.1
            @Override // com.google.android.exoplayer2.upstream.DataSource.Factory
            public DataSource createDataSource() {
                return Eng.this.new Src(false);
            }
        };
        DataSource.Factory factory2 = new DataSource.Factory() { // from class: app.parus.Eng.2
            @Override // com.google.android.exoplayer2.upstream.DataSource.Factory
            public DataSource createDataSource() {
                return Eng.this.new Src(true);
            }
        };
        if (str != null && str.startsWith("bt:")) {
            this.src = new ExtractorMediaSource.Factory(new DataSource.Factory() { // from class: app.parus.Eng.3
                @Override // com.google.android.exoplayer2.upstream.DataSource.Factory
                public DataSource createDataSource() {
                    return new BtSrc();
                }
            }).createMediaSource(Uri.parse(str));
        } else if (str == null || !(str.startsWith("http") || str.startsWith("file:"))) {
            this.src = new ExtractorMediaSource.Factory(new DefaultDataSourceFactory(context, "Parus")).createMediaSource(uri == null ? Uri.fromFile(new File(str)) : uri);
        } else {
            Uri parse = Uri.parse(str);
            if (i == 1) {
                this.src = new HlsMediaSource.Factory(new HlsDataSourceFactory() { // from class: app.parus.Eng.4
                    @Override // com.google.android.exoplayer2.source.hls.HlsDataSourceFactory
                    public DataSource createDataSource(int i2) {
                        return Eng.this.new Src(i2 == 4);
                    }
                }).setAllowChunklessPreparation(true).createMediaSource(parse);
            } else if (i == 2) {
                this.src = new DashMediaSource.Factory(new DefaultDashChunkSource.Factory(factory), factory2).createMediaSource(parse);
            } else if (i == 3) {
                this.src = new SsMediaSource.Factory(new DefaultSsChunkSource.Factory(factory), factory2).createMediaSource(parse);
            } else {
                this.src = new ExtractorMediaSource.Factory(factory).createMediaSource(parse);
            }
        }
        this.p.addListener(new Player.EventListener() { // from class: app.parus.Eng.5
            @Override // com.google.android.exoplayer2.Player.EventListener
            public void onPlayerStateChanged(boolean z2, int i2) {
                if (Eng.this.dead) {
                    return;
                }
                if (i2 == 3) {
                    Eng.this.fails = 0;
                    Eng.this.started = true;
                    if (Eng.this.boost > 0) {
                        Eng.this.boost(Eng.this.boost);
                    }
                }
                Ctl.L l = Eng.this.l;
                if (l != null) {
                    l.changed();
                    if (i2 != 4 || Eng.this.l == null) {
                        return;
                    }
                    Eng.this.l.ended();
                }
            }

            @Override // com.google.android.exoplayer2.Player.EventListener
            public void onPlayerError(ExoPlaybackException exoPlaybackException) {
                Eng.this.fail(exoPlaybackException);
            }
        });
        this.p.addVideoListener(new VideoListener() { // from class: app.parus.Eng.6
            @Override // com.google.android.exoplayer2.video.VideoListener
            public void onVideoSizeChanged(int i2, int i3, int i4, float f) {
                if (Eng.this.dead || i2 <= 0 || i3 <= 0) {
                    return;
                }
                Eng.this.w = Math.round(i2 * f);
                Eng.this.h = i3;
                if (Eng.this.l != null) {
                    Eng.this.l.size(Eng.this.w, Eng.this.h);
                }
            }
        });
        this.p.addTextOutput(new TextOutput() { // from class: app.parus.Eng.7
            @Override // com.google.android.exoplayer2.text.TextOutput
            public void onCues(List<Cue> list) {
                StringBuilder sb = new StringBuilder();
                for (Cue cue : list) {
                    if (cue.text != null) {
                        sb.append(sb.length() > 0 ? "\n" : TtmlNode.ANONYMOUS_REGION_ID).append(cue.text);
                    }
                }
                if (Eng.this.l != null) {
                    Eng.this.l.cues(sb.toString());
                }
            }
        });
        this.p.setPlayWhenReady(z);
        if (j > 0) {
            this.p.seekTo(j);
        }
        this.p.prepare(this.src, j <= 0, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fail(ExoPlaybackException exoPlaybackException) {
        String str;
        if (!this.dead) {
            Throwable cause = exoPlaybackException.getCause();
            String str2 = null;
            int i = 0;
            for (Throwable th = exoPlaybackException; th != null; th = th.getCause()) {
                if (th instanceof Fast.Bad) {
                    i = ((Fast.Bad) th).code;
                }
                if (th instanceof BehindLiveWindowException) {
                    this.p.seekToDefaultPosition();
                    this.p.prepare(this.src, false, false);
                    return;
                } else {
                    if (th instanceof UnrecognizedInputFormatException) {
                        str2 = "Неизвестный формат видео.";
                    }
                }
            }
            if (exoPlaybackException.type != 0 || str2 != null || i == 0 || this.again || this.url0 == null || !Fast.alone(this.url0)) {
                if (exoPlaybackException.type == 0 && str2 == null && i != 403 && i != 404 && i != 410) {
                    int i2 = this.fails + 1;
                    this.fails = i2;
                    if (i2 <= 3) {
                        this.hd.postDelayed(new Runnable() { // from class: app.parus.Eng.8
                            @Override // java.lang.Runnable
                            public void run() {
                                if (Eng.this.dead) {
                                    return;
                                }
                                Eng.this.p.prepare(Eng.this.src, false, false);
                            }
                        }, this.fails * 600);
                        return;
                    }
                }
                if (exoPlaybackException.type == 1) {
                    int i3 = this.fails + 1;
                    this.fails = i3;
                    if (i3 <= 1) {
                        this.p.prepare(this.src, false, false);
                        return;
                    }
                }
                if (str2 != null) {
                    str = str2;
                } else if (exoPlaybackException.type == 1) {
                    str = "Телефон не смог показать этот формат.";
                } else if (i == 403) {
                    str = "Сайт не отдал видео (403). Ссылка могла устареть.";
                } else if (i == 404 || i == 410) {
                    str = "Видео удалено или ссылка устарела.";
                } else {
                    str = "Не удалось загрузить видео: " + (cause == null ? TtmlNode.ANONYMOUS_REGION_ID : cause.getMessage());
                }
                if (this.l != null) {
                    this.l.error(str);
                    return;
                }
                return;
            }
            this.again = true;
            this.p.prepare(this.src, false, false);
        }
    }

    @Override // app.parus.Ctl
    boolean playing() {
        return (!this.p.getPlayWhenReady() || this.p.getPlaybackState() == 4 || this.p.getPlaybackState() == 1) ? false : true;
    }

    @Override // app.parus.Ctl
    boolean loading() {
        return this.p.getPlaybackState() == 2;
    }

    @Override // app.parus.Ctl
    long buf() {
        return this.p.getBufferedPosition();
    }

    @Override // app.parus.Ctl
    long dur() {
        long duration = this.p.getDuration();
        if (duration == C.TIME_UNSET || this.p.isCurrentWindowDynamic()) {
            return -1L;
        }
        return duration;
    }

    @Override // app.parus.Ctl
    long pos() {
        return Math.max(0L, this.p.getCurrentPosition());
    }

    @Override // app.parus.Ctl
    void pause() {
        this.p.setPlayWhenReady(false);
    }

    @Override // app.parus.Ctl
    void play() {
        if (this.p.getPlaybackState() == 4) {
            this.p.seekTo(0L);
        }
        if (this.p.getPlaybackState() == 1) {
            this.p.prepare(this.src, false, false);
        }
        this.p.setPlayWhenReady(true);
    }

    @Override // app.parus.Ctl
    void loop(boolean z) {
        this.p.setRepeatMode(z ? 1 : 0);
    }

    @Override // app.parus.Ctl
    void seek(long j) {
        this.p.seekTo(Math.max(0L, j));
    }

    @Override // app.parus.Ctl
    void speed(float f) {
        this.p.setPlaybackParameters(new PlaybackParameters(f));
    }

    @Override // app.parus.Ctl
    void boost(int i) {
        this.boost = i;
        try {
            if (this.loud == null && i > 0 && this.p.getAudioSessionId() != 0) {
                this.loud = new LoudnessEnhancer(this.p.getAudioSessionId());
            }
            if (this.loud != null) {
                this.loud.setTargetGain(i * 15);
                this.loud.setEnabled(i > 0);
            }
        } catch (Exception e) {
        }
    }

    @Override // app.parus.Ctl
    void attach(TextureView textureView) {
        this.p.setVideoTextureView(textureView);
    }

    private int rend(int i) {
        MappingTrackSelector.MappedTrackInfo currentMappedTrackInfo = this.sel.getCurrentMappedTrackInfo();
        int i2 = i == 0 ? 2 : i == 1 ? 1 : 3;
        if (currentMappedTrackInfo != null) {
            for (int i3 = 0; i3 < currentMappedTrackInfo.getRendererCount(); i3++) {
                if (currentMappedTrackInfo.getRendererType(i3) == i2 && currentMappedTrackInfo.getTrackGroups(i3).length > 0) {
                    return i3;
                }
            }
        }
        return -1;
    }

    @Override // app.parus.Ctl
    ArrayList<Ctl.Opt> opts(int i) {
        boolean z;
        boolean z2;
        String str;
        String str2;
        String str3;
        ArrayList<Ctl.Opt> arrayList = new ArrayList<>();
        int rend = rend(i);
        if (rend < 0) {
            return arrayList;
        }
        TrackGroupArray trackGroups = this.sel.getCurrentMappedTrackInfo().getTrackGroups(rend);
        DefaultTrackSelector.Parameters parameters = this.sel.getParameters();
        DefaultTrackSelector.SelectionOverride selectionOverride = parameters.hasSelectionOverride(rend, trackGroups) ? parameters.getSelectionOverride(rend, trackGroups) : null;
        TrackSelection trackSelection = this.p.getCurrentTrackSelections().get(rend);
        HashSet hashSet = new HashSet();
        int i2 = 0;
        int i3 = 0;
        while (i3 < trackGroups.length) {
            for (int i4 = 0; i4 < trackGroups.get(i3).length; i4++) {
                if (this.sel.getCurrentMappedTrackInfo().getTrackSupport(rend, i3, i4) == 4) {
                    Format format = trackGroups.get(i3).getFormat(i4);
                    int i5 = i2 + 1;
                    if (selectionOverride != null) {
                        z2 = selectionOverride.groupIndex == i3 && selectionOverride.containsTrack(i4);
                    } else {
                        z2 = (i == 0 || trackSelection == null || trackSelection.getSelectedFormat() != format) ? false : true;
                    }
                    if (i == 0) {
                        int min = Math.min(format.width, format.height);
                        if (min > 0) {
                            str3 = min + TtmlNode.TAG_P;
                        } else {
                            str3 = format.bitrate > 0 ? (format.bitrate / 1000) + " кбит/с" : "Видео " + i5;
                        }
                        str = str3;
                    } else {
                        String displayLanguage = (format.language == null || format.language.equals(C.LANGUAGE_UNDETERMINED)) ? TtmlNode.ANONYMOUS_REGION_ID : new Locale(format.language).getDisplayLanguage(new Locale("ru"));
                        if (format.label != null) {
                            str = format.label;
                        } else if (displayLanguage.isEmpty()) {
                            str = (i == 1 ? "Дорожка " : "Субтитры ") + i5;
                        } else {
                            str = displayLanguage;
                        }
                        if (i == 1 && format.label != null && !displayLanguage.isEmpty() && !format.label.toLowerCase().contains(displayLanguage)) {
                            str = str + " · " + displayLanguage;
                        }
                    }
                    if (i != 0) {
                        int i6 = 2;
                        str2 = str;
                        while (!hashSet.add(str2)) {
                            str2 = str + " " + i6;
                            i6++;
                        }
                    } else if (hashSet.add(str)) {
                        str2 = str;
                    } else {
                        i2 = i5;
                    }
                    arrayList.add(new Ctl.Opt(str2, new int[]{i3, i4}, z2));
                    i2 = i5;
                }
            }
            i3++;
        }
        if (i == 0) {
            Collections.sort(arrayList, new Comparator<Ctl.Opt>() { // from class: app.parus.Eng.9
                @Override // java.util.Comparator
                public int compare(Ctl.Opt opt, Ctl.Opt opt2) {
                    return v(opt2) - v(opt);
                }

                int v(Ctl.Opt opt) {
                    try {
                        return Integer.parseInt(opt.label.replaceAll("\\D", TtmlNode.ANONYMOUS_REGION_ID));
                    } catch (Exception e) {
                        return 0;
                    }
                }
            });
            if (arrayList.size() > 1) {
                arrayList.add(0, new Ctl.Opt("Авто", null, selectionOverride == null));
            }
        }
        if (i == 2 && arrayList.size() > 0) {
            boolean z3 = false;
            Iterator<Ctl.Opt> it = arrayList.iterator();
            while (true) {
                z = z3;
                if (!it.hasNext()) {
                    break;
                }
                z3 = it.next().on | z;
            }
            arrayList.add(0, new Ctl.Opt("Выключить", null, !z));
        }
        return arrayList;
    }

    @Override // app.parus.Ctl
    void choose(int i, Ctl.Opt opt) {
        int rend = rend(i);
        if (rend < 0) {
            return;
        }
        TrackGroupArray trackGroups = this.sel.getCurrentMappedTrackInfo().getTrackGroups(rend);
        DefaultTrackSelector.ParametersBuilder clearSelectionOverrides = this.sel.buildUponParameters().clearSelectionOverrides(rend);
        if (opt.tag != null) {
            int[] iArr = (int[]) opt.tag;
            clearSelectionOverrides.setRendererDisabled(rend, false).setSelectionOverride(rend, trackGroups, new DefaultTrackSelector.SelectionOverride(iArr[0], iArr[1]));
        } else if (i == 2) {
            clearSelectionOverrides.setRendererDisabled(rend, true);
        }
        this.sel.setParameters(clearSelectionOverrides);
        if (i == 2 && opt.tag == null && this.l != null) {
            this.l.cues(TtmlNode.ANONYMOUS_REGION_ID);
        }
    }

    /* JADX WARN: Type inference failed for: r0v7, types: [app.parus.Eng$10] */
    @Override // app.parus.Ctl
    void release() {
        if (this.dead) {
            return;
        }
        this.dead = true;
        this.l = null;
        this.hd.removeCallbacksAndMessages(null);
        if (this.loud != null) {
            try {
                this.loud.release();
            } catch (Exception e) {
            }
        }
        this.p.release();
        new Thread() { // from class: app.parus.Eng.10
            @Override // java.lang.Thread, java.lang.Runnable
            public void run() {
                Eng.this.fast.close();
            }
        }.start();
    }
}