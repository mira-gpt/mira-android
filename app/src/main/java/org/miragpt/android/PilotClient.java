package org.miragpt.android;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

final class PilotClient {
    static final String ENDPOINT = "https://mogwai.mira-gpt.org/android.mailbox.html";

    static JSONObject exchange(String token, String id, String text) throws Exception {
        URL url = new URL(ENDPOINT + (text == null ? "?request_id=" + id : ""));
        HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(7000);
            connection.setReadTimeout(7000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + token);
            if (text != null) {
                byte[] form = ("request_id=" + id + "&text=" + URLEncoder.encode(text, "UTF-8"))
                        .getBytes(StandardCharsets.UTF_8);
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                connection.setFixedLengthStreamingMode(form.length);
                connection.setDoOutput(true);
                try (OutputStream body = connection.getOutputStream()) {
                    body.write(form);
                }
            }
            int status = connection.getResponseCode();
            if (status != 200 && status != 202) throw new HttpError(status);
            try (InputStream stream = connection.getInputStream();
                 ByteArrayOutputStream result = new ByteArrayOutputStream()) {
                byte[] chunk = new byte[2048];
                int count;
                while ((count = stream.read(chunk)) != -1) {
                    if (result.size() + count > 32768) throw new IOException("Response too long");
                    result.write(chunk, 0, count);
                }
                JSONObject data = new JSONObject(new String(result.toByteArray(), StandardCharsets.UTF_8));
                if (!id.equals(data.optString("request_id"))) throw new IOException("Unexpected request ID");
                return data;
            }
        } finally {
            connection.disconnect();
        }
    }

    static final class HttpError extends IOException {
        final int status;
        HttpError(int status) { this.status = status; }
    }
}
