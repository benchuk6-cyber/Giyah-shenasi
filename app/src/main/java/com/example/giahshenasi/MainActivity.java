package com.example.giahshenasi;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.graphics.Color;
import android.media.ToneGenerator;
import android.media.AudioManager;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MainActivity extends Activity {
 private final int GREEN=Color.rgb(21,102,58), BG=Color.rgb(246,250,245);
 private final int PICK=11,CAPTURE=12,IMPORT=13;
 private JSONArray catalog=new JSONArray();
 private LinearLayout root,output;
 private TextView title,info,signature;
 private EditText searchField, apiField;
 private Uri photo;
 private boolean english=false, started=false, largeCatalog=false;
 private String lastScientific="", lastScore="";
 private String fa(String f,String e){return english?e:f;}
 @Override public void onCreate(Bundle b){super.onCreate(b);
  english=getPreferences(0).getBoolean("en",false); largeCatalog=getPreferences(0).getBoolean("tier",false);
  try {String data=getPreferences(0).getString("plants",""); if(data.isEmpty())data=read(getAssets().open("plants.json"));catalog=new JSONArray(data);}catch(Exception e){catalog=new JSONArray();}
  draw();
 }
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(24,58,38));t.setPadding(8,12,8,12);return t;}
 private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(GREEN);return b;}
 private void addButton(String name,Runnable run){Button b=button(name);root.addView(b);b.setOnClickListener(v->{begin();run.run();});}
 private void begin(){if(!started){started=true;if(signature!=null){signature.animate().alpha(0f).setDuration(750).withEndAction(()->signature.setVisibility(View.GONE)).start();}}}
 private void draw(){
  ScrollView sc=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(24,20,24,36);root.setBackgroundColor(BG);root.setLayoutDirection(english?View.LAYOUT_DIRECTION_LTR:View.LAYOUT_DIRECTION_RTL);
  sc.addView(root);setContentView(sc);
  LinearLayout languages=new LinearLayout(this);root.addView(languages);
  Button persian=button("فارسی");Button eng=button("English");languages.addView(persian);languages.addView(eng);
  persian.setOnClickListener(v->changeLanguage(false));eng.setOnClickListener(v->changeLanguage(true));
  TextView lettuce=text("🥬",76);lettuce.setGravity(Gravity.CENTER);root.addView(lettuce);
  title=text(fa("گیاه‌شناسی","Plant Identifier"),30);title.setTextColor(GREEN);title.setGravity(Gravity.CENTER);root.addView(title);
  info=text("",15);root.addView(info);updateInfo();
  addButton(fa("📷 عکس‌برداری از برگ با دوربین","📷 Photograph a leaf"),()->camera());
  addButton(fa("🖼 انتخاب عکس از گالری","🖼 Choose from gallery"),()->{Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/jpeg");startActivityForResult(Intent.createChooser(i,fa("انتخاب تصویر JPEG","Choose JPEG image")),PICK);});
  apiField=new EditText(this);apiField.setSingleLine(true);apiField.setHint(fa("کلید API برای تشخیص آنلاین","Online identification API key"));root.addView(apiField);
  addButton(fa("🔎 شناسایی تصویر آنلاین","🔎 Identify image online"),()->identify());
  root.addView(text(fa("شناسایی تصویری آفلاین فعلاً فعال نیست؛ به مدل آموزش‌دیده نیاز دارد. در حالت آفلاین می‌توانید نام گیاه را جست‌وجو کنید.","Offline image recognition is not yet available; it needs a trained model. Offline name lookup is supported."),13));
  searchField=new EditText(this); searchField.setSingleLine(true);searchField.setHint(fa("نام گیاه به فارسی یا لاتین","Plant name in Persian or Latin"));root.addView(searchField);
  addButton(fa("🌱 جست‌وجوی آفلاین گیاه","🌱 Offline plant search"),()->search());
  addButton(fa("📂 واردکردن بانک گیاهان (JSON)","📂 Import plant catalog (JSON)"),()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");startActivityForResult(i,IMPORT);});
  addButton(fa("⬆ تغییر سقف اطلاعات ۵۰۰ / ۱۰۰۰","⬆ Switch catalog capacity 500 / 1000"),()->{largeCatalog=!largeCatalog;getPreferences(0).edit().putBoolean("tier",largeCatalog).apply();updateInfo();});
  output=new LinearLayout(this);output.setOrientation(LinearLayout.VERTICAL);root.addView(output);
  signature=text("نیکفر",32);signature.setGravity(Gravity.CENTER);signature.setTextColor(GREEN);root.addView(signature);
  if(started)signature.setVisibility(View.GONE);
 }
 private void changeLanguage(boolean en){if(en==english)return;begin();english=en;getPreferences(0).edit().putBoolean("en",en).apply();draw();}
 private void updateInfo(){info.setText(fa("بانک اطلاعاتی: "+catalog.length()+" مدخل | ظرفیت ورود: "+(largeCatalog?1000:500),"Catalog: "+catalog.length()+" entries | Import limit: "+(largeCatalog?1000:500)));}
 private void camera(){
  try {ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"giah_"+System.currentTimeMillis()+".jpg");values.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");
   Uri uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new Exception("Unable to create camera photo");photo=uri;
   Intent intent=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);intent.putExtra(MediaStore.EXTRA_OUTPUT,photo);intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);
   startActivityForResult(intent,CAPTURE);
  }catch(Exception ex){show(fa("دوربین در دسترس نیست: ","Camera unavailable: ")+ex.getMessage());}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
  if(result!=RESULT_OK)return;
  if(request==PICK && data!=null){photo=data.getData();show(fa("عکس انتخاب شد؛ برای بررسی، شناسایی آنلاین را بزنید.","Photo selected. Tap identify online."));}
  if(request==CAPTURE){show(fa("عکس ثبت شد؛ برای بررسی، شناسایی آنلاین را بزنید.","Photo captured. Tap identify online."));}
  if(request==IMPORT && data!=null && data.getData()!=null)importFile(data.getData());
 }
 private void importFile(Uri uri){try{JSONArray incoming=new JSONArray(read(getContentResolver().openInputStream(uri)));
   if(incoming.length()>(largeCatalog?1000:500))throw new Exception(fa("تعداد بیش از ظرفیت است","Too many records"));
   for(int k=0;k<incoming.length();k++){JSONObject p=incoming.getJSONObject(k);if(p.optString("scientific").trim().isEmpty()||p.optString("fa").trim().isEmpty())throw new Exception("Missing names in record "+(k+1));}
   catalog=incoming;getPreferences(0).edit().putString("plants",incoming.toString()).apply();updateInfo();show(fa("فهرست وارد شد.","Catalog imported."));
  }catch(Exception e){show(fa("خطا در فهرست: ","Catalog error: ")+e.getMessage());}}
 private void search(){String q=searchField.getText().toString().trim().toLowerCase(Locale.ROOT);
  output.removeAllViews();int count=0;for(int i=0;i<catalog.length();i++){JSONObject p=catalog.optJSONObject(i);if(p==null)continue;
   if(q.isEmpty()||p.optString("fa").toLowerCase(Locale.ROOT).contains(q)||p.optString("en").toLowerCase(Locale.ROOT).contains(q)||p.optString("scientific").toLowerCase(Locale.ROOT).contains(q)){
    renderPlant(p,fa("شناسایی با متن؛ درصد اطمینان تصویری ندارد.","Text lookup; no image confidence score."));count++;if(count>=20)break;
   }}if(count==0)unknown();}
 private void unknown(){output.removeAllViews();output.addView(text(fa("گیاه شناسایی نشد. عکس واضح‌تری تهیه کنید یا نام علمی را بررسی کنید.","Plant not identified. Try a clearer photo or verify the scientific name."),19));}
 private void renderPlant(JSONObject p,String certainty){
  output.addView(text("🌿 "+p.optString(english?"en":"fa",p.optString("scientific"))+"\n"+p.optString("scientific"),22));
  line(fa("نام بومی","Local name"),p.optString(english?"local_en":"local_fa",fa("وابسته به منطقه؛ ثبت نشده","Region-dependent; not recorded")));
  line(fa("قطعیت شناسایی","Identification confidence"),certainty);
  line(fa("کاربرد خوراکی انسان","Human food use"),value(p,"food"));
  line(fa("کاربرد دارویی و شواهد","Medicinal use and evidence"),value(p,"medicinal"));
  line(fa("مسمومیت برای انسان","Human toxicity"),value(p,"human_toxicity"));
  line(fa("مسمومیت برای دام","Livestock toxicity"),value(p,"livestock_toxicity"));
  line(fa("اثرات مخدر یا روان‌گردان","Narcotic or psychoactive effects"),value(p,"psychoactive"));
  line(fa("برگ / ساقه / ریشه قابل استفاده","Leaf / stem / root use"),value(p,"parts"));
  line(fa("روش استفاده توسط انسان","Human use instructions"),value(p,"directions"));
  output.addView(text(fa("⚠️ ناشناخته به معنی بی‌خطر نیست. تا تأیید متخصص از مصرف انسان یا دام خودداری کنید. بر اساس عکس درباره خوراکی، دارویی یا سمی بودن تصمیم نگیرید.","⚠️ Unknown does not mean safe. Do not feed or consume a plant without qualified verification. A photo alone is insufficient to establish food or medical safety."),14));
 }
 private String value(JSONObject p,String key){String s=p.optString(key+(english?"_en":"_fa"),"");return s.isEmpty()?fa("اطلاعات معتبر ثبت نشده","No verified data recorded"):s;}
 private void line(String name,String val){output.addView(text("• "+name+": "+val,16));}
 private String read(InputStream is)throws IOException{try(InputStream input=is;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=input.read(buf))!=-1){out.write(buf,0,n);if(out.size()>8_000_000)throw new IOException("File too large");}return out.toString("UTF-8");}}
 private void show(String msg){new AlertDialog.Builder(this).setTitle(fa("گیاه‌شناسی","Plant Identifier")).setMessage(msg).setPositiveButton(fa("باشه","OK"),null).show();}
 private void ding(){try{ToneGenerator tone=new ToneGenerator(AudioManager.STREAM_NOTIFICATION,75);tone.startTone(ToneGenerator.TONE_PROP_BEEP,170);new Handler(Looper.getMainLooper()).postDelayed(tone::release,400);}catch(Exception ignored){}}
 private void identify(){String key=apiField.getText().toString().trim();if(photo==null||key.isEmpty()){show(fa("ابتدا عکس و کلید سرویس را وارد کنید.","Select photo and enter your API key."));return;}
  output.removeAllViews();output.addView(text(fa("در حال شناسایی...","Identifying..."),18));
  new Thread(()->{String err=null;JSONObject species=null;double score=0;
   try {byte[] jpg;try(InputStream in=getContentResolver().openInputStream(photo);ByteArrayOutputStream bo=new ByteArrayOutputStream()){
     byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){bo.write(b,0,n);if(bo.size()>10_000_000)throw new IOException("Image exceeds 10 MB");}jpg=bo.toByteArray();}
    if(jpg.length<4||(jpg[0]&255)!=255||(jpg[1]&255)!=216)throw new IOException(fa("فقط تصویر JPEG پذیرفته می‌شود","Only JPEG supported"));
    String boundary="giah"+System.nanoTime();URL url=new URL("https://my-api.plantnet.org/v2/identify/all?api-key="+URLEncoder.encode(key,"UTF-8"));
    HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setRequestMethod("POST");c.setConnectTimeout(20000);c.setReadTimeout(45000);c.setDoOutput(true);c.setRequestProperty("Content-Type","multipart/form-data; boundary="+boundary);
    try(OutputStream o=c.getOutputStream()){
     o.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"images\"; filename=\"leaf.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));o.write(jpg);
     o.write(("\r\n--"+boundary+"\r\nContent-Disposition: form-data; name=\"organs\"\r\n\r\nleaf\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));}
    int code=c.getResponseCode();String data=read(code>=200&&code<300?c.getInputStream():c.getErrorStream());c.disconnect();if(code<200||code>=300)throw new IOException("API error "+code);
    JSONArray results=new JSONObject(data).optJSONArray("results");if(results!=null&&results.length()>0){JSONObject r=results.getJSONObject(0);score=r.optDouble("score",0);species=r.optJSONObject("species");}
   }catch(Exception ex){err=ex.getMessage();}
   final String error=err;final JSONObject sp=species;final double confidence=score;
   runOnUiThread(()->{output.removeAllViews();if(error!=null){show(fa("خطا در تشخیص: ","Identification error: ")+error);return;}if(sp==null||confidence<0.10){unknown();ding();return;}
     String scientific=sp.optString("scientificNameWithoutAuthor",sp.optString("scientificName",""));lastScientific=scientific;lastScore=String.format(Locale.US,"%.1f%%",confidence*100);
     JSONObject known=null;for(int i=0;i<catalog.length();i++){JSONObject p=catalog.optJSONObject(i);if(p!=null&&p.optString("scientific").equalsIgnoreCase(scientific)){known=p;break;}}
     if(known!=null)renderPlant(known,lastScore+fa(" (برآورد سرویس؛ نه تضمین)"," (service score; not a guarantee)"));
     else {JSONObject p=new JSONObject();try{p.put("fa",fa("نام فارسی در فهرست موجود نیست","Local/Persian name not available"));p.put("en",scientific);p.put("scientific",scientific);}catch(Exception ignored){}renderPlant(p,lastScore+fa("؛ اطلاعات کاربردی تأییدنشده", "; use data unavailable"));}
     ding();
   });
  }).start();
 }
}
