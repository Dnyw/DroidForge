package app.droidforge;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(28), dp(28), dp(28), dp(28));
        root.setBackgroundColor(0xFF101820);

        TextView title = new TextView(this);
        title.setText("DroidForge");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(32);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);

        TextView subtitle = new TextView(this);
        subtitle.setText("A PC Development Environment\nin Your Pocket");
        subtitle.setTextColor(0xFFB8C7D9);
        subtitle.setTextSize(16);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, dp(12), 0, dp(28));

        TextView status = new TextView(this);
        status.setText("Prototype 0.1.0\nAndroid control surface: ONLINE");
        status.setTextColor(0xFF75D6A5);
        status.setTextSize(14);
        status.setGravity(Gravity.CENTER);

        root.addView(title);
        root.addView(subtitle);
        root.addView(status);
        setContentView(root);
    }
}
