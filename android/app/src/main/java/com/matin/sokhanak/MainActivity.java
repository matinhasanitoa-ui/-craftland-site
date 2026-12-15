package com.matin.sokhanak;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.content.*;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final String API = "https://sokhanak-api.matinhasani-toa.workers.dev";
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private String token = "", username = "", displayName = "";
    private LinearLayout root, content;
    private EditText emailField, passwordField, nameField, userField, postField;
    private int bg = Color.rgb(10,14,30), panel = Color.rgb(22,29,53), accent = Color.rgb(87,220,235);
    private JSONObject request(String path, JSONObject data, boolean secured) throws Exception {
        HttpURLConnection c = (HttpURLConnection)new URL(API + path).openConnection();
        c.setRequestMethod(data == null ? "GET" : "POST");
        c.setConnectTimeout(12000); c.setReadTimeout(12000);
        c.setRequestProperty("Content-Type","application/json; charset=utf-8");
        if (secured && token.length()>0) c.setRequestProperty("Authorization","Bearer "+token);
        if(data!=null){c.setDoOutput(true);OutputStream o=c.getOutputStream();o.write(data.toString().getBytes(StandardCharsets.UTF_8));o.close();}
        int code=c.getResponseCode(); InputStream in=code>=200&&code<300?c.getInputStream():c.getErrorStream();
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))>0)out.write(b,0,n);in.close();
        JSONObject result=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));if(code<200||code>=300)throw new Exception(result.optString("error","خطا در ارتباط"));return result;
    }
    public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);showWelcome();}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.RIGHT);t.setTypeface(Typeface.DEFAULT,Typeface.NORMAL);return t;}
    private void base(String title){
        root=new LinearLayout(this);root.setOrientation(1);root.setPadding(22,18,22,12);root.setBackgroundColor(bg);
        setContentView(root);
        TextView logo=text("◉  سخنک",27,Color.WHITE);logo.setTypeface(Typeface.DEFAULT,Typeface.BOLD);logo.setGravity(Gravity.CENTER);logo.setPadding(8,12,8,18);root.addView(logo);
        TextView heading=text(title,22,Color.WHITE);heading.setTypeface(null,Typeface.BOLD);heading.setPadding(0,8,0,14);root.addView(heading);
        ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        content=new LinearLayout(this);content.setOrientation(1);scroll.addView(content);
    }
    private EditText field(String hint,boolean pass){
        EditText e=new EditText(this);e.setSingleLine(true);e.setTextColor(Color.WHITE);e.setHintTextColor(0xff9aa8c8);e.setHint(hint);e.setTextSize(15);e.setPadding(16,12,16,12);e.setBackground(shape(panel,18));if(pass)e.setInputType(129);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=12;content.addView(e,lp);return e;
    }
    private void button(String label,Runnable action){
        TextView b=text(label,16,bg);b.setGravity(Gravity.CENTER);b.setTypeface(null,Typeface.BOLD);b.setPadding(16,15,16,15);b.setBackground(shape(accent,18));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=12;content.addView(b,lp);b.setOnClickListener(v->action.run());
    }
    private void note(String s){TextView t=text(s,13,0xffaebbd7);t.setGravity(Gravity.CENTER);t.setPadding(4,8,4,8);content.addView(t);}
    private void busy(Runnable work,Runnable done){
        hideKeyboard();Toast.makeText(this,"در حال انجام…",Toast.LENGTH_SHORT).show();
        io.execute(()->{try{work.run();runOnUiThread(done);}catch(Exception e){runOnUiThread(()->new AlertDialog.Builder(this).setMessage(e.getMessage()).setPositiveButton("باشه",null).show());}});
    }
    private void hideKeyboard(){try{((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);}catch(Exception ignored){}}
    private void showWelcome(){
        base("به گفت‌وگوهای تازه خوش آمدی");
        note("یک حساب بساز و به جمع سخنک بپیوند.");
        button("ادامه با ایمیل",()->showRegister());
        button("قبلاً حساب ساخته‌ام | ورود",()->showLogin());
        note("نسخهٔ آزمایشی اولیه · سخنک");
    }
    private void showRegister(){
        base("ساخت حساب · مرحله ۱ از ۲");
        emailField=field("ایمیل",false);nameField=field("نام نمایشی",false);userField=field("نام کاربری (حداقل ۶ حرف)",false);passwordField=field("رمز عبور (حداقل ۸ نویسه)",true);
        button("ساخت حساب و ورود",()->{
            String email=emailField.getText().toString().trim(),name=nameField.getText().toString().trim(),user=userField.getText().toString().trim(),pass=passwordField.getText().toString();
            if(!email.matches("^\\S+@\\S+\\.\\S+$")||name.length()<2||user.length()<6||pass.length()<8){new AlertDialog.Builder(this).setMessage("ایمیل، نام و رمز عبور را بررسی کن.").setPositiveButton("باشه",null).show();return;}
            busy(()->{JSONObject d=new JSONObject();d.put("email",email);d.put("name",name);d.put("username",user);d.put("password",pass);JSONObject r=request("/api/register",d,false);token=r.getString("token");JSONObject u=r.getJSONObject("user");username=u.optString("username");displayName=u.optString("name");getSharedPreferences("sokhanak",0).edit().putString("token",token).putString("username",username).putString("name",displayName).apply();},()->showFeed());
        });
        note("با ساخت حساب، اطلاعاتت روی سرور ذخیره می‌شود.");
    }
    private void showLogin(){
        base("ورود به سخنک");emailField=field("ایمیل",false);passwordField=field("رمز عبور",true);
        button("ورود",()->{busy(()->{JSONObject d=new JSONObject();d.put("email",emailField.getText().toString().trim());d.put("password",passwordField.getText().toString());JSONObject r=request("/api/login",d,false);token=r.getString("token");JSONObject u=r.getJSONObject("user");username=u.optString("username");displayName=u.optString("name");getSharedPreferences("sokhanak",0).edit().putString("token",token).putString("username",username).putString("name",displayName).apply();},()->showFeed());});
        note("ورود با ایمیل و رمز عبور");
    }
    private void showFeed(){
        if(token.length()==0){token=getSharedPreferences("sokhanak",0).getString("token","");username=getSharedPreferences("sokhanak",0).getString("username","");displayName=getSharedPreferences("sokhanak",0).getString("name","");}
        base("خانه");
        TextView profile=text("سلام "+displayName+"   @"+username,14,accent);profile.setPadding(12,12,12,16);content.addView(profile);
        postField=field("چه چیزی دوست داری بگویی؟",false);button("انتشار پست",()->{String body=postField.getText().toString().trim();if(body.length()==0)return;busy(()->{JSONObject d=new JSONObject();d.put("body",body);request("/api/posts",d,true);},()->showFeed());});
        button("تازه‌سازی",()->loadFeed());
        loadFeed();
    }
    private void loadFeed(){
        busy(()->{JSONObject r=request("/api/feed",null,true);JSONArray a=r.optJSONArray("posts");runOnUiThread(()->renderPosts(a));},()->{});
    }
    private void renderPosts(JSONArray posts){
        if(posts==null)return;
        for(int i=0;i<posts.length();i++){JSONObject p=posts.optJSONObject(i);if(p==null)continue;
            LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(16,14,16,14);card.setBackground(shape(panel,20));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=12;content.addView(card,cp);
            TextView who=text(p.optString("name")+"  @"+p.optString("username"),13,accent);card.addView(who);
            TextView body=text(p.optString("body"),16,Color.WHITE);body.setPadding(0,12,0,12);card.addView(body);
            TextView stats=text("♥ "+p.optInt("likes")+"     نظرها: "+p.optInt("comments"),12,0xffaebbd7);card.addView(stats);
            TextView like=text("♡  پسندیدن",14,accent);like.setPadding(0,12,0,0);card.addView(like);like.setOnClickListener(v->{busy(()->{JSONObject d=new JSONObject();d.put("post_id",p.optString("id"));request("/api/like",d,true);},()->loadFeed());});
            TextView comment=text("نوشتن نظر",14,accent);comment.setPadding(0,10,0,0);card.addView(comment);comment.setOnClickListener(v->commentDialog(p.optString("id")));
        }
        if(posts.length()==0)note("هنوز پستی وجود ندارد. اولین پست را منتشر کن!");
    }
    private void commentDialog(String postId){
        EditText input=new EditText(this);input.setHint("نظر تو…");new AlertDialog.Builder(this).setTitle("ثبت نظر").setView(input).setNegativeButton("لغو",null).setPositiveButton("ارسال",(d,w)->busy(()->{JSONObject x=new JSONObject();x.put("post_id",postId);x.put("body",input.getText().toString());request("/api/comments",x,true);},()->loadFeed())).show();
    }
    protected void onDestroy(){super.onDestroy();io.shutdown();}
}