
package com.moto.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.speech.tts.TextToSpeech;
import android.content.pm.PackageManager;
import android.Manifest;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    WebView webView;
    TextToSpeech tts;
    SpeechRecognizer recognizer;
    static final int MIC_PERMISSION = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new RuhulBridge(), "Ruhul");

        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("bn", "BD"));
            }
        });

        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle b) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float r) {}
            @Override public void onBufferReceived(byte[] b) {}
            @Override public void onEndOfSpeech() {}

            @Override
            public void onError(int error) {
                runJS("voiceResult('')");
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> words =
                    results.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION);
                if (words != null && !words.isEmpty()) {
                    runJS("voiceResult(" +
                        org.json.JSONObject.quote(words.get(0)) + ")");
                }
            }

            @Override public void onPartialResults(Bundle b) {}
            @Override public void onEvent(int a, Bundle b) {}
        });
    }

    void runJS(String code) {
        runOnUiThread(() -> webView.evaluateJavascript(code, null));
    }

    class RuhulBridge {

        @JavascriptInterface
        public void startVoice() {
            runOnUiThread(() -> {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(
                        new String[]{Manifest.permission.RECORD_AUDIO},
                        MIC_PERMISSION);
                    return;
                }
                listen();
            });
        }

        @JavascriptInterface
        public void speak(String text) {
            runOnUiThread(() -> {
                if (tts != null)
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ruhul");
            });
        }

        @JavascriptInterface
        public void call(String number) {
            runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this)
                .setTitle("কল করার অনুমতি")
                .setMessage(number + " নম্বরে কল করতে চাও?")
                .setNegativeButton("না", null)
                .setPositiveButton("হ্যাঁ", (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_DIAL,
                        Uri.parse("tel:" + Uri.encode(number)));
                    startActivity(i);
                }).show());
        }

        @JavascriptInterface
        public void sms(String number, String message) {
            runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this)
                .setTitle("SMS পাঠানোর অনুমতি")
                .setMessage(number + " নম্বরে SMS লিখবে?")
                .setNegativeButton("না", null)
                .setPositiveButton("হ্যাঁ", (d, w) -> {
                    Intent i = new Intent(Intent.ACTION_SENDTO,
                        Uri.parse("smsto:" + Uri.encode(number)));
                    i.putExtra("sms_body", message);
                    startActivity(i);
                }).show());
        }

        @JavascriptInterface
        public void openApp(String packageName) {
            runOnUiThread(() -> {
                try {
                    Intent i = getPackageManager()
                        .getLaunchIntentForPackage(packageName);
                    if (i != null) startActivity(i);
                    else Toast.makeText(MainActivity.this,
                        "অ্যাপ পাওয়া যায়নি", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                        "অ্যাপ খোলা যায়নি", Toast.LENGTH_SHORT).show();
                }
            });
        }

        @JavascriptInterface
        public void music() {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_MAIN);
                i.addCategory(Intent.CATEGORY_APP_MUSIC);
                try {
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                        "মিউজিক অ্যাপ পাওয়া যায়নি",
                        Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    void listen() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD");
        recognizer.startListening(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
        String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == MIC_PERMISSION && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            listen();
        } else if (requestCode == MIC_PERMISSION) {
            Toast.makeText(this, "মাইক্রোফোন অনুমতি প্রয়োজন",
                Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack())
            webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (recognizer != null) recognizer.destroy();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
