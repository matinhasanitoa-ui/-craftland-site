package com.matin.sokhanak;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import android.text.InputType;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String API = "https://sokhanak-api.matinhasani-toa.workers.dev";

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final int BG = Color.rgb(247, 248, 252);
    private final int CARD = Color.WHITE;
    private final int INK = Color.rgb(28, 35, 54);
    private final int MUTED = Color.rgb(130, 139, 158);
    private final int BRAND = Color.rgb(17, 174, 166);
    private final int BRAND_DARK = Color.rgb(12, 132, 130);
    private final int LINE = Color.rgb(235, 238, 244);
    private final int PINK = Color.rgb(239, 82, 119);

    private String token = "";
    private String username = "";
    private String displayName = "";
    private String currentUserId = "";
    private boolean savedMode = false;
    private LinearLayout root;
    private LinearLayout page;
    private LinearLayout feedList;
    private FrameLayout bodyFrame;
    private ProgressBar busy;
    private int currentTab = 0;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.WHITE);
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        token = getSharedPreferences("sokhanak", MODE_PRIVATE).getString("token", "");
        username = getSharedPreferences("sokhanak", MODE_PRIVATE).getString("username", "");
        displayName = getSharedPreferences("sokhanak", MODE_PRIVATE).getString("name", "");
        if (token.length() > 0) showHome();
        else showWelcome();
    }

    private int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private GradientDrawable outlined(int color, int radius, int strokeColor) {
        GradientDrawable d = bg(color, radius);
        d.setStroke(dp(1), strokeColor);
        return d;
    }

    private LinearLayout vertical() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private LinearLayout horizontal() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return l;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        t.setFontFeatureSettings("kern");
        return t;
    }

    private TextView bold(String value, int size, int color) {
        TextView t = text(value, size, color);
        t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width < 0 ? width : dp(width), height < 0 ? height : dp(height));
    }

    private void pad(View v, int left, int top, int right, int bottom) {
        v.setPadding(dp(left), dp(top), dp(right), dp(bottom));
    }

    private void space(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, lp(1, height));
    }

    private ImageView icon(int resource, int tint, int size) {
        ImageView image = new ImageView(this);
        image.setImageResource(resource);
        image.setColorFilter(tint);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setPadding(dp(3), dp(3), dp(3), dp(3));
        image.setLayoutParams(lp(size, size));
        return image;
    }

    private TextView pill(String label, int fill, int color) {
        TextView v = bold(label, 13, color);
        v.setGravity(Gravity.CENTER);
        pad(v, 16, 10, 16, 10);
        v.setBackground(bg(fill, 14));
        return v;
    }

    private void shell() {
        root = vertical();
        root.setBackgroundColor(BG);
        setContentView(root);

        bodyFrame = new FrameLayout(this);
        root.addView(bodyFrame, new LinearLayout.LayoutParams(-1, 0, 1));

        busy = new ProgressBar(this);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(42), dp(42), Gravity.CENTER);
        bodyFrame.addView(busy, bp);
        busy.setVisibility(View.GONE);
    }

    private void setPage(View view) {
        if (bodyFrame == null) shell();
        View old = bodyFrame.findViewWithTag("page");
        if (old != null) bodyFrame.removeView(old);
        view.setTag("page");
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, -1);
        bodyFrame.addView(view, 0, p);
    }

    private void setBusy(final boolean show) {
        if (busy != null) busy.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void alert(String message) {
        new AlertDialog.Builder(this)
            .setMessage(message == null || message.length() == 0 ? "مشکلی پیش آمد. دوباره تلاش کن." : message)
            .setPositiveButton("باشه", null)
            .show();
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && root != null) imm.hideSoftInputFromWindow(root.getWindowToken(), 0);
        } catch (Exception ignored) { }
    }

    private JSONObject request(String path, JSONObject data, boolean secured) throws Exception {
        HttpURLConnection c = (HttpURLConnection)new URL(API + path).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(15000);
        c.setRequestProperty("Accept", "application/json");
        if (secured && token.length() > 0) c.setRequestProperty("Authorization", "Bearer " + token);
        if (data != null) {
            c.setRequestMethod("POST");
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            c.setDoOutput(true);
            OutputStream out = c.getOutputStream();
            out.write(data.toString().getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.close();
        } else {
            c.setRequestMethod("GET");
        }

        int status = c.getResponseCode();
        InputStream in = status >= 200 && status < 300 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (in != null) {
            byte[] chunk = new byte[4096];
            int n;
            while ((n = in.read(chunk)) != -1) bytes.write(chunk, 0, n);
            in.close();
        }
        c.disconnect();
        String raw = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        JSONObject result;
        try {
            result = new JSONObject(raw);
        } catch (Exception e) {
            result = new JSONObject();
            result.put("error", raw.length() == 0 ? "پاسخ سرور خالی بود." : raw);
        }
        if (status < 200 || status >= 300) {
            throw new Exception(result.optString("error", "خطای سرور: " + status));
        }
        return result;
    }

    private void runRequest(final Work work, final Done done) {
        hideKeyboard();
        setBusy(true);
        io.execute(new Runnable() {
            @Override public void run() {
                try {
                    work.run();
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            setBusy(false);
                            if (!isFinishing() && done != null) done.run();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            setBusy(false);
                            if (!isFinishing()) alert(e.getMessage());
                        }
                    });
                }
            }
        });
    }

    private interface Work { void run() throws Exception; }
    private interface Done { void run(); }

    private void showWelcome() {
        shell();
        LinearLayout box = vertical();
        pad(box, 26, 34, 26, 24);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(BG);

        TextView logo = bold("سخنک", 42, BRAND_DARK);
        logo.setGravity(Gravity.CENTER);
        box.addView(logo, lp(-1, 62));

        TextView tagline = text("جایی برای حرف‌های تو", 17, MUTED);
        tagline.setGravity(Gravity.CENTER);
        box.addView(tagline, lp(-1, 38));
        space(box, 24);

        TextView mark = bold("س", 48, Color.WHITE);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(bg(BRAND, 30));
        LinearLayout.LayoutParams mp = lp(92, 92);
        mp.gravity = Gravity.CENTER;
        box.addView(mark, mp);
        space(box, 30);

        TextView title = bold("دنیای خودت رو بساز", 23, INK);
        title.setGravity(Gravity.CENTER);
        box.addView(title, lp(-1, 42));
        TextView sub = text("بنویس، بخون و با آدم‌های تازه آشنا شو.", 14, MUTED);
        sub.setGravity(Gravity.CENTER);
        box.addView(sub, lp(-1, 34));
        space(box, 24);

        TextView register = pill("ساخت حساب کاربری", BRAND, Color.WHITE);
        box.addView(register, lp(-1, 52));
        register.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showRegister(); }
        });
        space(box, 12);
        TextView login = pill("ورود به حساب", Color.WHITE, BRAND_DARK);
        login.setBackground(outlined(Color.WHITE, 14, LINE));
        box.addView(login, lp(-1, 52));
        login.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showLogin(); }
        });
        TextView foot = text("با احترام به حریم خصوصی کاربران", 12, MUTED);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = lp(-1, 40);
        fp.topMargin = dp(18);
        box.addView(foot, fp);

        setPage(box);
    }

    private EditText input(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextColor(INK);
        e.setHintTextColor(MUTED);
        e.setHint(hint);
        e.setTextSize(15);
        pad(e, 15, 10, 15, 10);
        e.setBackground(outlined(Color.WHITE, 14, LINE));
        if (password) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        else e.setInputType(InputType.TYPE_CLASS_TEXT);
        return e;
    }

    private void showAuth(final boolean register) {
        shell();
        LinearLayout box = vertical();
        pad(box, 24, 26, 24, 20);
        box.setBackgroundColor(BG);

        TextView back = text("‹   بازگشت", 15, BRAND_DARK);
        box.addView(back, lp(-1, 42));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showWelcome(); }
        });

        TextView title = bold(register ? "به سخنک بپیوند!" : "خوش برگشتی!", 25, INK);
        box.addView(title, lp(-1, 48));
        TextView desc = text(register ? "حساب خودت رو در چند ثانیه بساز." : "برای ادامه وارد حساب خودت شو.", 14, MUTED);
        box.addView(desc, lp(-1, 34));
        space(box, 18);

        final EditText name = register ? input("نام نمایشی", false) : null;
        final EditText user = register ? input("نام کاربری (حداقل ۶ نویسه)", false) : null;
        final EditText email = input("ایمیل", false);
        final EditText password = input("رمز عبور (حداقل ۸ نویسه)", true);

        if (register) {
            box.addView(name, lp(-1, 54)); space(box, 12);
            box.addView(user, lp(-1, 54)); space(box, 12);
        }
        box.addView(email, lp(-1, 54)); space(box, 12);
        box.addView(password, lp(-1, 54)); space(box, 20);

        TextView action = pill(register ? "ساخت حساب" : "ورود به سخنک", BRAND, Color.WHITE);
        box.addView(action, lp(-1, 54));
        action.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String em = email.getText().toString().trim();
                final String pw = password.getText().toString();
                final String nm = register ? name.getText().toString().trim() : "";
                final String un = register ? user.getText().toString().trim() : "";
                if (!em.matches("^\\S+@\\S+\\.\\S+$") || pw.length() < 8 ||
                    (register && (nm.length() < 2 || un.length() < 6))) {
                    alert("اطلاعات واردشده کامل یا معتبر نیست.");
                    return;
                }
                runRequest(new Work() {
                    @Override public void run() throws Exception {
                        JSONObject data = new JSONObject();
                        data.put("email", em);
                        data.put("password", pw);
                        if (register) {
                            data.put("name", nm);
                            data.put("username", un);
                        }
                        JSONObject response = request(register ? "/api/register" : "/api/login", data, false);
                        saveSession(response);
                    }
                }, new Done() {
                    @Override public void run() { showHome(); }
                });
            }
        });
        setPage(box);
    }

    private void showRegister() { showAuth(true); }
    private void showLogin() { showAuth(false); }

    private void saveSession(JSONObject response) throws Exception {
        token = response.getString("token");
        JSONObject user = response.optJSONObject("user");
        if (user != null) {
            username = user.optString("username", "");
            displayName = user.optString("name", "");
            currentUserId = user.optString("id", "");
        }
        getSharedPreferences("sokhanak", MODE_PRIVATE).edit()
            .putString("token", token).putString("username", username)
            .putString("name", displayName).apply();
    }

    private void addHeader(LinearLayout page, String title, boolean showActions) {
        LinearLayout header = horizontal();
        pad(header, 18, 8, 18, 8);
        header.setBackgroundColor(Color.WHITE);
        TextView brand = bold("سخنک", 25, BRAND_DARK);
        header.addView(brand, new LinearLayout.LayoutParams(0, dp(52), 1));
        if (showActions) {
            ImageView notification = icon(R.drawable.ic_notifications, INK, 25);
            LinearLayout.LayoutParams np = lp(38, 42);
            np.leftMargin = dp(7);
            header.addView(notification, np);
            notification.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showNotifications(); }
            });
            TextView inbox = bold("✉", 23, INK);
            inbox.setGravity(Gravity.CENTER);
            header.addView(inbox, lp(38, 42));
            inbox.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showMessage("پیام خصوصی در نسخه بعدی اضافه می‌شود."); }
            });
        } else {
            TextView label = text(title, 14, MUTED);
            header.addView(label);
        }
        page.addView(header, lp(-1, 58));
        View line = new View(this);
        line.setBackgroundColor(LINE);
        page.addView(line, lp(-1, 1));
    }

    private void addBottomBar(LinearLayout outer, int selected) {
        LinearLayout bar = horizontal();
        bar.setBackgroundColor(Color.WHITE);
        pad(bar, 7, 5, 7, 5);
        String[] labels = new String[] {"خانه", "جست‌وجو", "انتشار", "اعلان", "پروفایل"};
        int[] icons = new int[] {R.drawable.ic_home, R.drawable.ic_search, R.drawable.ic_photo_camera, R.drawable.ic_notifications};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout item = vertical();
            item.setGravity(Gravity.CENTER);
            ImageView iv;
            if (i == 4) {
                TextView avatar = bold(initials(), 15, Color.WHITE);
                avatar.setGravity(Gravity.CENTER);
                avatar.setBackground(bg(BRAND, 18));
                iv = new ImageView(this);
                iv.setImageDrawable(avatar.getBackground());
                item.addView(avatar, lp(25, 25));
            } else if (i < icons.length) {
                iv = icon(icons[i], selected == i ? BRAND_DARK : MUTED, 24);
                item.addView(iv, lp(25, 25));
            } else {
                TextView profileGlyph = bold("●", 22, selected == i ? BRAND_DARK : MUTED);
                profileGlyph.setGravity(Gravity.CENTER);
                item.addView(profileGlyph, lp(25, 25));
            }
            TextView label = text(labels[i], 10, selected == i ? BRAND_DARK : MUTED);
            label.setGravity(Gravity.CENTER);
            item.addView(label, lp(-1, 19));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, dp(50), 1);
            bar.addView(item, ip);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (index == 0) showHome();
                    else if (index == 1) showSearch();
                    else if (index == 2) showComposer();
                    else if (index == 3) showNotifications();
                    else showProfile();
                }
            });
        }
        View divider = new View(this);
        divider.setBackgroundColor(LINE);
        outer.addView(divider, lp(-1, 1));
        outer.addView(bar, lp(-1, 58));
    }

    private String initials() {
        String n = displayName == null ? "" : displayName.trim();
        return n.length() == 0 ? "س" : n.substring(0, 1);
    }

    private LinearLayout screen(String title, boolean actions, int selected) {
        shell();
        LinearLayout outer = vertical();
        outer.setBackgroundColor(BG);
        addHeader(outer, title, actions);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        outer.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        page = vertical();
        pad(page, 14, 12, 14, 18);
        scroll.addView(page, new ScrollView.LayoutParams(-1, -2));
        addBottomBar(outer, selected);
        setPage(outer);
        return page;
    }

    private void showHome() {
        currentTab = 0;
        savedMode = false;
        final LinearLayout p = screen("خانه", true, 0);

        LinearLayout welcome = vertical();
        pad(welcome, 16, 14, 16, 14);
        welcome.setBackground(bg(Color.WHITE, 18));
        TextView hello = bold("سلام " + (displayName.length() == 0 ? "دوست من" : displayName) + " 👋", 18, INK);
        welcome.addView(hello);
        TextView hint = text("امروز چه چیزی برای گفتن داری؟", 13, MUTED);
        welcome.addView(hint);
        p.addView(welcome, lp(-1, -2));
        space(p, 14);

        addStories(p);
        space(p, 14);

        LinearLayout composer = horizontal();
        pad(composer, 12, 11, 12, 11);
        composer.setBackground(bg(Color.WHITE, 17));
        TextView avatar = bold(initials(), 17, Color.WHITE);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(bg(BRAND, 22));
        composer.addView(avatar, lp(42, 42));
        TextView prompt = text("چه چیزی در ذهنته؟", 14, MUTED);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, dp(42), 1);
        pp.rightMargin = dp(12);
        composer.addView(prompt, pp);
        ImageView camera = icon(R.drawable.ic_photo_camera, BRAND_DARK, 25);
        composer.addView(camera, lp(34, 34));
        composer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showComposer(); }
        });
        camera.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showComposer(); }
        });
        p.addView(composer, lp(-1, 64));
        space(p, 15);

        LinearLayout titleRow = horizontal();
        TextView latest = bold("تازه‌ترین نوشته‌ها", 17, INK);
        titleRow.addView(latest, new LinearLayout.LayoutParams(0, dp(34), 1));
        TextView refresh = text("تازه‌سازی ↻", 12, BRAND_DARK);
        titleRow.addView(refresh, lp(-2, 34));
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadFeed(); }
        });
        p.addView(titleRow);
        feedList = vertical();
        LinearLayout.LayoutParams flp = lp(-1, -2);
        flp.topMargin = dp(8);
        p.addView(feedList, flp);
        loadFeed();
    }

    private void addStories(LinearLayout parent) {
        LinearLayout block = vertical();
        pad(block, 12, 11, 12, 10);
        block.setBackground(bg(Color.WHITE, 17));
        TextView title = bold("دورهمی سخنک", 14, INK);
        block.addView(title);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = horizontal();
        String[] names = new String[] {"داستان من", "گفت‌وگو", "ایده‌ها", "هنر", "روزمره"};
        String[] letters = new String[] {"＋", "گ", "ا", "ه", "ر"};
        for (int i = 0; i < names.length; i++) {
            LinearLayout story = vertical();
            story.setGravity(Gravity.CENTER);
            TextView circle = bold(letters[i], 20, i == 0 ? BRAND_DARK : Color.WHITE);
            circle.setGravity(Gravity.CENTER);
            circle.setBackground(outlined(i == 0 ? Color.WHITE : BRAND, 35, BRAND));
            story.addView(circle, lp(54, 54));
            TextView name = text(names[i], 10, MUTED);
            name.setGravity(Gravity.CENTER);
            story.addView(name, lp(66, 24));
            row.addView(story, lp(66, 80));
            story.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showMessage("قابلیت استوری در به‌روزرسانی بعدی فعال می‌شود.");
                }
            });
        }
        hs.addView(row);
        LinearLayout.LayoutParams hp = lp(-1, 84);
        hp.topMargin = dp(7);
        block.addView(hs, hp);
        parent.addView(block, lp(-1, -2));
    }

    private void loadFeed() {
        if (feedList == null || token.length() == 0) return;
        final LinearLayout target = feedList;
        runRequest(new Work() {
            @Override public void run() throws Exception {
                JSONObject me = request("/api/me", null, true);
                JSONObject meUser = me.optJSONObject("user");
                if (meUser != null) {
                    currentUserId = meUser.optString("id", "");
                    if (displayName.length() == 0) displayName = meUser.optString("name", "");
                }
                JSONObject result = request(savedMode ? "/api/bookmarks" : "/api/feed", null, true);
                final JSONArray posts = result.optJSONArray("posts");
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (target == feedList) renderPosts(posts, target);
                    }
                });
            }
        }, new Done() { @Override public void run() { } });
    }

    private void renderPosts(JSONArray posts, LinearLayout target) {
        target.removeAllViews();
        if (posts == null || posts.length() == 0) {
            LinearLayout empty = vertical();
            empty.setGravity(Gravity.CENTER);
            pad(empty, 18, 28, 18, 28);
            empty.setBackground(bg(Color.WHITE, 18));
            TextView title = bold(savedMode ? "هنوز چیزی ذخیره نکردی" : "اینجا هنوز خلوته!", 17, INK);
            title.setGravity(Gravity.CENTER);
            empty.addView(title, lp(-1, 38));
            TextView sub = text(savedMode ? "با زدن آیکن ذخیره، نوشته‌ها اینجا می‌آیند." : "اولین نوشته را تو منتشر کن.", 13, MUTED);
            sub.setGravity(Gravity.CENTER);
            empty.addView(sub, lp(-1, 30));
            target.addView(empty, lp(-1, -2));
            return;
        }
        for (int i = 0; i < posts.length(); i++) {
            final JSONObject post = posts.optJSONObject(i);
            if (post != null) target.addView(postCard(post), lp(-1, -2));
        }
    }

    private View postCard(final JSONObject post) {
        LinearLayout card = vertical();
        pad(card, 14, 13, 14, 12);
        card.setBackground(bg(Color.WHITE, 18));
        LinearLayout.LayoutParams cp = lp(-1, -2);
        cp.bottomMargin = dp(12);
        card.setLayoutParams(cp);

        LinearLayout authorRow = horizontal();
        TextView avatar = bold(post.optString("name", "س").substring(0, 1), 16, Color.WHITE);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(bg(BRAND, 22));
        authorRow.addView(avatar, lp(42, 42));

        LinearLayout authorInfo = vertical();
        pad(authorInfo, 0, 0, 10, 0);
        TextView name = bold(post.optString("name", "کاربر"), 14, INK);
        authorInfo.addView(name);
        TextView handle = text("@" + post.optString("username", "user"), 11, MUTED);
        authorInfo.addView(handle);
        authorRow.addView(authorInfo, new LinearLayout.LayoutParams(0, -2, 1));

        ImageView more = icon(R.drawable.ic_more_horiz, MUTED, 25);
        authorRow.addView(more, lp(32, 34));
        more.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { postOptions(post); }
        });
        card.addView(authorRow);
        space(card, 12);

        TextView body = text(post.optString("body", ""), 15, INK);
        body.setGravity(Gravity.RIGHT | Gravity.TOP);
        body.setLineSpacing(dp(3), 1.0f);
        pad(body, 2, 0, 2, 4);
        card.addView(body, lp(-1, -2));

        TextView time = text(post.optString("created_at", ""), 10, MUTED);
        pad(time, 2, 7, 2, 7);
        card.addView(time);

        View divider = new View(this);
        divider.setBackgroundColor(LINE);
        card.addView(divider, lp(-1, 1));
        LinearLayout actions = horizontal();
        pad(actions, 0, 8, 0, 0);

        final boolean liked = post.optBoolean("liked_by_me");
        final ImageView likeIcon = icon(R.drawable.ic_favorite, liked ? PINK : MUTED, 23);
        TextView likeCount = text(String.valueOf(post.optInt("likes")), 12, MUTED);
        LinearLayout likeGroup = horizontal();
        likeGroup.addView(likeIcon, lp(28, 30));
        likeGroup.addView(likeCount, lp(-2, 30));
        actions.addView(likeGroup, lp(-2, 34));
        likeGroup.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                postAction("/api/like", post.optString("id"), "وضعیت پسندیدن تغییر کرد.");
            }
        });

        LinearLayout commentGroup = horizontal();
        ImageView commentIcon = icon(R.drawable.ic_comment, MUTED, 23);
        commentGroup.addView(commentIcon, lp(28, 30));
        commentGroup.addView(text(String.valueOf(post.optInt("comments")), 12, MUTED), lp(-2, 30));
        LinearLayout.LayoutParams cgp = lp(-2, 34);
        cgp.rightMargin = dp(17);
        actions.addView(commentGroup, cgp);
        commentGroup.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { commentDialog(post.optString("id")); }
        });

        View spacer = new View(this);
        actions.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        ImageView share = icon(R.drawable.ic_share, MUTED, 23);
        actions.addView(share, lp(34, 34));
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, post.optString("body", "") + "\n— سخنک");
                startActivity(Intent.createChooser(send, "اشتراک‌گذاری نوشته"));
            }
        });

        final ImageView save = icon(R.drawable.ic_save, post.optBoolean("bookmarked_by_me") ? BRAND_DARK : MUTED, 23);
        LinearLayout.LayoutParams sp = lp(34, 34);
        sp.leftMargin = dp(8);
        actions.addView(save, sp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                postAction("/api/bookmark", post.optString("id"), "وضعیت ذخیره تغییر کرد.");
            }
        });
        card.addView(actions);
        return card;
    }

    private void postAction(final String path, final String postId, final String success) {
        runRequest(new Work() {
            @Override public void run() throws Exception {
                JSONObject data = new JSONObject();
                data.put("post_id", postId);
                request(path, data, true);
            }
        }, new Done() {
            @Override public void run() {
                showMessage(success);
                loadFeed();
            }
        });
    }

    private void postOptions(final JSONObject post) {
        String[] options = new String[] {"دیدگاه‌ها", "اشتراک‌گذاری", "ذخیره نوشته"};
        new AlertDialog.Builder(this).setItems(options, new android.content.DialogInterface.OnClickListener() {
            @Override public void onClick(android.content.DialogInterface d, int which) {
                if (which == 0) commentDialog(post.optString("id"));
                else if (which == 1) {
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_TEXT, post.optString("body", "") + "\n— سخنک");
                    startActivity(Intent.createChooser(send, "اشتراک‌گذاری"));
                } else postAction("/api/bookmark", post.optString("id"), "ذخیره به‌روزرسانی شد.");
            }
        }).show();
    }

    private void showComposer() {
        currentTab = 2;
        final LinearLayout p = screen("انتشار", false, 2);
        TextView title = bold("حرفی برای گفتن داری؟", 22, INK);
        p.addView(title, lp(-1, 48));
        TextView subtitle = text("نوشته‌ات را با جامعه سخنک به اشتراک بگذار.", 13, MUTED);
        p.addView(subtitle, lp(-1, 32));
        space(p, 14);
        final EditText post = new EditText(this);
        post.setTextColor(INK);
        post.setHintTextColor(MUTED);
        post.setHint("اینجا بنویس...");
        post.setTextSize(16);
        post.setGravity(Gravity.TOP | Gravity.RIGHT);
        post.setMinLines(7);
        post.setMaxLines(12);
        post.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        pad(post, 15, 14, 15, 14);
        post.setBackground(outlined(Color.WHITE, 17, LINE));
        p.addView(post, lp(-1, 190));
        space(p, 14);
        TextView publish = pill("انتشار نوشته  ↗", BRAND, Color.WHITE);
        p.addView(publish, lp(-1, 54));
        publish.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String value = post.getText().toString().trim();
                if (value.length() == 0) {
                    alert("اول متن نوشته‌ات را وارد کن.");
                    return;
                }
                runRequest(new Work() {
                    @Override public void run() throws Exception {
                        JSONObject data = new JSONObject();
                        data.put("body", value);
                        request("/api/posts", data, true);
                    }
                }, new Done() {
                    @Override public void run() {
                        showMessage("نوشته‌ات منتشر شد! ✨");
                        showHome();
                    }
                });
            }
        });
    }

    private void showSearch() {
        currentTab = 1;
        final LinearLayout p = screen("جست‌وجو", false, 1);
        TextView title = bold("آدم‌های تازه را پیدا کن", 19, INK);
        p.addView(title, lp(-1, 42));
        final EditText query = input("نام یا نام کاربری...", false);
        p.addView(query, lp(-1, 54));
        space(p, 10);
        TextView search = pill("جست‌وجو", BRAND, Color.WHITE);
        p.addView(search, lp(-1, 50));
        final LinearLayout results = vertical();
        LinearLayout.LayoutParams rp = lp(-1, -2);
        rp.topMargin = dp(16);
        p.addView(results, rp);
        search.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String q = query.getText().toString().trim();
                if (q.length() < 2) {
                    alert("حداقل دو نویسه وارد کن.");
                    return;
                }
                runRequest(new Work() {
                    @Override public void run() throws Exception {
                        final JSONObject data = request("/api/users?q=" + URLEncoder.encode(q, "UTF-8"), null, true);
                        final JSONArray users = data.optJSONArray("users");
                        runOnUiThread(new Runnable() {
                            @Override public void run() { renderUsers(users, results); }
                        });
                    }
                }, new Done() { @Override public void run() { } });
            }
        });
    }

    private void renderUsers(JSONArray users, LinearLayout target) {
        target.removeAllViews();
        if (users == null || users.length() == 0) {
            target.addView(text("نتیجه‌ای پیدا نشد.", 14, MUTED), lp(-1, 48));
            return;
        }
        for (int i = 0; i < users.length(); i++) {
            final JSONObject user = users.optJSONObject(i);
            if (user == null) continue;
            LinearLayout row = horizontal();
            pad(row, 12, 10, 12, 10);
            row.setBackground(bg(Color.WHITE, 15));
            LinearLayout.LayoutParams rowp = lp(-1, -2);
            rowp.bottomMargin = dp(8);
            target.addView(row, rowp);
            TextView avatar = bold(user.optString("name", "س").substring(0, 1), 16, Color.WHITE);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(bg(BRAND, 22));
            row.addView(avatar, lp(42, 42));
            LinearLayout info = vertical();
            pad(info, 10, 0, 8, 0);
            info.addView(bold(user.optString("name", "کاربر"), 14, INK));
            info.addView(text("@" + user.optString("username", ""), 11, MUTED));
            row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
            final String uid = user.optString("id", "");
            TextView follow = pill(user.optBoolean("following") ? "دنبال می‌کنی" : "دنبال‌کردن", BRAND, Color.WHITE);
            row.addView(follow, lp(-2, 38));
            follow.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    runRequest(new Work() {
                        @Override public void run() throws Exception {
                            JSONObject data = new JSONObject();
                            data.put("user_id", uid);
                            request("/api/follow", data, true);
                        }
                    }, new Done() {
                        @Override public void run() { showMessage("درخواست دنبال‌کردن ثبت شد."); }
                    });
                }
            });
        }
    }

    private void showNotifications() {
        final LinearLayout p = screen("اعلان‌ها", false, 3);
        final LinearLayout list = vertical();
        p.addView(bold("خبرهای تازه", 19, INK), lp(-1, 42));
        p.addView(list, lp(-1, -2));
        runRequest(new Work() {
            @Override public void run() throws Exception {
                final JSONObject result = request("/api/notifications", null, true);
                request("/api/notifications/read", new JSONObject(), true);
                final JSONArray items = result.optJSONArray("notifications");
                runOnUiThread(new Runnable() {
                    @Override public void run() { renderNotifications(items, list); }
                });
            }
        }, new Done() { @Override public void run() { } });
    }

    private void renderNotifications(JSONArray items, LinearLayout list) {
        list.removeAllViews();
        if (items == null || items.length() == 0) {
            TextView empty = text("فعلاً اعلان تازه‌ای نداری. وقتی کسی با نوشته‌هایت تعامل کند، اینجا باخبر می‌شوی.", 14, MUTED);
            pad(empty, 16, 18, 16, 18);
            empty.setBackground(bg(Color.WHITE, 16));
            list.addView(empty, lp(-1, -2));
            return;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String kind = item.optString("kind", "");
            String message = "یک فعالیت تازه انجام داد.";
            if ("like".equals(kind)) message = "نوشته‌ات را پسندید.";
            else if ("comment".equals(kind)) message = "برای نوشته‌ات دیدگاه گذاشت.";
            else if ("follow".equals(kind)) message = "دنبالت کرد.";
            LinearLayout row = horizontal();
            pad(row, 13, 12, 13, 12);
            row.setBackground(bg(Color.WHITE, 15));
            LinearLayout.LayoutParams rp = lp(-1, -2);
            rp.bottomMargin = dp(8);
            list.addView(row, rp);
            TextView avatar = bold("●", 17, BRAND);
            row.addView(avatar, lp(35, 35));
            LinearLayout info = vertical();
            pad(info, 10, 0, 0, 0);
            info.addView(bold(item.optString("actor_name", "کاربر"), 14, INK));
            info.addView(text(message, 12, MUTED));
            row.addView(info, lp(-1, -2));
        }
    }

    private void showProfile() {
        currentTab = 4;
        final LinearLayout p = screen("پروفایل", false, 4);
        LinearLayout profile = vertical();
        profile.setGravity(Gravity.CENTER);
        pad(profile, 16, 18, 16, 18);
        profile.setBackground(bg(Color.WHITE, 18));
        TextView avatar = bold(initials(), 32, Color.WHITE);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(bg(BRAND, 45));
        profile.addView(avatar, lp(86, 86));
        TextView name = bold(displayName.length() == 0 ? "کاربر سخنک" : displayName, 19, INK);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = lp(-1, 38);
        np.topMargin = dp(8);
        profile.addView(name, np);
        TextView handle = text("@" + username, 13, MUTED);
        handle.setGravity(Gravity.CENTER);
        profile.addView(handle, lp(-1, 26));
        p.addView(profile, lp(-1, -2));
        space(p, 14);

        TextView edit = pill("ویرایش پروفایل", BRAND, Color.WHITE);
        p.addView(edit, lp(-1, 48));
        edit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editProfile(); }
        });
        space(p, 9);
        TextView saved = pill("نوشته‌های ذخیره‌شده  ☆", Color.WHITE, BRAND_DARK);
        saved.setBackground(outlined(Color.WHITE, 14, LINE));
        p.addView(saved, lp(-1, 48));
        saved.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSaved(); }
        });
        space(p, 9);
        TextView logout = pill("خروج از حساب", Color.rgb(255, 239, 242), PINK);
        p.addView(logout, lp(-1, 48));
        logout.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                    .setMessage("از حساب سخنک خارج می‌شوی؟")
                    .setNegativeButton("لغو", null)
                    .setPositiveButton("خروج", new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) { clearSession(); }
                    }).show();
            }
        });
    }

    private void showSaved() {
        savedMode = true;
        final LinearLayout p = screen("ذخیره‌شده‌ها", false, 4);
        TextView heading = bold("نوشته‌هایی که نگه داشتی", 18, INK);
        p.addView(heading, lp(-1, 42));
        feedList = vertical();
        p.addView(feedList, lp(-1, -2));
        loadFeed();
    }

    private void clearSession() {
        getSharedPreferences("sokhanak", MODE_PRIVATE).edit().clear().apply();
        token = "";
        username = "";
        displayName = "";
        currentUserId = "";
        showWelcome();
    }

    private void editProfile() {
        runRequest(new Work() {
            @Override public void run() throws Exception {
                final JSONObject response = request("/api/me", null, true);
                final JSONObject user = response.optJSONObject("user");
                final JSONObject stats = response.optJSONObject("stats");
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        final LinearLayout box = vertical();
                        pad(box, 18, 8, 18, 8);
                        final EditText name = input("نام نمایشی", false);
                        name.setText(user == null ? displayName : user.optString("name", displayName));
                        final EditText bio = input("درباره من", false);
                        if (user != null) bio.setText(user.optString("bio", ""));
                        box.addView(name, lp(-1, 52));
                        space(box, 10);
                        box.addView(bio, lp(-1, 52));
                        String statsText = stats == null ? "" :
                            "نوشته‌ها: " + stats.optInt("posts") + "   دنبال‌کننده: " +
                            stats.optInt("followers") + "   دنبال‌شونده: " + stats.optInt("following");
                        new AlertDialog.Builder(MainActivity.this)
                            .setTitle("ویرایش پروفایل")
                            .setMessage(statsText)
                            .setView(box)
                            .setNegativeButton("لغو", null)
                            .setPositiveButton("ذخیره", new android.content.DialogInterface.OnClickListener() {
                                @Override public void onClick(android.content.DialogInterface d, int w) {
                                    final String newName = name.getText().toString().trim();
                                    final String newBio = bio.getText().toString().trim();
                                    if (newName.length() < 2 || newBio.length() > 160) {
                                        alert("نام باید حداقل دو نویسه و معرفی حداکثر ۱۶۰ نویسه باشد.");
                                        return;
                                    }
                                    runRequest(new Work() {
                                        @Override public void run() throws Exception {
                                            JSONObject data = new JSONObject();
                                            data.put("name", newName);
                                            data.put("bio", newBio);
                                            request("/api/profile", data, true);
                                        }
                                    }, new Done() {
                                        @Override public void run() {
                                            displayName = newName;
                                            getSharedPreferences("sokhanak", MODE_PRIVATE).edit().putString("name", displayName).apply();
                                            showProfile();
                                        }
                                    });
                                }
                            }).show();
                    }
                });
            }
        }, new Done() { @Override public void run() { } });
    }

    private void commentDialog(final String postId) {
        final JSONArray[] comments = new JSONArray[] { new JSONArray() };
        runRequest(new Work() {
            @Override public void run() throws Exception {
                JSONObject response = request("/api/comments?post_id=" + URLEncoder.encode(postId, "UTF-8"), null, true);
                comments[0] = response.optJSONArray("comments");
            }
        }, new Done() {
            @Override public void run() {
                LinearLayout box = vertical();
                pad(box, 16, 6, 16, 4);
                ScrollView scroll = new ScrollView(MainActivity.this);
                LinearLayout rows = vertical();
                JSONArray data = comments[0];
                if (data == null || data.length() == 0) {
                    rows.addView(text("هنوز دیدگاهی ثبت نشده؛ اولین نفر باش!", 13, MUTED), lp(-1, 46));
                } else {
                    for (int i = 0; i < data.length(); i++) {
                        JSONObject c = data.optJSONObject(i);
                        if (c == null) continue;
                        TextView line = text(c.optString("name", "کاربر") + "  @" +
                            c.optString("username", "") + "\n" + c.optString("body", ""), 13, INK);
                        pad(line, 10, 9, 10, 9);
                        line.setBackground(bg(BG, 12));
                        LinearLayout.LayoutParams cp = lp(-1, -2);
                        cp.bottomMargin = dp(7);
                        rows.addView(line, cp);
                    }
                }
                scroll.addView(rows);
                box.addView(scroll, lp(-1, 210));
                final EditText input = input("دیدگاهت را بنویس...", false);
                LinearLayout.LayoutParams inp = lp(-1, 52);
                inp.topMargin = dp(10);
                box.addView(input, inp);
                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("دیدگاه‌ها")
                    .setView(box)
                    .setNegativeButton("بستن", null)
                    .setPositiveButton("ارسال", new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {
                            final String body = input.getText().toString().trim();
                            if (body.length() == 0) {
                                alert("متن دیدگاه خالی است.");
                                return;
                            }
                            runRequest(new Work() {
                                @Override public void run() throws Exception {
                                    JSONObject data = new JSONObject();
                                    data.put("post_id", postId);
                                    data.put("body", body);
                                    request("/api/comments", data, true);
                                }
                            }, new Done() {
                                @Override public void run() {
                                    showMessage("دیدگاه ارسال شد.");
                                    if (savedMode) showSaved(); else showHome();
                                }
                            });
                        }
                    }).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdownNow();
    }
}
