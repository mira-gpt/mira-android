package org.miragpt.android;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.net.ssl.SSLException;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private EditText token;
    private EditText message;
    private TextView status;
    private TextView conversation;
    private Button send;
    private Button cancel;
    private Future<?> request;
    private int generation;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad, pad, pad);
        scroll.addView(form);
        setContentView(scroll);
        TextView title = new TextView(this);
        title.setTextSize(26);
        title.setText("Mira Android · Normal");
        form.addView(title);
        TextView destination = new TextView(this);
        destination.setText("Dog: mogwai.mira-gpt.org\nText pilot · microphone off");
        form.addView(destination);
        token = new EditText(this);
        token.setHint("Pilot device token");
        token.setSingleLine(true);
        token.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        token.setImeOptions(0x01000000); // IME_FLAG_NO_PERSONALIZED_LEARNING on API 26+.
        token.setSaveEnabled(false);
        form.addView(token);
        message = new EditText(this);
        message.setHint("Message for Mira");
        message.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        message.setFilters(new InputFilter[] { new InputFilter.LengthFilter(2000) });
        message.setSaveEnabled(false);
        form.addView(message);
        send = new Button(this);
        send.setText("Send to Mira");
        send.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) { sendMessage(); }
        });
        form.addView(send);
        cancel = new Button(this);
        cancel.setText("Stop waiting");
        cancel.setVisibility(View.GONE);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                generation++;
                if (request != null) request.cancel(true);
                idle("Stopped waiting. A submitted message may still be answered.");
            }
        });
        form.addView(cancel);
        status = new TextView(this);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        form.addView(status);
        conversation = new TextView(this);
        conversation.setTextIsSelectable(true);
        form.addView(conversation);
    }

    private void sendMessage() {
        String secret = token.getText().toString().trim();
        String text = message.getText().toString().trim();
        if (!secret.matches("[A-Za-z0-9_-]{43}")) {
            status.setText("Enter the device token issued by your Dog administrator.");
            return;
        }
        if (text.isEmpty()) {
            status.setText("Write a message first.");
            return;
        }
        int current = ++generation;
        String id = UUID.randomUUID().toString().replace("-", "");
        send.setEnabled(false);
        message.setEnabled(false);
        token.setEnabled(false);
        cancel.setVisibility(View.VISIBLE);
        status.setText("Sending…");
        request = worker.submit(new Runnable() {
            @Override public void run() { exchange(current, secret, id, text); }
        });
    }

    private void exchange(int current, String secret, String id, String text) {
        try {
            JSONObject result = PilotClient.exchange(secret, id, text);
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (current != generation) return;
                    conversation.setText("You: " + text);
                    message.setText("");
                    status.setText("Waiting for Mira…");
                }
            });
            for (int attempt = 0; attempt < 75; attempt++) {
                String state = result.optString("status");
                if ("done".equals(state)) {
                    String answer = result.getString("reply");
                    update(current, "Reply received.", "You: " + text + "\n\nMira: " + answer);
                    return;
                }
                if (!"queued".equals(state) && !"working".equals(state)) {
                    update(current, "timed_out".equals(state) ? "No reply arrived in time."
                            : "Mira is unavailable for this request.", null);
                    return;
                }
                Thread.sleep(2400);
                result = PilotClient.exchange(secret, id, null);
            }
            update(current, "No reply arrived in time.", null);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (PilotClient.HttpError error) {
            String detail;
            switch (error.status) {
                case 401: detail = "Device token is invalid, expired or revoked."; break;
                case 404: detail = "Connector or request was not found."; break;
                case 429: detail = "Too many requests. Please wait a minute."; break;
                case 503: detail = "The Dog connector is unavailable."; break;
                default: detail = "Connector returned HTTP " + error.status + ".";
            }
            update(current, detail, null);
        } catch (SSLException error) {
            update(current, "Could not verify the HTTPS connection.", null);
        } catch (Exception error) {
            update(current, "Connection failed. The message may already have reached Dog.", null);
        }
    }

    private void update(int current, String detail, String result) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (current != generation) return;
                if (result != null) conversation.setText(result);
                idle(detail);
            }
        });
    }

    private void idle(String detail) {
        send.setEnabled(true);
        message.setEnabled(true);
        token.setEnabled(true);
        cancel.setVisibility(View.GONE);
        status.setText(detail);
    }

    @Override protected void onDestroy() {
        generation++;
        worker.shutdownNow();
        super.onDestroy();
    }
}
