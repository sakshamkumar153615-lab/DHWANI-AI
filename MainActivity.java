package com.dhwani.ai;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int SPEECH_REQUEST = 41;
    private static final int MIC_PERMISSION = 42;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private EditText ipInput;
    private boolean useEnglish = false;
    private TextView status, heard;
    private LinearLayout chatMessages;
    private EditText chatInput;
    private final String[] ledNames = {"LED 1", "LED 2", "LED 3", "LED 4"};
    private final int[] gpio = {27, 26, 25, 32};

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView ledTitle = label("Manual controls");
        buildScreen();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(28, 30, 28, 30);
        page.setBackgroundColor(0xFFF5F7FB);
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("Dhwani AI");
        title.setTextSize(30);
        title.setTextColor(0xFF172554);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 12, 0, 6);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Voice assistant • Local ESP32 control");
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setTextColor(0xFF475569);
        page.addView(subtitle);

        TextView ipLabel = label("ESP32 IP address");
        page.addView(ipLabel);
        ipInput = new EditText(this);
        ipInput.setSingleLine(true);
        ipInput.setText("192.168.4.1");
        ipInput.setHint("Example: 192.168.1.50");
        ipInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        page.addView(ipInput);

        Button check = button("Check ESP32 connection");
        page.addView(check);
        check.setOnClickListener(v -> checkStatus());
        Button language = button("Language: Hindi");
page.addView(language);

language.setOnClickListener(v -> {
    useEnglish = !useEnglish;
    language.setText(useEnglish ? "Language: English" : "Language: Hindi");
});
        status = label("Status: Not checked");
        page.addView(status);

        Button voice = button("🎙 Speak a command");
        page.addView(voice);
        voice.setOnClickListener(v -> startVoice());

        heard = label("Heard: —");
        page.addView(heard);

        TextView hint = label("Try: “LED 1 on”, “light 2 off”, “sabhi light band”, “all lights on”.");
        page.addView(hint);

                TextView chatTitle = label("Dhwani AI Chat");
        chatTitle.setTextSize(20);
        page.addView(chatTitle);

        chatMessages = new LinearLayout(this);
        chatMessages.setOrientation(LinearLayout.VERTICAL);
        chatMessages.setPadding(10, 10, 10, 10);
        chatMessages.setBackgroundColor(0xFFFFFFFF);
        page.addView(chatMessages);

        chatInput = new EditText(this);
        chatInput.setHint("Type your message...");
        chatInput.setSingleLine(true);
        page.addView(chatInput);

        Button sendMessage = button("Send");
        page.addView(sendMessage);
        sendMessage.setOnClickListener(v -> sendChatMessage());
        
        ledTitle.setTextSize(20);
        page.addView(ledTitle);

        for (int i = 0; i < 4; i++) {
            final int id = i + 1;
            TextView pin = label(ledNames[i] + "  •  GPIO " + gpio[i]);
            page.addView(pin);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            Button on = button("ON");
            Button off = button("OFF");
            row.addView(on, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(off, new LinearLayout.LayoutParams(0, -2, 1));
            page.addView(row);
            on.setOnClickListener(v -> sendLed(id, true));
            off.setOnClickListener(v -> sendLed(id, false));
        }

        TextView note = label("Note: Phone aur ESP32 same Wi-Fi/hotspot par hone chahiye. ESP32 firmware mein /led?id=1&state=on aur /status endpoints hone chahiye.");
        note.setTextSize(13);
        page.addView(note);
        setContentView(scroll);
    }

    private TextView label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(0xFF334155);
        t.setTextSize(15);
        t.setPadding(0, 14, 0, 8);
        return t;
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        return b;
    }

    private String baseUrl() {
        String ip = ipInput.getText().toString().trim();
        while (ip.endsWith("/")) ip = ip.substring(0, ip.length()-1);
        if (!ip.startsWith("http://") && !ip.startsWith("https://")) ip = "http://" + ip;
        return ip;
    }

    private void request(String path, java.util.function.Consumer<String> callback) {
        String url = baseUrl() + path;
        executor.execute(() -> {
            String result;
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(4000);
                int code = conn.getResponseCode();
                result = code >= 200 && code < 300 ? "Success: " + code : "HTTP error: " + code;
            } catch (Exception e) {
                result = "Connection failed: " + e.getMessage();
            } finally {
                if (conn != null) conn.disconnect();
            }
            final String message = result;
            runOnUiThread(() -> callback.accept(message));
        });
    }

    private void checkStatus() {
        status.setText("Status: Checking…");
        request("/status", result -> status.setText("Status: " + result));
    }

    private void sendLed(int id, boolean on) {
        request("/led?id=" + id + "&state=" + (on ? "on" : "off"),
                result -> status.setText("LED " + id + ": " + result));
    }

    private void startVoice() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, MIC_PERMISSION);
            return;
        }
        launchRecognizer();
    }

    private void launchRecognizer() {
        try {
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
            useEnglish ? "en-IN" : "hi-IN");
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "LED command boliye");
            startActivityForResult(intent, SPEECH_REQUEST);
        } catch (Exception e) {
            status.setText("Voice recognition is unavailable on this phone.");
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH_REQUEST && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                String phrase = results.get(0).toLowerCase(Locale.ROOT);
                heard.setText("Heard: " + phrase);
                handleVoice(phrase);
            }
        }
    }

 private void handleVoice(String phrase) {
    phrase = phrase.toLowerCase().trim();

    boolean all = phrase.contains("all")
            || phrase.contains("sabhi")
            || phrase.contains("सभी");

    boolean on = phrase.contains("on")
            || phrase.contains("चालू")
            || phrase.contains("chalu")
            || phrase.contains("jalao")
            || phrase.contains("जलाओ");

    boolean off = phrase.contains("off")
            || phrase.contains("बंद")
            || phrase.contains("band");

    if (all && (on || off)) {
        for (int i = 1; i <= 4; i++) {
            sendLed(i, on);
        }
        return;
    }

    int id = -1;
    String[] hindi = {"एक", "दो", "तीन", "चार"};

    for (int i = 0; i < 4; i++) {
        if (phrase.contains("led " + (i + 1))
                || phrase.contains("light " + (i + 1))
                || phrase.contains("लाइट " + hindi[i])
                || phrase.contains("led " + hindi[i])
                || phrase.contains("light " + hindi[i])) {
            id = i + 1;
            break;
        }
    }

    if (id < 0) {
        for (int i = 0; i < 4; i++) {
            if (phrase.matches(".*\\b" + (i + 1) + "\\b.*")) {
                id = i + 1;
                break;
            }
        }
    }

    if (id > 0 && (on || off)) {
        sendLed(id, on);
    } else {
        status.setText("Command samajh nahi aaya. Example: LED 1 ON");
    }
 }
           private void sendChatMessage() {
        String message = chatInput.getText().toString().trim();

        if (message.isEmpty()) return;

        addChatMessage("You: " + message);
        chatInput.setText("");

        getChatReply(message);
    }

    private void addChatMessage(String message) {
        TextView text = new TextView(this);
        text.setText(message);
        text.setTextSize(16);
        text.setPadding(12, 8, 12, 8);
        chatMessages.addView(text);
    }

    private void getChatReply(String message) {
        String phrase = message.toLowerCase().trim();

        if (phrase.contains("hello") || phrase.contains("hi")
                || phrase.contains("namaste")) {
            addChatMessage("Dhwani AI: Namaste! Main Dhwani AI hoon.");
            return;
        }

        if (phrase.contains("your name") || phrase.contains("who are you")) {
            addChatMessage("Dhwani AI: Mera naam Dhwani AI hai!");
            return;
        }

        if (phrase.contains("thank")) {
            addChatMessage("Dhwani AI: Aapka swagat hai!");
            return;
        }

        handleVoice(phrase);
        addChatMessage("Dhwani AI: Command process karne ki koshish ki. Status check karein.");
    }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == MIC_PERMISSION && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) launchRecognizer();
        else if (requestCode == MIC_PERMISSION) status.setText("Microphone permission is needed for voice commands.");
    }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
