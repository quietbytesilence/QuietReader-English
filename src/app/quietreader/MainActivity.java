package app.quietreader;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

public class MainActivity extends Activity {
    private WebView web;
    private File booksDir,tempDir,stateFile,fontDir;
    private JSONObject state=new JSONObject();
    private Epub pending,temporary;
    private boolean ready=false,reading=false,hidden=false,volumeKeys=false;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final ArrayList<Uri> queued=new ArrayList<>();
    private String exportText="";
    private static final int PICK=1,BACKUP=2,RESTORE=3,NOTES=4,FONT=5;

    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);getWindow().setStatusBarColor(Color.BLACK);getWindow().setNavigationBarColor(Color.BLACK);
        booksDir=new File(getFilesDir(),"books"); booksDir.mkdirs();
        tempDir=new File(getCacheDir(),"reading"); tempDir.mkdirs();for(File f:tempDir.listFiles())f.delete();
        fontDir=new File(getFilesDir(),"fonts");fontDir.mkdirs();
        stateFile=new File(getFilesDir(),"library.json");loadState();
        web=new WebView(this);web.setBackgroundColor(Color.BLACK);
        WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setBuiltInZoomControls(false);s.setTextZoom(100);s.setMediaPlaybackRequiresUserGesture(true);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.addJavascriptInterface(new Bridge(),"Quiet");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest request){return serve(request.getUrl());}
        });
        setContentView(web);web.loadUrl("https://quietreader.local/app/index.html");
        receive(getIntent());
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);receive(intent);}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);applyImmersive();}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)applyImmersive();}
    @Override protected void onPause(){if(ready)js("window.QR.flush()");super.onPause();}
    @Override public void onBackPressed(){if(ready)js("window.QR.back()");else super.onBackPressed();}
    @Override public boolean onKeyDown(int k,KeyEvent e){
        if(reading&&volumeKeys&&(k==KeyEvent.KEYCODE_VOLUME_DOWN||k==KeyEvent.KEYCODE_VOLUME_UP)){if(e.getRepeatCount()==0)js("window.QR.turn("+(k==KeyEvent.KEYCODE_VOLUME_DOWN?1:-1)+")");return true;}return super.onKeyDown(k,e);
    }
    private void receive(Intent i){
        if(i==null)return;Uri u=i.getData();
        if(Intent.ACTION_SEND.equals(i.getAction()))u=i.getParcelableExtra(Intent.EXTRA_STREAM);
        if(u!=null&&(Intent.ACTION_VIEW.equals(i.getAction())||Intent.ACTION_SEND.equals(i.getAction())))enqueue(u);
    }
    private void enqueue(Uri u){if(ready)importFile(u);else queued.add(u);}
    private void applyImmersive(){
        View d=getWindow().getDecorView();
        if(reading&&hidden){
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }else d.setSystemUiVisibility(0);
    }
    private void js(String code){runOnUiThread(()->{if(web!=null)web.evaluateJavascript(code,null);});}
    private void tell(String method,Object arg){js("window.QR."+method+"("+JSONObject.quote(String.valueOf(arg))+")");}
    private void toast(String t){runOnUiThread(()->Toast.makeText(this,t,Toast.LENGTH_LONG).show());}

    private synchronized void loadState(){
        try{state=new JSONObject(new String(readFile(stateFile,16*1024*1024),StandardCharsets.UTF_8));}catch(Exception e){state=new JSONObject();}
        try{if(state.optJSONArray("books")==null)state.put("books",new JSONArray());if(state.optJSONObject("settings")==null)state.put("settings",new JSONObject());}catch(Exception ignored){}
    }
    private synchronized void persist()throws Exception{
        File tmp=new File(getFilesDir(),"library.tmp");
        try(FileOutputStream out=new FileOutputStream(tmp)){out.write(state.toString().getBytes(StandardCharsets.UTF_8));out.getFD().sync();}
        if(!tmp.renameTo(stateFile))throw new IOException("Unable to save the library.");
    }
    private static byte[] readFile(File f,long max)throws Exception{try(InputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){Epub.copy(in,out,max);return out.toByteArray();}}
    private synchronized JSONObject find(String id){
        JSONArray books=state.optJSONArray("books");for(int i=0;i<books.length();i++){JSONObject b=books.optJSONObject(i);if(b!=null&&id.equals(b.optString("id")))return b;}return null;
    }
    private boolean validId(String id){return id!=null&&id.matches("[a-f0-9]{64}");}
    private synchronized File bookFile(String id){
        if(!validId(id))return null;
        File f=new File(booksDir,id+".epub");if(f.isFile()&&find(id)!=null)return f;
        if(temporary!=null&&temporary.id.equals(id))return temporary.file;
        if(pending!=null&&pending.id.equals(id))return pending.file;
        return null;
    }
    private synchronized JSONObject bookMeta(String id){
        JSONObject b=find(id);if(b!=null)return b;
        if(temporary!=null&&temporary.id.equals(id))return temporary.meta;
        if(pending!=null&&pending.id.equals(id))return pending.meta;
        return null;
    }
    private String filename(Uri uri){
        try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst()&&!c.isNull(0))return c.getString(0);}catch(Exception ignored){}
        String name=uri.getLastPathSegment();return name==null?"Book.epub":name;
    }
    private static String digest(File f)throws Exception{
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(f)){byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)md.update(b,0,n);}
        StringBuilder sb=new StringBuilder();for(byte b:md.digest())sb.append(String.format(Locale.ROOT,"%02x",b&255));return sb.toString();
    }
    private void importFile(Uri uri){
        tell("busy","Preparing EPUB…");
        io.execute(()->{
            File tmp=null;
            try{
                tmp=File.createTempFile("import_",".epub",tempDir);
                try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(tmp)){if(in==null)throw new IOException("File unavailable.");Epub.copy(in,out,Epub.MAX_FILE);}
                String id=digest(tmp);JSONObject existing=find(id);
                if(existing!=null&&new File(booksDir,id+".epub").isFile()){tmp.delete();tell("openExisting",id);return;}
                Epub epub=new Epub(tmp,id,filename(uri));synchronized(this){if(pending!=null&&pending.file!=tmp)pending.file.delete();pending=epub;}
                tell("importPrompt",epub.meta.toString());
            }catch(Exception e){if(tmp!=null)tmp.delete();tell("error",message(e));}
        });
    }
    private String message(Exception e){String m=e.getMessage();return m==null?"Unable to complete the operation.":m;}
    private WebResourceResponse serve(Uri u){
        try{
            if(!"https".equals(u.getScheme())||!"quietreader.local".equals(u.getHost()))return blocked();
            String path=u.getPath();
            if(path==null)return blocked();
            if(path.startsWith("/app/")){
                String name=path.substring(5);if(!Arrays.asList("index.html","style.css","reader.js").contains(name))return blocked();
                Map<String,String> headers=new HashMap<>();headers.put("Cache-Control","no-store");headers.put("Content-Security-Policy","default-src 'none'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self'; connect-src 'none'; media-src 'self'; base-uri 'none'; form-action 'none'; frame-src 'none'; object-src 'none'");
                return new WebResourceResponse(name.endsWith(".js")?"application/javascript":name.endsWith(".css")?"text/css":"text/html","UTF-8",200,"OK",headers,getAssets().open(name));
            }
            if(path.startsWith("/book/")){
                int p=path.indexOf('/',6);if(p<0)return blocked();
                String id=path.substring(6,p),entry=path.substring(p+1);
                File f=bookFile(id);if(f==null)return blocked();
                String lower=entry.toLowerCase(Locale.ROOT);
                String mime=lower.endsWith(".png")?"image/png":lower.endsWith(".jpg")||lower.endsWith(".jpeg")?"image/jpeg":lower.endsWith(".gif")?"image/gif":lower.endsWith(".webp")?"image/webp":lower.endsWith(".avif")?"image/avif":lower.endsWith(".svg")?"image/svg+xml":null;
                if(mime==null)return blocked(); // only image resources; no publisher scripts or styles are served
                try(ZipFile z=new ZipFile(f)){return new WebResourceResponse(mime,null,new ByteArrayInputStream(Epub.bytes(z,entry,Epub.MAX_ENTRY)));}
            }
            if(path.startsWith("/font/")){
                String n=path.substring(6);if(!n.matches("[a-f0-9]{64}\\.(ttf|otf)"))return blocked();
                File f=new File(fontDir,n);if(!f.isFile())return blocked();return new WebResourceResponse(n.endsWith(".otf")?"font/otf":"font/ttf",null,new FileInputStream(f));
            }
        }catch(Exception ignored){}return blocked();
    }
    private WebResourceResponse blocked(){return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}

    public class Bridge{
        @JavascriptInterface public String getState(){synchronized(MainActivity.this){return state.toString();}}
        @JavascriptInterface public void ready(){runOnUiThread(()->{ready=true;if(!queued.isEmpty()){Uri u=queued.get(0);queued.clear();importFile(u);}});}
        @JavascriptInterface public void pick(){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/epub+zip","application/octet-stream","application/zip"});startActivityForResult(i,PICK);});}
        @JavascriptInterface public String accept(boolean save){
            synchronized(MainActivity.this){try{
                if(pending==null)return "{}";
                Epub b=pending;pending=null;
                if(save){
                    File dest=new File(booksDir,b.id+".epub");
                    try(InputStream in=new FileInputStream(b.file);OutputStream out=new FileOutputStream(dest)){Epub.copy(in,out,Epub.MAX_FILE);}
                    b.file.delete();
                    if(find(b.id)==null){state.getJSONArray("books").put(b.meta);persist();}
                    return find(b.id).toString();
                }
                if(temporary!=null)temporary.file.delete();temporary=b;return b.meta.toString();
            }catch(Exception e){toast(message(e));return "{}";}}
        }
        @JavascriptInterface public void cancelImport(){synchronized(MainActivity.this){if(pending!=null)pending.file.delete();pending=null;}}
        @JavascriptInterface public String chapter(String id,int chapter){
            try{
                JSONObject meta=bookMeta(id);File f=bookFile(id);if(meta==null||f==null)throw new IOException("Book unavailable.");
                String path=meta.getJSONArray("chapters").getJSONObject(chapter).getString("path");
                try(ZipFile z=new ZipFile(f)){
                    byte[] raw=Epub.bytes(z,path,12*1024*1024);
                    String html=new String(raw,StandardCharsets.UTF_8);
                    if(raw.length>=2&&((raw[0]==(byte)0xff&&raw[1]==(byte)0xfe)||(raw[0]==(byte)0xfe&&raw[1]==(byte)0xff)))html=new String(raw,StandardCharsets.UTF_16);
                    return new JSONObject().put("html",html).put("path",path).toString();
                }
            }catch(Exception e){return "{\"error\":"+JSONObject.quote(message(e))+"}";}
        }
        @JavascriptInterface public void saveBook(String id,String patch){
            synchronized(MainActivity.this){try{
                JSONObject b=bookMeta(id);if(b==null)return;JSONObject changes=new JSONObject(patch);
                for(String key:new String[]{"position","annotations","bookmarks","collection","finished","lastOpened"})if(changes.has(key))b.put(key,changes.get(key));
                if(find(id)!=null)persist();
            }catch(Exception e){toast("Unable to save changes.");}}
        }
        @JavascriptInterface public void settings(String json){synchronized(MainActivity.this){try{state.put("settings",new JSONObject(json));persist();}catch(Exception e){toast("Unable to save preferences.");}}}
        @JavascriptInterface public void remove(String id){synchronized(MainActivity.this){try{
            JSONArray a=state.getJSONArray("books");for(int i=0;i<a.length();i++)if(id.equals(a.getJSONObject(i).optString("id"))){a.remove(i);persist();new File(booksDir,id+".epub").delete();break;}
        }catch(Exception e){toast("Unable to remove book.");}}}
        @JavascriptInterface public void readMode(boolean mode,boolean hide,boolean volume,boolean keepScreenOn){
            runOnUiThread(()->{
                reading=mode;hidden=hide;volumeKeys=volume;
                // Keep the visible reading window awake without a wake lock or additional permission.
                if(mode&&keepScreenOn)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                applyImmersive();
            });
        }
        @JavascriptInterface public void brightness(float value){runOnUiThread(()->{WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=value<0?-1:Math.max(0.02f,Math.min(1,value));getWindow().setAttributes(p);});}
        @JavascriptInterface public void copy(String text){runOnUiThread(()->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Quote",text));toast("Text copied");});}
        @JavascriptInterface public void shareText(String text){runOnUiThread(()->{Intent share=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text);startActivity(Intent.createChooser(share,"Share quote"));});}
        @JavascriptInterface public void shareQuote(String text,String title,String author,String theme){io.execute(()->{try{makeQuote(text,title,author,theme);}catch(Exception e){toast(message(e));}});}
        @JavascriptInterface public void exportNotes(String data){exportText=data;runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/markdown").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"QuietReader-Annotations.md"),NOTES));}
        @JavascriptInterface public void backup(){runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"QuietReader-Backup.zip"),BACKUP));}
        @JavascriptInterface public void restore(){runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/zip").addCategory(Intent.CATEGORY_OPENABLE),RESTORE));}
        @JavascriptInterface public void font(){runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),FONT));}
        @JavascriptInterface public void finishApp(){runOnUiThread(()->finish());}
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;
        Uri u=data.getData();
        if(req==PICK){
            if(data.getClipData()!=null&&data.getClipData().getItemCount()>1){
                List<Uri> selected=new ArrayList<>();for(int i=0;i<data.getClipData().getItemCount();i++)selected.add(data.getClipData().getItemAt(i).getUri());bulkImport(selected);return;
            }
            if(u!=null)importFile(u);return;
        }
        if(u==null)return;
        if(req==NOTES){String text=exportText;io.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(u)){if(out==null)throw new IOException();out.write(text.getBytes(StandardCharsets.UTF_8));toast("Annotations exported");}catch(Exception e){toast("Export failed.");}});}
        if(req==BACKUP)io.execute(()->backupTo(u));
        if(req==RESTORE)io.execute(()->restoreFrom(u));
        if(req==FONT)io.execute(()->importFont(u));
    }
    private void bulkImport(List<Uri> list){
        tell("busy","Importing books…");io.execute(()->{
            int ok=0,fail=0,duplicate=0;
            for(Uri u:list){File tmp=null;try{
                tmp=File.createTempFile("bulk_",".epub",tempDir);
                try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(tmp)){Epub.copy(in,out,Epub.MAX_FILE);}
                String id=digest(tmp);if(find(id)!=null){duplicate++;continue;}
                Epub epub=new Epub(tmp,id,filename(u));File dest=new File(booksDir,id+".epub");
                try(InputStream in=new FileInputStream(tmp);OutputStream out=new FileOutputStream(dest)){Epub.copy(in,out,Epub.MAX_FILE);}
                synchronized(this){state.getJSONArray("books").put(epub.meta);persist();}ok++;
            }catch(Exception e){fail++;}finally{if(tmp!=null)tmp.delete();}}
            tell("refresh",ok+" added, "+duplicate+" duplicate(s), "+fail+" invalid.");
        });
    }
    private void backupTo(Uri u){
        tell("busy","Creating backup…");
        try(ZipOutputStream z=new ZipOutputStream(getContentResolver().openOutputStream(u))){
            JSONObject snapshot; synchronized(this){snapshot=new JSONObject(state.toString());}
            z.putNextEntry(new ZipEntry("library.json"));z.write(snapshot.toString().getBytes(StandardCharsets.UTF_8));z.closeEntry();
            JSONArray a=snapshot.getJSONArray("books");for(int i=0;i<a.length();i++){String id=a.getJSONObject(i).getString("id");File f=new File(booksDir,id+".epub");if(!f.isFile())throw new IOException("Book missing from storage.");z.putNextEntry(new ZipEntry("books/"+id+".epub"));try(InputStream in=new FileInputStream(f)){Epub.copy(in,z,Epub.MAX_FILE);}z.closeEntry();}
            for(File f:fontDir.listFiles()){if(!f.isFile())continue;z.putNextEntry(new ZipEntry("fonts/"+f.getName()));try(InputStream in=new FileInputStream(f)){Epub.copy(in,z,20*1024*1024);}z.closeEntry();}
            tell("refresh","Backup saved.");
        }catch(Exception e){tell("error","Backup failed: "+message(e));}
    }
    private void restoreFrom(Uri u){
        tell("busy","Restoring backup…");File archive=null;
        try{
            archive=File.createTempFile("backup_",".zip",tempDir);
            try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(archive)){Epub.copy(in,out,2L*1024*1024*1024);}
            int added=0;try(ZipFile z=new ZipFile(archive)){
                JSONObject old=new JSONObject(new String(Epub.bytes(z,"library.json",16*1024*1024),StandardCharsets.UTF_8));
                JSONArray list=old.getJSONArray("books");
                for(int i=0;i<list.length();i++){
                    JSONObject b=list.getJSONObject(i);String id=b.getString("id");if(!validId(id)||find(id)!=null)continue;
                    ZipEntry entry=z.getEntry("books/"+id+".epub");if(entry==null)continue;
                    File f=File.createTempFile("restore_",".epub",tempDir);
                    try{
                        try(InputStream in=z.getInputStream(entry);OutputStream out=new FileOutputStream(f)){Epub.copy(in,out,Epub.MAX_FILE);}
                        if(!id.equals(digest(f)))continue;
                        Epub epub=new Epub(f,id,b.optString("filename","Book.epub"));
                        for(String key:new String[]{"position","annotations","bookmarks","collection","finished","lastOpened"})if(b.has(key))epub.meta.put(key,b.get(key));
                        File dest=new File(booksDir,id+".epub");
                        try(InputStream in=new FileInputStream(f);OutputStream out=new FileOutputStream(dest)){Epub.copy(in,out,Epub.MAX_FILE);}
                        synchronized(this){state.getJSONArray("books").put(epub.meta);persist();}added++;
                    }finally{f.delete();}
                }
                Enumeration<? extends ZipEntry> entries=z.entries();while(entries.hasMoreElements()){ZipEntry e=entries.nextElement();if(e.getName().matches("fonts/[a-f0-9]{64}\\.(ttf|otf)")){File f=new File(fontDir,e.getName().substring(6));try(InputStream in=z.getInputStream(e);OutputStream out=new FileOutputStream(f)){Epub.copy(in,out,20*1024*1024);}}}
                synchronized(this){if(old.optJSONObject("settings")!=null){state.put("settings",old.getJSONObject("settings"));persist();}}
            }tell("refresh","Backup restored: "+added+" new book(s). Existing books have been preserved.");
        }catch(Exception e){tell("error","Restore failed: "+message(e));}finally{if(archive!=null)archive.delete();}
    }
    private void importFont(Uri u){
        File f=null;try{String name=filename(u);String ext=name.toLowerCase(Locale.ROOT).endsWith(".otf")?".otf":".ttf";
            f=File.createTempFile("font_",ext,tempDir);try(InputStream in=getContentResolver().openInputStream(u);OutputStream out=new FileOutputStream(f)){Epub.copy(in,out,20*1024*1024);}
            Typeface.createFromFile(f);String stored=digest(f)+ext;File dest=new File(fontDir,stored);
            try(InputStream in=new FileInputStream(f);OutputStream out=new FileOutputStream(dest)){Epub.copy(in,out,20*1024*1024);}
            tell("fontImported",new JSONObject().put("name",name).put("file",stored).toString());
        }catch(Exception e){tell("error","Invalid or incompatible font.");}finally{if(f!=null)f.delete();}
    }
    private void makeQuote(String text,String title,String author,String style)throws Exception{
        text=text.trim();if(text.isEmpty())throw new IOException("Select a passage.");
        if(text.length()>3000)throw new IOException("Select up to 3,000 characters for a readable image.");
        int bg=style.equals("white")?Color.rgb(250,249,245):style.equals("sepia")?Color.rgb(239,227,204):Color.rgb(16,16,16);
        int fg=style.equals("white")?Color.rgb(29,29,29):style.equals("sepia")?Color.rgb(75,52,37):Color.rgb(240,240,240);
        int accent=style.equals("black")?Color.rgb(173,157,116):Color.rgb(139,111,66);
        int width=1080,pad=76,content=width-2*pad;
        TextPaint main=new TextPaint(Paint.ANTI_ALIAS_FLAG);main.setTypeface(Typeface.create("serif",Typeface.NORMAL));main.setTextSize(text.length()>900?36:44);main.setColor(fg);
        StaticLayout layout=StaticLayout.Builder.obtain(text,0,text.length(),main,content).setLineSpacing(12,1.02f).setAlignment(Layout.Alignment.ALIGN_NORMAL).build();
        TextPaint attribution=new TextPaint(Paint.ANTI_ALIAS_FLAG);attribution.setTextSize(30);attribution.setColor(fg);attribution.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        String source=title+"\n"+author;
        StaticLayout footer=StaticLayout.Builder.obtain(source,0,source.length(),attribution,content).setLineSpacing(6,1).build();
        int height=Math.max(450,pad+65+layout.getHeight()+60+footer.getHeight()+pad);
        if(height>5500)throw new IOException("Passage too long to export as an image.");
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(bitmap);c.drawColor(bg);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);paint.setColor(accent);paint.setTextSize(95);paint.setTypeface(Typeface.create("serif",Typeface.NORMAL));c.drawText("“",pad,pad+60,paint);
        c.save();c.translate(pad,pad+65);layout.draw(c);c.restore();
        int y=pad+65+layout.getHeight()+30;paint.setStrokeWidth(2);c.drawLine(pad,y,width-pad,y,paint);
        c.save();c.translate(pad,y+30);footer.draw(c);c.restore();
        File dir=new File(getCacheDir(),"quotes");dir.mkdirs();File file=new File(dir,"quote_"+System.currentTimeMillis()+".png");
        try(OutputStream out=new FileOutputStream(file)){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}bitmap.recycle();
        Uri uri=Uri.parse("content://app.quietreader.en.quotes/"+file.getName());
        runOnUiThread(()->{Intent share=new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);share.setClipData(ClipData.newRawUri("Quote",uri));startActivity(Intent.createChooser(share,"Share image"));});
    }
}
