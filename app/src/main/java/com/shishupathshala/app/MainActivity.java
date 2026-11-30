package com.shishupathshala.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.BitmapFactory;
import android.graphics.Bitmap;
import android.widget.ImageView;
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
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        baseUrl = getString(R.string.backend_base_url);
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) { ttsReady = true; tts.setSpeechRate(0.78f); }
        });
        buildScreen(); loadSubjects();
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(26),dp(18),dp(28)); root.setBackgroundColor(0xFFF2F8FF);
        root.addView(label("শিশু পাঠশালা",30,0xFF12345A,true));
        root.addView(label("মুজাহিদ বাবা, চলো ছবি দেখে অক্ষর শিখি!",18,0xFF234567,true));
        TextView teacher=label("🧒🏻  চলো, ছবি দেখে শিখি!  ⭐",20,0xFF7A4D91,true);
        teacher.setPadding(0,dp(12),0,dp(8)); root.addView(teacher);
        status=label("পাঠ লোড হচ্ছে…",14,0xFF52677D,false); status.setPadding(0,dp(8),0,dp(12)); root.addView(status);
        content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content,new LinearLayout.LayoutParams(-1,-2)); scroll.addView(root); setContentView(scroll);
    }

    private void loadSubjects() {
        showingLessons=false; status.setText("বিষয়ের তালিকা লোড হচ্ছে…");
        request("/v1/subjects", body -> {
            try {
                JSONArray arr=new JSONArray(body); content.removeAllViews();
                for(int i=0;i<arr.length();i++) {
                    JSONObject s=arr.getJSONObject(i); String id=s.getString("id"), name=s.getString("name_bn");
                    addCard("📚  "+name,"ছবি, শব্দ ও বাক্য শিখি",()->loadLessons(id,name));
                }
                status.setText("চলো শেখা শুরু করি!");
            } catch(Exception e){showError("পাঠের তালিকা পড়া যায়নি।");}
        },e->showError("ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করো।"));
    }

    private void loadLessons(String id,String name) {
        showingLessons=true; status.setText(name+" পাঠ লোড হচ্ছে…");
        request("/v1/lessons/"+id,body->{
            try {
                JSONArray lessons=new JSONObject(body).getJSONArray("lessons"); content.removeAllViews();
                addCard("← সব বিষয়","বিষয়ের তালিকায় ফিরে যাও",this::loadSubjects);
                for(int i=0;i<lessons.length();i++) {
                    JSONObject lesson=lessons.getJSONObject(i);
                    String title=lesson.optString("title","পাঠ"); JSONArray items=lesson.optJSONArray("items");
                    addCard("📖 "+title,items==null?"":items.length()+"টি বড় ছবি-সহ শেখার কার্ড",()->showItems(title,items,id));
                }
                status.setText("একটি পাঠ বেছে নাও");
            }catch(Exception e){showError("এই পাঠটি দেখানো যাচ্ছে না।");}
        },e->showError("পাঠ লোড হয়নি। আবার চেষ্টা করো।"));
    }

    private void showItems(String title,JSONArray items,String subject) {
        if(items==null)return; content.removeAllViews();
        addCard("← পাঠের তালিকা","আগের পাতায় ফিরে যাও",()->loadLessons(subject,subjectName(subject)));
        TextView heading=label(title,23,0xFF12345A,true); heading.setPadding(0,dp(10),0,dp(14)); content.addView(heading);
        for(int i=0;i<items.length();i++) {
            Object raw=items.opt(i);
            if(raw instanceof JSONObject) {
                JSONObject item=(JSONObject)raw;
                String letter=item.optString("letter",""), word=item.optString("word",""), phrase=item.optString("phrase",""), picture=item.optString("picture","🌟"), pron=item.optString("pronunciation",letter);
                addLearningCard(letter,word,phrase,picture,pron,subject);
            } else {
                String value=String.valueOf(raw); addLearningCard(value,value,value,"🌟",value,subject);
            }
        }
        status.setText("বড় অক্ষরে দেখো • ছবি দেখো • শুনতে কার্ডে চাপ দাও");
    }

    private String subjectName(String id) {
        if(id.equals("bangla"))return "বাংলা"; if(id.equals("english"))return "English";
        if(id.equals("arabic"))return "আরবি"; if(id.equals("math"))return "গণিত"; return "সাধারণ জ্ঞান";
    }

    private void addLearningCard(String letter,String word,String phrase,String picture,String pron,String subject) {
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL); card.setPadding(dp(16),dp(18),dp(16),dp(18));
        card.setBackgroundColor(0xFFFFFFFF); card.setElevation(dp(4));
        TextView big=label(letter,54,0xFF12345A,true); big.setGravity(Gravity.CENTER); card.addView(big);
        ImageView art=new ImageView(this); art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams artParams=new LinearLayout.LayoutParams(-1,dp(190)); artParams.setMargins(0,dp(8),0,dp(8)); card.addView(art,artParams);
        loadEmojiIllustration(art,picture);
        TextView wordView=label(word,25,0xFF16734A,true); wordView.setGravity(Gravity.CENTER); card.addView(wordView);
        TextView sentence=label(phrase,19,0xFF34495E,true); sentence.setGravity(Gravity.CENTER); sentence.setPadding(0,dp(7),0,dp(10)); card.addView(sentence);
        TextView action=label("🔊 অক্ষর • শব্দ • বাক্য শুনতে চাপ দাও",16,0xFF1769AA,true); action.setGravity(Gravity.CENTER); card.addView(action);
        card.setOnClickListener(v->{ speakLesson(letter,word,phrase,subject); art.animate().scaleX(1.12f).scaleY(1.12f).setDuration(180).withEndAction(()->art.animate().scaleX(1f).scaleY(1f).setDuration(180).start()).start(); });
        card.setContentDescription(letter+" "+word+" "+phrase+"। শুনতে ডাবল ট্যাপ করো।");
        Animation fade=new AlphaAnimation(0.15f,1f); fade.setDuration(450); card.startAnimation(fade);
        android.view.animation.ScaleAnimation pop=new android.view.animation.ScaleAnimation(0.96f,1f,0.96f,1f,Animation.RELATIVE_TO_SELF,0.5f,Animation.RELATIVE_TO_SELF,0.5f); pop.setDuration(350); card.startAnimation(pop);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,0,0,dp(16)); content.addView(card,p);
    }


    private void loadEmojiIllustration(ImageView target,String emoji) {
        StringBuilder code=new StringBuilder();
        for(int i=0;i<emoji.length();) {
            int cp=emoji.codePointAt(i); i+=Character.charCount(cp);
            if(code.length()>0) code.append("-");
            code.append(Integer.toHexString(cp));
        }
        String imageUrl="https://cdn.jsdelivr.net/gh/twitter/twemoji@latest/assets/72x72/"+code+".png";
        new Thread(()->{
            try {
                HttpURLConnection conn=(HttpURLConnection)new URL(imageUrl).openConnection();
                conn.setConnectTimeout(8000); conn.setReadTimeout(8000);
                Bitmap bitmap=BitmapFactory.decodeStream(conn.getInputStream()); conn.disconnect();
                if(bitmap!=null) runOnUiThread(()->target.setImageBitmap(bitmap));
            } catch(Exception ignored) { runOnUiThread(()->target.setImageDrawable(null)); }
        }).start();
    }

    private class TeacherView extends View {
        private final Paint p=new Paint(3);
        TeacherView(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c); float w=getWidth(), h=getHeight(), cx=w/2f, cy=h/2f;
            p.setColor(0xFFFFE3C2); c.drawCircle(cx,cy-15,43,p);
            p.setColor(0xFF493126); c.drawArc(cx-45,cy-63,cx+45,cy+4,180,180,false,p);
            p.setColor(0xFF222222); c.drawCircle(cx-15,cy-20,4,p); c.drawCircle(cx+15,cy-20,4,p);
            p.setColor(0xFFE97979); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3); c.drawArc(cx-13,cy-8,cx+13,cy+12,10,160,false,p); p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF63A9D8); c.drawRoundRect(cx-53,cy+29,cx+53,cy+115,30,30,p);
            p.setColor(0xFFFFD166); c.drawCircle(cx-54,cy+58,13,p); c.drawCircle(cx+54,cy+58,13,p);
            p.setColor(0xFF315A78); c.drawRoundRect(cx-75,cy+105,cx+75,cy+116,8,8,p);
        }
    }
\n    private void speakLesson(String letter,String word,String phrase,String subject) {
        if(!ttsReady){Toast.makeText(this,"ফোনের Text-to-Speech প্রস্তুত হচ্ছে",Toast.LENGTH_SHORT).show();return;}
        Locale locale=subject.equals("english")?Locale.US:subject.equals("arabic")?new Locale("ar"):new Locale("bn");
        int result=tts.setLanguage(locale);
        if(result==TextToSpeech.LANG_MISSING_DATA||result==TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(this,"এই ভাষার TTS ভয়েস ফোনে ইনস্টল নেই।",Toast.LENGTH_LONG).show(); return;
        }
        String spoken;
        if(subject.equals("english")) spoken=letter+". "+word+". "+phrase;
        else if(subject.equals("arabic")) spoken=letter+". "+word;
        else spoken=letter+"। "+word+"। "+phrase;
        tts.speak(spoken,TextToSpeech.QUEUE_FLUSH,null,"letter-"+letter);
    }

    private void addCard(String title,String subtitle,Runnable action) {
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17),dp(15),dp(17),dp(15)); card.setBackgroundColor(0xFFFFFFFF); card.setElevation(dp(2));
        card.addView(label(title,19,0xFF173B63,true)); card.addView(label(subtitle,15,0xFF52677D,false));
        card.setClickable(true); card.setFocusable(true); card.setOnClickListener(v->action.run());
        AlphaAnimation a=new AlphaAnimation(0.25f,1f); a.setDuration(300); card.startAnimation(a);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,0,0,dp(12)); content.addView(card,p);
    }

    private interface Success {void accept(String value);} private interface Failure {void accept(Exception e);}
    private void request(String path,Success success,Failure failure) {
        executor.execute(()->{HttpURLConnection c=null;try{
            c=(HttpURLConnection)new URL(baseUrl+path).openConnection(); c.setRequestMethod("GET");
            c.setConnectTimeout(12000);c.setReadTimeout(12000);int code=c.getResponseCode();
            InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();
            BufferedReader r=new BufferedReader(new InputStreamReader(in,"UTF-8"));StringBuilder b=new StringBuilder();String line;
            while((line=r.readLine())!=null)b.append(line);r.close();if(code<200||code>=300)throw new Exception("HTTP "+code);
            String result=b.toString();runOnUiThread(()->success.accept(result));
        }catch(Exception e){runOnUiThread(()->failure.accept(e));}finally{if(c!=null)c.disconnect();}});
    }
    private void showError(String msg){status.setText(msg);if(content.getChildCount()==0)addCard("আবার চেষ্টা করো","সার্ভার পুনরায় লোড করো",this::loadSubjects);}
    @Override public void onBackPressed(){if(showingLessons){loadSubjects();return;}long now=System.currentTimeMillis();if(now-lastBackPress<2000)super.onBackPressed();else{lastBackPress=now;Toast.makeText(this,"বের হতে আবার Back চাপুন",Toast.LENGTH_SHORT).show();}}
    @Override protected void onDestroy(){executor.shutdownNow();if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
}
