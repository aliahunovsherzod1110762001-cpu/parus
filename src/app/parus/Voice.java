package app.parus;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.speech.*;
import java.util.*;

/** Голосовой ввод через распознавание речи Android: для сайтов и для строки поиска. */
class Voice implements RecognitionListener {
    private final MainActivity a; private SpeechRecognizer sr; private Tab t; private final HashSet<String> ok = new HashSet<String>(); private boolean partial;
    Voice(MainActivity a) { this.a = a; }
    private void out(String k, String x, boolean f) { if (t == null) return; t.cmd("sr", k, new org.json.JSONObject(map(x, f))); }
    private static Map<String, Object> map(String x, boolean f) { Map<String, Object> m = new HashMap<String, Object>(); m.put("t", x == null ? "" : x); m.put("f", f); return m; }
    private void fail(String e) { out("error", e, false); end(); }

    void page(final Tab tab, String act, final String lang, final boolean part, final String host) {
        if (!act.equals("start")) { if (sr != null && tab == t) { if (act.equals("stop")) sr.stopListening(); else { sr.cancel(); out("end", "", false); t = null; } } return; }
        if (t != null && sr != null) sr.cancel(); t = tab; if (tab != a.cur || P.s("permMic").equals("block")) { fail("not-allowed"); return; } if (!SpeechRecognizer.isRecognitionAvailable(a)) { Ui.toast(a, "На телефоне нет распознавания речи. Установите приложение Google"); fail("service-not-allowed"); return; }
        final Runnable go = new Runnable() { public void run() { ok.add(host); if (a.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == 0) { begin(lang, part); return; } a.ask(new String[]{Manifest.permission.RECORD_AUDIO}, new Runnable() { public void run() { begin(lang, part); } }, new Runnable() { public void run() { fail("not-allowed"); } }); } };
        if (ok.contains(host) || FilterEngine.site(host).startsWith("google.")) go.run(); else a.yesNo(host + " хочет слушать микрофон для голосового ввода", go, new Runnable() { public void run() { fail("not-allowed"); } });
    }
    private void begin(String lang, boolean part) {
        if (t == null) return;
        try { if (sr != null) sr.destroy(); sr = SpeechRecognizer.createSpeechRecognizer(a); sr.setRecognitionListener(this); partial = part; Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true).putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, a.getPackageName()); String l = lang.length() == 2 && lang.equals(Locale.getDefault().getLanguage()) ? Locale.getDefault().toLanguageTag() : lang; if (!l.isEmpty()) i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, l); out("start", "", false); sr.startListening(i); } catch (Exception e) { fail("service-not-allowed"); }
    }
    void search() { try { a.startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_PROMPT, "Скажите, что найти"), 8); } catch (Exception e) { Ui.toast(a, "На телефоне нет распознавания речи. Установите приложение Google"); } }
    void stop() { if (sr == null) return; if (sr != null) { sr.destroy(); sr = null; } t = null; }

    private static String first(Bundle b) { ArrayList<String> l = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION); return l == null || l.isEmpty() ? "" : l.get(0); }
    public void onReadyForSpeech(Bundle b) { out("audiostart", "", false); } public void onBeginningOfSpeech() { out("soundstart", "", false); out("speechstart", "", false); } public void onRmsChanged(float f) { } public void onBufferReceived(byte[] b) { } public void onEndOfSpeech() { out("speechend", "", false); out("soundend", "", false); out("audioend", "", false); }
    public void onPartialResults(Bundle b) { String s = first(b); if (partial && !s.isEmpty()) out("result", s, false); } public void onEvent(int i, Bundle b) { }
    public void onResults(Bundle b) { String s = first(b); if (s.isEmpty()) out("nomatch", "", false); else out("result", s, true); end(); }
    private void end() { out("end", "", false); t = null; final SpeechRecognizer s = sr; sr = null; if (s != null) App.ui.post(new Runnable() { public void run() { s.destroy(); } }); }
    public void onError(int e) { if (t == null) return; switch (e) { case SpeechRecognizer.ERROR_NO_MATCH: case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: fail("no-speech"); break; case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: Ui.toast(a, "Разрешите микрофон приложению Google в настройках телефона"); fail("not-allowed"); break; case SpeechRecognizer.ERROR_NETWORK: case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: fail("network"); break; case SpeechRecognizer.ERROR_AUDIO: fail("audio-capture"); break; default: fail("aborted"); } }
}
