package com.shishupathshala.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.TranslateAnimation;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.speech.tts.TextToSpeech;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LinearLayout content;
    private TextView status;
    private String baseUrl;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean showingLessons = false;
    private long lastBackPress = 0;

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        baseUrl = getString(R.string.backend_base_url);
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                ttsReady = true;
                tts.setSpeechRate(0.82f);
            }
        });
        buildScreen();
        loadSubjects();
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));
        root.setBackgroundColor(0xFFF1F7FF);

        TextView title = text("শিশু পাঠশালা", 30, 0xFF12345A, true);
        root.addView(title);
        TextView hello = text("চলো, খেলতে খেলতে নতুন কিছু শিখি!", 18, 0xFF234567, false);
        hello.setPadding(0, dp(6), 0, dp(8));
        root.addView(hello);

        TextView teacher = text("👩‍🏫  আসসালামু আলাইকুম! আমি তোমার শেখার সঙ্গী।", 17, 0xFF7A4D91, true);
        teacher.setPadding(0, dp(8), 0, dp(10));
        root.addView(teacher);

        TextView voice = text("🔊  অক্ষর বা শব্দে চাপ দিলে ফোনের Text-to-Speech কণ্ঠে শোনাবে", 13, 0xFF52677D, false);
        root.addView(voice);

        status = text("সার্ভারের সঙ্গে সংযোগ হচ্ছে…", 13, 0xFF52677D, false);
        status.setPadding(0, dp(12), 0, dp(14));
        root.addView(status);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new LinearLayout.LayoutParams(-1, -2));
        scroll.addView(root);
        setContentView(scroll);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void loadSubjects() {
        showingLessons = false;
        status.setText("পাঠের তালিকা লোড হচ্ছে…");
        request("/v1/subjects", result -> {
            try {
                JSONArray arr = new JSONArray(result);
                content.removeAllViews();
                for (int i=0; i<arr.length(); i++) {
                    JSONObject s = arr.getJSONObject(i);
                    String id=s.getString("id"), name=s.getString("name_bn");
                    addCard("📚  "+name, "পাঠ শুরু করতে চাপ দাও", () -> loadLessons(id,name));
                }
                status.setText("সার্ভারের সঙ্গে সংযোগ সফল");
            } catch(Exception e) { showError("পাঠের তালিকা পড়া যায়নি।"); }
        }, e -> showError("সার্ভারে সংযোগ করা যায়নি। আবার চেষ্টা করো।"));
    }

    private void loadLessons(String id, String name) {
        showingLessons = true;
        status.setText(name+" লোড হচ্ছে…");
        request("/v1/lessons/"+id, result -> {
            try {
                JSONObject data=new JSONObject(result);
                JSONArray lessons=data.getJSONArray("lessons");
                content.removeAllViews();
                addCard("← সব বিষয়", "বিষয়ের তালিকায় ফিরে যাও", this::loadSubjects);
                TextView heading=text("🌟 "+name+" — শেখার পাঠ",23,0xFF12345A,true);
                heading.setPadding(0,dp(12),0,dp(12)); content.addView(heading);
                for(int i=0;i<lessons.length();i++) {
                    JSONObject lesson=lessons.getJSONObject(i);
                    String lessonTitle=lesson.optString("title","পাঠ");
                    JSONArray items=lesson.optJSONArray("items");
                    addCard("📖 "+lessonTitle, items==null?"":items.length()+"টি অক্ষর/উদাহরণ — প্রতিটিতে চাপ দিয়ে শোনো", () -> {
                        if(items==null) return;
                        content.removeViews(2, Math.max(0,content.getChildCount()-2));
                        TextView sub=text(lessonTitle,22,0xFF12345A,true);
                        content.addView(sub);
                        for(int j=0;j<items.length();j++) {
                            String item=items.optString(j);
                            addCard("🔊  "+item, "শুনতে চাপ দাও", () -> speak(item,id));
                        }
                    });
                }
                status.setText("পাঠ প্রস্তুত • অক্ষরে চাপ দিয়ে উচ্চারণ শোনো");
            } catch(Exception e) { showError("এই বিষয়ের পাঠ দেখানো যাচ্ছে না।"); }
        }, e -> showError("পাঠ লোড হয়নি। আবার চেষ্টা করো।"));
    }

    private void speak(String value, String subject) {
        if(!ttsReady) { Toast.makeText(this,"ফোনের Text-to-Speech প্রস্তুত হচ্ছে",Toast.LENGTH_SHORT).show(); return; }
        Locale locale = subject.equals("english") ? Locale.US : subject.equals("arabic") ? new Locale("ar") : new Locale("bn");
        int result=tts.setLanguage(locale);
        if(result==TextToSpeech.LANG_MISSING_DATA || result==TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(this,"এই ভাষার কণ্ঠ ফোনে ইনস্টল নেই। Text-to-Speech ভাষা ডাউনলোড করো।",Toast.LENGTH_LONG).show();
            return;
        }
        tts.speak(value,TextToSpeech.QUEUE_FLUSH,null,"lesson-utterance");
    }

    private void addCard(String titleText, String subtitle, Runnable action) {
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18),dp(14),dp(18),dp(14));
        card.setBackgroundColor(0xFFFFFFFF);
        card.setElevation(dp(3));
        TextView title=text(titleText,19,0xFF173B63,true); card.addView(title);
        TextView detail=text(subtitle,15,0xFF52677D,false);
        detail.setPadding(0,dp(5),0,0); card.addView(detail);
        card.setClickable(true); card.setFocusable(true);
        card.setOnClickListener(v -> action.run());
        Animation anim=new AlphaAnimation(0.25f,1f);
        anim.setDuration(320); card.startAnimation(anim);
        TranslateAnimation slide=new TranslateAnimation(0,0,dp(10),0);
        slide.setDuration(280); card.startAnimation(slide);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,0,0,dp(12)); content.addView(card,p);
    }

    private interface Success { void accept(String value); }
    private interface Failure { void accept(Exception error); }

    private void request(String path, Success success, Failure failure) {
        executor.execute(() -> {
            HttpURLConnection c=null;
            try {
                c=(HttpURLConnection)new URL(baseUrl+path).openConnection();
                c.setRequestMethod("GET"); c.setConnectTimeout(12000); c.setReadTimeout(12000);
                c.setRequestProperty("Accept","application/json");
                int code=c.getResponseCode();
                InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();
                BufferedReader reader=new BufferedReader(new InputStreamReader(in,"UTF-8"));
                StringBuilder body=new StringBuilder(); String line;
                while((line=reader.readLine())!=null) body.append(line);
                reader.close();
                if(code<200||code>=300) throw new Exception("HTTP "+code);
                String response=body.toString(); runOnUiThread(() -> success.accept(response));
            } catch(Exception e) { runOnUiThread(() -> failure.accept(e)); }
            finally { if(c!=null)c.disconnect(); }
        });
    }

    private void showError(String message) {
        status.setText(message);
        if(content.getChildCount()==0) addCard("আবার চেষ্টা করো","সার্ভারের সঙ্গে পুনরায় সংযোগ",this::loadSubjects);
    }

    @Override public void onBackPressed() {
        if(showingLessons) { loadSubjects(); return; }
        long now=System.currentTimeMillis();
        if(now-lastBackPress<2000) { super.onBackPressed(); }
        else { lastBackPress=now; Toast.makeText(this,"বের হতে আবার Back চাপুন",Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onDestroy() {
        executor.shutdownNow();
        if(tts!=null) { tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
