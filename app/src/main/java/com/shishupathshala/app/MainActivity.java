package com.shishupathshala.app;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density); }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(36), dp(24), dp(24));
        root.setBackgroundColor(0xFFF3F8FF);

        TextView title = new TextView(this);
        title.setText("শিশু পাঠশালা");
        title.setTextSize(30);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(0xFF12345A);
        root.addView(title);

        TextView greeting = new TextView(this);
        greeting.setText("মুজাহিদ বাবা, চলো আজ নতুন কিছু শিখি!");
        greeting.setTextSize(19);
        greeting.setTextColor(0xFF234567);
        greeting.setPadding(0, dp(12), 0, dp(24));
        root.addView(greeting);

        addSubject(root, "বাংলা", "অ আ ই ঈ");
        addSubject(root, "English", "A B C D");
        addSubject(root, "আরবি", "ا ب ت ث");
        addSubject(root, "গণিত", "১ ২ ৩ ৪");
        addSubject(root, "সাধারণ জ্ঞান", "আমাদের চারপাশ");
        setContentView(root);
    }

    private void addSubject(LinearLayout root, String name, String hint) {
        TextView item = new TextView(this);
        item.setText(name + "\n" + hint);
        item.setTextSize(20);
        item.setTextColor(0xFF173B63);
        item.setPadding(dp(18), dp(14), dp(18), dp(14));
        item.setBackgroundColor(0xFFFFFFFF);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, dp(12));
        root.addView(item, params);
    }
}
