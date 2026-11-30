package com.shishupathshala.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LinearLayout content;
    private TextView status;
    private String baseUrl;

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        baseUrl = getString(com.shishupathshala.app.R.string.backend_base_url);
        buildScreen();
        loadSubjects();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(30), dp(22), dp(24));
        root.setBackgroundColor(0xFFF3F8FF);

        TextView title = new TextView(this);
        title.setText("শিশু পাঠশালা");
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(0xFF12345A);
        root.addView(title);

        TextView greeting = new TextView(this);
        greeting.setText("চলো, খেলতে খেলতে নতুন কিছু শিখি!");
        greeting.setTextSize(18);
        greeting.setTextColor(0xFF234567);
        greeting.setPadding(0, dp(8), 0, dp(16));
        root.addView(greeting);

        status = new TextView(this);
        status.setText("সার্ভারের সঙ্গে সংযোগ হচ্ছে…");
        status.setTextSize(13);
        status.setTextColor(0xFF52677D);
        status.setPadding(0, 0, 0, dp(14));
        root.addView(status);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new LinearLayout.LayoutParams(-1, -2));
        scroll.addView(root);
        setContentView(scroll);
    }

    private void loadSubjects() {
        status.setText("পাঠের তালিকা লোড হচ্ছে…");
        request("/v1/subjects", result -> {
            try {
                JSONArray subjects = new JSONArray(result);
                content.removeAllViews();
                status.setText("সার্ভারের সঙ্গে সংযোগ সফল");
                for (int i = 0; i < subjects.length(); i++) {
                    JSONObject subject = subjects.getJSONObject(i);
                    addCard(subject.getString("name_bn"), "পাঠ শুরু করতে চাপ দাও", () ->
                        loadLessons(subject.optString("id"), subject.optString("name_bn")));
                }
            } catch (Exception e) {
                showError("পাঠের তালিকা পড়া যায়নি।");
            }
        }, error -> showError("সার্ভারে সংযোগ করা যায়নি। ইন্টারনেট পরীক্ষা করে আবার চেষ্টা করো।"));
    }

    private void loadLessons(String subjectId, String subjectName) {
        status.setText(subjectName + " লোড হচ্ছে…");
        request("/v1/lessons/" + subjectId, result -> {
            try {
                JSONObject data = new JSONObject(result);
                JSONArray lessons = data.getJSONArray("lessons");
                content.removeAllViews();
                addCard("← সব বিষয়", "বিষয়ের তালিকায় ফিরে যাও", this::loadSubjects);
                TextView heading = new TextView(this);
                heading.setText(subjectName + " — পাঠ");
                heading.setTextSize(22);
                heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
                heading.setTextColor(0xFF12345A);
                heading.setPadding(0, dp(12), 0, dp(12));
                content.addView(heading);
                for (int i = 0; i < lessons.length(); i++) {
                    JSONObject lesson = lessons.getJSONObject(i);
                    String title = lesson.optString("title", "পাঠ");
                    JSONArray items = lesson.optJSONArray("items");
                    StringBuilder words = new StringBuilder();
                    if (items != null) {
                        for (int j = 0; j < items.length(); j++) {
                            if (j > 0) words.append("   •   ");
                            words.append(items.optString(j));
                        }
                    }
                    addCard(title, words.toString(), () ->
                        Toast.makeText(this, words.toString(), Toast.LENGTH_LONG).show());
                }
                status.setText("পাঠ প্রস্তুত");
            } catch (Exception e) {
                showError("এই বিষয়ের পাঠ দেখানো যাচ্ছে না।");
            }
        }, error -> showError("পাঠ লোড হয়নি। আবার চেষ্টা করো।"));
    }

    private void addCard(String titleText, String subtitle, Runnable action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(14), dp(18), dp(14));
        card.setBackgroundColor(0xFFFFFFFF);
        card.setElevation(dp(2));
        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(0xFF173B63);
        card.addView(title);
        TextView detail = new TextView(this);
        detail.setText(subtitle);
        detail.setTextSize(15);
        detail.setTextColor(0xFF52677D);
        detail.setPadding(0, dp(5), 0, 0);
        card.addView(detail);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(12));
        content.addView(card, params);
    }

    private interface Success { void accept(String value); }
    private interface Failure { void accept(Exception error); }

    private void request(String path, Success success, Failure failure) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(baseUrl + path);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("Accept", "application/json");
                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300
                    ? connection.getInputStream() : connection.getErrorStream();
                BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) body.append(line);
                reader.close();
                if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
                String response = body.toString();
                runOnUiThread(() -> success.accept(response));
            } catch (Exception e) {
                runOnUiThread(() -> failure.accept(e));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void showError(String message) {
        status.setText(message);
        if (content.getChildCount() == 0) {
            addCard("আবার চেষ্টা করো", "সার্ভারের সঙ্গে পুনরায় সংযোগ", this::loadSubjects);
        }
    }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
