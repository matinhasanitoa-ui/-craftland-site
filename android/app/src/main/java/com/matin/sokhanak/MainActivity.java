package com.matin.sokhanak;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String API = "https://sokhanak-api.matinhasani-toa.workers.dev";
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final int BG = Color.rgb(9, 14, 29);
    private final int PANEL = Color.rgb(22, 31, 55);
    private final int CYAN = Color.rgb(91, 224, 235);
    private final int MUTED = Color.rgb(165, 181, 207);

    private String token = "";
    private String username = "";
    private String displayName = "";
    private LinearLayout root, content, postsContainer;
    private EditText emailField, passwordField, nameField, userField, postField;
    private boolean savedMode = false;
    private String currentUserId = "";
    private boolean savedMode = false;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        token = getSharedPreferences("sokhanak", MODE_PRIVATE).getString("token", "");
        username = getSharedPreferences("sokhanak", MODE_PRIVATE).getString("username", "");
        displayName = getSharedPreferences("sokhanak", MODE_PRIVATE).getString("name", "");
        if (token.length() > 0) showFeed(); else showWelcome();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private TextView makeText(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.RIGHT);
        return t;
    }

    private void base(String title) {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 14, 20, 12);
        root.setBackgroundColor(BG);
        setContentView(root);

        TextView logo = makeText("◉  سخنک", 27, Color.WHITE);
        logo.setGravity(Gravity.CENTER);
        logo.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        logo.setPadding(8, 12, 8, 18);
        root.addView(logo);

        TextView heading = makeText(title, 21, Color.WHITE);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        heading.setPadding(2, 4, 2, 14);
        root.addView(heading);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
    }

    private EditText field(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(MUTED);
        e.setHint(hint);
        e.setTextSize(15);
        e.setPadding(16, 11, 16, 11);
        e.setBackground(shape(PANEL, 17));
        if (password) e.setInputType(129);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = 11;
        content.addView(e, lp);
        return e;
    }

    private void button(String label, final Runnable action) {
        TextView b = makeText(label, 15, BG);
        b.setGravity(Gravity.CENTER);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setPadding(14, 14, 14, 14);
        b.setBackground(shape(CYAN, 17));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = 10;
        content.addView(b, lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
    }

    private void note(String value) {
        TextView t = makeText(value, 13, MUTED);
        t.setGravity(Gravity.CENTER);
        t.setPadding(4, 9, 4, 9);
        content.addView(t);
    }

    private void alert(String message) {
        new AlertDialog.Builder(this)
            .setMessage(message == null || message.length() == 0 ? "خطای نامشخص رخ داد." : message)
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
        HttpURLConnection connection = (HttpURLConnection)new URL(API + path).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("Accept", "application/json");
        if (data != null) {
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setDoOutput(true);
            OutputStream output = connection.getOutputStream();
            output.write(data.toString().getBytes(StandardCharsets.UTF_8));
            output.flush();
            output.close();
        } else {
            connection.setRequestMethod("GET");
        }
        if (secured && token.length() > 0) {
            connection.setRequestProperty("Authorization", "Bearer " + token);
        }

        int status = connection.getResponseCode();
        InputStream input = status >= 200 && status < 300
                ? connection.getInputStream() : connection.getErrorStream();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        if (input != null) {
            byte[] chunk = new byte[4096];
            int count;
            while ((count = input.read(chunk)) != -1) buffer.write(chunk, 0, count);
            input.close();
        }
        connection.disconnect();

        String response = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
        JSONObject result;
        try {
            result = new JSONObject(response);
        } catch (Exception parseError) {
            result = new JSONObject();
            result.put("error", response.length() == 0 ? "پاسخ سرور خالی بود." : response);
        }
        if (status < 200 || status >= 300) {
            throw new Exception(result.optString("error", "خطای ارتباط با سرور (" + status + ")"));
        }
        return result;
    }

    private void runRequest(final Work work, final Done done) {
        hideKeyboard();
        final ProgressBar progress = new ProgressBar(this);
        progress.setIndeterminate(true);
        if (root != null) root.addView(progress, new LinearLayout.LayoutParams(-2, -2));
        io.execute(new Runnable() {
            @Override public void run() {
                try {
                    work.run();
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (progress.getParent() != null) ((android.view.ViewGroup)progress.getParent()).removeView(progress);
                            if (!isFinishing()) done.run();
                        }
                    });
                } catch (final Exception error) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (progress.getParent() != null) ((android.view.ViewGroup)progress.getParent()).removeView(progress);
                            if (!isFinishing()) alert(error.getMessage());
                        }
                    });
                }
            }
        });
    }

    private interface Work { void run() throws Exception; }
    private interface Done { void run(); }

    private void showWelcome() {
        base("به سخنک خوش آمدی");
        note("اینجا می‌توانی نوشته‌هایت را منتشر کنی و گفت‌وگو کنی.");
        button("ساخت حساب با ایمیل", new Runnable() {
            @Override public void run() { showRegister(); }
        });
        button("ورود به حساب", new Runnable() {
            @Override public void run() { showLogin(); }
        });
        note("برای استفاده از سخنک به اینترنت نیاز داری.");
    }

    private void showRegister() {
        base("ساخت حساب کاربری");
        nameField = field("نام نمایشی", false);
        userField = field("نام کاربری؛ حداقل ۶ نویسه", false);
        emailField = field("ایمیل", false);
        passwordField = field("رمز عبور؛ حداقل ۸ نویسه", true);

        button("ساخت حساب", new Runnable() {
            @Override public void run() {
                final String name = nameField.getText().toString().trim();
                final String user = userField.getText().toString().trim();
                final String email = emailField.getText().toString().trim();
                final String password = passwordField.getText().toString();
                if (name.length() < 2 || user.length() < 6 ||
                    !email.matches("^\\S+@\\S+\\.\\S+$") || password.length() < 8) {
                    alert("نام، نام کاربری، ایمیل یا رمز عبور معتبر نیست.");
                    return;
                }
                runRequest(new Work() {
                    @Override public void run() throws Exception {
                        JSONObject body = new JSONObject();
                        body.put("name", name);
                        body.put("username", user);
                        body.put("email", email);
                        body.put("password", password);
                        JSONObject response = request("/api/register", body, false);
                        saveSession(response);
                    }
                }, new Done() {
                    @Override public void run() { showFeed(); }
                });
            }
        });
        button("قبلاً حساب دارم", new Runnable() {
            @Override public void run() { showLogin(); }
        });
    }

    private void showLogin() {
        base("ورود به سخنک");
        emailField = field("ایمیل", false);
        passwordField = field("رمز عبور", true);
        button("ورود", new Runnable() {
            @Override public void run() {
                final String email = emailField.getText().toString().trim();
                final String password = passwordField.getText().toString();
                if (email.length() == 0 || password.length() == 0) {
                    alert("ایمیل و رمز عبور را وارد کن.");
                    return;
                }
                runRequest(new Work() {
                    @Override public void run() throws Exception {
                        JSONObject body = new JSONObject();
                        body.put("email", email);
                        body.put("password", password);
                        JSONObject response = request("/api/login", body, false);
                        saveSession(response);
                    }
                }, new Done() {
                    @Override public void run() { showFeed(); }
                });
            }
        });
        button("بازگشت", new Runnable() {
            @Override public void run() { showWelcome(); }
        });
    }

    private void saveSession(JSONObject response) throws Exception {
        token = response.getString("token");
        JSONObject user = response.optJSONObject("user");
        if (user != null) {
            username = user.optString("username", "");
            displayName = user.optString("name", "");
        }
        getSharedPreferences("sokhanak", MODE_PRIVATE).edit()
            .putString("token", token)
            .putString("username", username)
            .putString("name", displayName)
            .apply();
    }

    private void showFeed() { showFeed(false); }

    private void showFeed(final boolean showSaved) {
        savedMode = showSaved;
        if (token.length() == 0) {
            showWelcome();
            return;
        }
        base("خانه");
        TextView profile = makeText("سلام " + displayName + "   @" + username, 14, CYAN);
        profile.setPadding(12, 12, 12, 14);
        profile.setBackground(shape(PANEL, 16));
        content.addView(profile);
        button(showSaved ? "نمایش همه نوشته‌ها" : "★ نوشته‌های ذخیره‌شده", new Runnable() {
            @Override public void run() { showFeed(!showSaved); }
        });
        button("ویرایش پروفایل", new Runnable() {
            @Override public void run() { editProfile(); }
        });

        postField = field("چه چیزی دوست داری بگویی؟", false);
        button("＋ انتشار نوشته", new Runnable() {
            @Override public void run() {
                final String body = postField.getText().toString().trim();
                if (body.length() == 0) {
                    alert("متن نوشته خالی است.");
                    return;
                }
                runRequest(new Work() {
                    @Override public void run() throws Exception {
                        JSONObject data = new JSONObject();
                        data.put("body", body);
                        request("/api/posts", data, true);
                    }
                }, new Done() {
                    @Override public void run() {
                        postField.setText("");
                        loadFeed();
                    }
                });
            }
        });
        button("تازه‌سازی نوشته‌ها", new Runnable() {
            @Override public void run() { loadFeed(); }
        });
        button("خروج از حساب", new Runnable() {
            @Override public void run() {
                getSharedPreferences("sokhanak", MODE_PRIVATE).edit().clear().apply();
                token = "";
                username = "";
                displayName = "";
                showWelcome();
            }
        });

        postsContainer = new LinearLayout(this);
        postsContainer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams postsParams = new LinearLayout.LayoutParams(-1, -2);
        postsParams.topMargin = 8;
        content.addView(postsContainer, postsParams);
        loadMyId();
        loadFeed();
    }

    private void loadMyId() {
        io.execute(new Runnable() {
            @Override public void run() {
                try {
                    JSONObject result = request("/api/me", null, true);
                    JSONObject user = result.optJSONObject("user");
                    if (user != null) currentUserId = user.optString("id", "");
                } catch (Exception ignored) { }
            }
        });
    }

    private void loadFeed() {
        if (token.length() == 0 || postsContainer == null) return;
        final String feedPath = savedMode ? "/api/bookmarks" : "/api/feed";
        final LinearLayout target = postsContainer;
        runRequest(new Work() {
            @Override public void run() throws Exception {
                final JSONObject response = request(feedPath, null, true);
                final JSONArray posts = response.optJSONArray("posts");
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (target == postsContainer) renderPosts(posts);
                    }
                });
            }
        }, new Done() { @Override public void run() { } });
    }

    private void renderPosts(JSONArray posts) {
        if (postsContainer == null) return;
        postsContainer.removeAllViews();
        if (posts == null || posts.length() == 0) {
            TextView empty = makeText("هنوز نوشته‌ای منتشر نشده است. اولین نفر باش!", 14, MUTED);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(12, 24, 12, 24);
            postsContainer.addView(empty);
            return;
        }

        for (int i = 0; i < posts.length(); i++) {
            final JSONObject post = posts.optJSONObject(i);
            if (post == null) continue;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(16, 14, 16, 14);
            card.setBackground(shape(PANEL, 19));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.bottomMargin = 12;
            postsContainer.addView(card, cardParams);

            TextView author = makeText(post.optString("name", "کاربر") + "   @" +
                    post.optString("username", "user"), 13, CYAN);
            card.addView(author);

            TextView body = makeText(post.optString("body", ""), 16, Color.WHITE);
            body.setPadding(0, 12, 0, 12);
            card.addView(body);

            TextView counts = makeText("♥ " + post.optInt("likes") +
                    "     دیدگاه‌ها: " + post.optInt("comments"), 12, MUTED);
            card.addView(counts);

            TextView like = makeText(post.optBoolean("liked_by_me") ? "♥  پسندیده‌ای" : "♡  پسندیدن", 14, CYAN);
            like.setPadding(0, 13, 0, 4);
            card.addView(like);
            like.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    runRequest(new Work() {
                        @Override public void run() throws Exception {
                            JSONObject data = new JSONObject();
                            data.put("post_id", post.optString("id"));
                            request("/api/like", data, true);
                        }
                    }, new Done() {
                        @Override public void run() { loadFeed(); }
                    });
                }
            });

            TextView bookmark = makeText(post.optBoolean("bookmarked_by_me") ? "★  حذف از ذخیره‌ها" : "☆  ذخیره نوشته", 14, CYAN);
            bookmark.setPadding(0, 9, 0, 2);
            card.addView(bookmark);
            bookmark.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    runRequest(new Work() {
                        @Override public void run() throws Exception {
                            JSONObject data = new JSONObject();
                            data.put("post_id", post.optString("id"));
                            request("/api/bookmark", data, true);
                        }
                    }, new Done() { @Override public void run() { loadFeed(); } });
                }
            });

            if (!post.optString("user_id").equals(getCurrentUserId())) {
                TextView follow = makeText(post.optBoolean("following") ? "دنبال می‌کنی · لغو دنبال‌کردن" : "＋ دنبال‌کردن نویسنده", 13, CYAN);
                follow.setPadding(0, 9, 0, 2);
                card.addView(follow);
                follow.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        runRequest(new Work() {
                            @Override public void run() throws Exception {
                                JSONObject data = new JSONObject();
                                data.put("user_id", post.optString("user_id"));
                                request("/api/follow", data, true);
                            }
                        }, new Done() { @Override public void run() { loadFeed(); } });
                    }
                });
            }

            TextView bookmark = makeText(post.optBoolean("bookmarked_by_me") ? "★  حذف از ذخیره‌ها" : "☆  ذخیره نوشته", 14, CYAN);
            bookmark.setPadding(0, 9, 0, 2);
            card.addView(bookmark);
            bookmark.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    runRequest(new Work() {
                        @Override public void run() throws Exception {
                            JSONObject data = new JSONObject();
                            data.put("post_id", post.optString("id"));
                            request("/api/bookmark", data, true);
                        }
                    }, new Done() { @Override public void run() { loadFeed(); } });
                }
            });

            if (currentUserId.length() > 0 && !post.optString("user_id").equals(currentUserId)) {
                TextView follow = makeText(post.optBoolean("following") ? "دنبال می‌کنی · لغو دنبال‌کردن" : "＋ دنبال‌کردن نویسنده", 13, CYAN);
                follow.setPadding(0, 9, 0, 2);
                card.addView(follow);
                follow.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        runRequest(new Work() {
                            @Override public void run() throws Exception {
                                JSONObject data = new JSONObject();
                                data.put("user_id", post.optString("user_id"));
                                request("/api/follow", data, true);
                            }
                        }, new Done() { @Override public void run() { loadFeed(); } });
                    }
                });
            }

            TextView comment = makeText("نوشتن دیدگاه", 14, CYAN);
            comment.setPadding(0, 8, 0, 2);
            card.addView(comment);
            comment.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { commentDialog(post.optString("id")); }
            });
        }
    }

    private String currentUserId = "";

    private String getCurrentUserId() { return currentUserId; }

    private void editProfile() {
        runRequest(new Work() {
            @Override public void run() throws Exception {
                final JSONObject result = request("/api/me", null, true);
                final JSONObject user = result.optJSONObject("user");
                final JSONObject stats = result.optJSONObject("stats");
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (user != null) currentUserId = user.optString("id", "");
                        final LinearLayout box = new LinearLayout(MainActivity.this);
                        box.setPadding(18, 8, 18, 4);
                        box.setOrientation(LinearLayout.VERTICAL);
                        final EditText name = new EditText(MainActivity.this);
                        name.setHint("نام نمایشی");
                        name.setText(displayName);
                        final EditText bio = new EditText(MainActivity.this);
                        bio.setHint("درباره من (حداکثر ۱۶۰ نویسه)");
                        if (user != null) bio.setText(user.optString("bio", ""));
                        box.addView(name); box.addView(bio);
                        String statText = stats == null ? "" : "نوشته‌ها: " + stats.optInt("posts") + "   دنبال‌کننده: " + stats.optInt("followers") + "   دنبال‌شونده: " + stats.optInt("following");
                        new AlertDialog.Builder(MainActivity.this).setTitle("پروفایل من · @" + username).setMessage(statText).setView(box).setNegativeButton("لغو", null).setPositiveButton("ذخیره", new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface dialog, int which) {
                                final String newName = name.getText().toString().trim();
                                final String newBio = bio.getText().toString().trim();
                                runRequest(new Work() {
                                    @Override public void run() throws Exception {
                                        JSONObject data = new JSONObject(); data.put("name", newName); data.put("bio", newBio); request("/api/profile", data, true);
                                    }
                                }, new Done() {
                                    @Override public void run() { displayName = newName; getSharedPreferences("sokhanak", MODE_PRIVATE).edit().putString("name", displayName).apply(); showFeed(savedMode); }
                                });
                            }
                        }).show();
                    }
                });
            }
        }, new Done() { @Override public void run() { } });
    }

    private void commentDialog(final String postId) {
        final JSONArray[] loadedComments = new JSONArray[] { new JSONArray() };
        runRequest(new Work() {
            @Override
            public void run() throws Exception {
                JSONObject result = request("/api/comments?post_id=" + postId, null, true);
                loadedComments[0] = result.optJSONArray("comments");
            }
        }, new Done() {
            @Override
            public void run() {
                LinearLayout box = new LinearLayout(MainActivity.this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setPadding(20, 8, 20, 4);

                TextView list = makeText("", 14, Color.WHITE);
                list.setGravity(Gravity.RIGHT);
                StringBuilder lines = new StringBuilder();
                JSONArray comments = loadedComments[0];
                if (comments == null || comments.length() == 0) {
                    lines.append("هنوز دیدگاهی ثبت نشده است.");
                } else {
                    for (int i = 0; i < comments.length(); i++) {
                        JSONObject item = comments.optJSONObject(i);
                        if (item != null) {
                            lines.append(item.optString("name", "کاربر"))
                                 .append("  @").append(item.optString("username", ""))
                                 .append("\n")
                                 .append(item.optString("body", ""))
                                 .append("\n\n");
                        }
                    }
                }
                list.setText(lines.toString());
                box.addView(list);

                final EditText input = new EditText(MainActivity.this);
                input.setHint("دیدگاهت را بنویس…");
                box.addView(input);

                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("دیدگاه‌ها")
                    .setView(box)
                    .setNegativeButton("بستن", null)
                    .setPositiveButton("ارسال", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface dialog, int which) {
                            final String body = input.getText().toString().trim();
                            if (body.length() == 0) {
                                alert("متن دیدگاه خالی است.");
                                return;
                            }
                            runRequest(new Work() {
                                @Override
                                public void run() throws Exception {
                                    JSONObject data = new JSONObject();
                                    data.put("post_id", postId);
                                    data.put("body", body);
                                    request("/api/comments", data, true);
                                }
                            }, new Done() {
                                @Override
                                public void run() { loadFeed(); }
                            });
                        }
                    })
                    .show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        io.shutdownNow();
    }
}
