package com.velocity.study;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.webkit.WebView;
import androidx.core.content.FileProvider;
import androidx.webkit.JavaScriptReplyProxy;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import org.json.JSONObject;
import java.io.*;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Portable data transfer. Only the trusted top-level local application may access this bridge. */
final class BackupTransfer {
    private static final String ORIGIN = "https://appassets.androidplatform.net";
    static final int PICK = 59, SAVE = 60;
    private static final long LIMIT = 128L * 1024 * 1024;
    private final Activity activity;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private WebView web;
    private JavaScriptReplyProxy eventProxy;
    private Uri queuedInbound;
    private volatile boolean closed;
    private Request picker, saver;
    private File saveFile;
    // These fields are accessed exclusively on the single I/O executor.
    private File writeFile;
    private OutputStream writer;
    private String writeToken, readToken;
    private long written, readBytes;
    private InputStream reader;
    private static final class Request {
        final String id; final JavaScriptReplyProxy proxy;
        Request(String i, JavaScriptReplyProxy p) { id=i; proxy=p; }
    }
    BackupTransfer(Activity a, WebView w) { activity=a; web=w; }

    void install() {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return;
        WebViewCompat.addWebMessageListener(web,"VelocityTransfer",Collections.singleton(ORIGIN),
            (view,message,sourceOrigin,isMainFrame,reply)->{
                if (closed || !isMainFrame || !ORIGIN.equals(sourceOrigin.toString())) return;
                Request req=new Request("",reply);
                try {
                    JSONObject j=new JSONObject(message.getData());
                    req=new Request(j.getString("id"),reply);
                    onRequest(req,j);
                } catch (Exception ex) { fail(req,"Invalid transfer request"); }
            });
    }
    private static JSONObject json(Object... pairs) {
        JSONObject j=new JSONObject();
        try { for(int i=0;i<pairs.length;i+=2) j.put((String)pairs[i],pairs[i+1]); }
        catch(Exception e){throw new IllegalStateException(e);}
        return j;
    }
    private void message(JavaScriptReplyProxy proxy,JSONObject payload) {
        activity.runOnUiThread(()->{
            if(!closed && proxy!=null && !activity.isDestroyed()) {
                try { proxy.postMessage(payload.toString()); } catch (Exception ignored) {}
            }
        });
    }
    private void ok(Request r,Object... pairs) {
        JSONObject data=json("id",r.id,"ok",true);
        try { for(int i=0;i<pairs.length;i+=2) data.put((String)pairs[i],pairs[i+1]); }
        catch(Exception e){fail(r,"Invalid transfer response");return;}
        message(r.proxy,data);
    }
    private void fail(Request r,String text) {message(r.proxy,json("id",r.id,"ok",false,"error",text));}
    private String error(Exception ex) {
        String m=ex.getMessage();
        return m==null||m.isEmpty()?"Unable to access the backup file":m;
    }
    private void onRequest(Request r,JSONObject j) throws Exception {
        String op=j.getString("op");
        switch(op) {
            case "ready":
                eventProxy=r.proxy;ok(r);if(queuedInbound!=null){Uri u=queuedInbound;queuedInbound=null;openIncoming(u,null,eventProxy);}
                return;
            case "pick":
                if(picker!=null){fail(r,"A file picker is already open");return;}
                picker=r;
                Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("*/*");
                try{activity.startActivityForResult(pick,PICK);}catch(Exception ex){picker=null;fail(r,"File picker unavailable");}
                return;
            default:
                io.execute(()->{try{
                    switch(op){
                        case "begin": begin(r,j.getString("name"));break;
                        case "write": append(r,j.getString("token"),j.getString("chunk"));break;
                        case "save": finish(r,j.getString("token"),false);break;
                        case "share": finish(r,j.getString("token"),true);break;
                        case "abort": if(j.getString("token").equals(writeToken))clearWrite(true);ok(r);break;
                        case "read": next(r,j.getString("token"));break;
                        case "closeRead": if(j.getString("token").equals(readToken))clearRead();ok(r);break;
                        default:fail(r,"Unknown transfer operation");
                    }
                }catch(Exception ex){fail(r,error(ex));}});
        }
    }
    private File directory() throws IOException {
        File dir=new File(activity.getCacheDir(),"velocity-backups");
        if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Backup cache unavailable");
        File[] old=dir.listFiles();
        if(old!=null)for(File f:old)if(f.isFile()&&System.currentTimeMillis()-f.lastModified()>7L*24*60*60*1000)f.delete();
        return dir;
    }
    private void begin(Request r,String name) throws Exception {
        if(writer!=null)throw new IOException("Another export is being prepared");
        String safe=name.replaceAll("[^a-zA-Z0-9._-]","_");
        if(safe.length()>120)safe=safe.substring(0,120);
        if(!safe.endsWith(".json"))safe+=".json";
        if(!safe.startsWith("Velocity-"))safe="Velocity-"+safe;
        File file=new File(directory(),safe);
        if(file.exists())file=new File(directory(),UUID.randomUUID()+"-"+safe);
        writer=new BufferedOutputStream(new FileOutputStream(file));
        writeFile=file;writeToken=UUID.randomUUID().toString();written=0;
        ok(r,"token",writeToken);
    }
    private void append(Request r,String token,String b64) throws Exception {
        if(writer==null||!token.equals(writeToken))throw new IOException("Export session has expired");
        if(b64.length()>400000)throw new IOException("Invalid backup chunk");
        byte[] chunk=Base64.decode(b64,Base64.NO_WRAP);
        if(written+chunk.length>LIMIT){clearWrite(true);throw new IOException("Backup exceeds 128 MB");}
        writer.write(chunk);written+=chunk.length;ok(r);
    }
    private void clearWrite(boolean delete) {
        try{if(writer!=null)writer.close();}catch(Exception ignored){}
        if(delete&&writeFile!=null)writeFile.delete();
        writer=null;writeFile=null;writeToken=null;written=0;
    }
    private void finish(Request r,String token,boolean share) throws Exception {
        if(writer==null||!token.equals(writeToken))throw new IOException("Export session has expired");
        writer.flush();writer.close();
        File file=writeFile;writer=null;writeFile=null;writeToken=null;written=0;
        activity.runOnUiThread(()->{
            if(closed){file.delete();return;}
            if(share){
                try{
                    Uri uri=FileProvider.getUriForFile(activity,activity.getPackageName()+".captures",file);
                    Intent send=new Intent(Intent.ACTION_SEND);
                    send.setType("application/json");
                    send.putExtra(Intent.EXTRA_STREAM,uri);
                    send.setClipData(ClipData.newUri(activity.getContentResolver(),"Velocity backup",uri));
                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    activity.startActivity(Intent.createChooser(send,"Share Velocity backup"));
                    ok(r,"shared",true);
                }catch(Exception ex){file.delete();fail(r,"No compatible sharing app available");}
            }else{
                if(saver!=null){file.delete();fail(r,"Another save dialog is open");return;}
                saver=r;saveFile=file;
                Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                save.addCategory(Intent.CATEGORY_OPENABLE);save.setType("application/json");
                save.putExtra(Intent.EXTRA_TITLE,file.getName());
                try{activity.startActivityForResult(save,SAVE);}catch(Exception ex){saver=null;saveFile=null;file.delete();fail(r,"Backup save unavailable");}
            }
        });
    }
    boolean onActivityResult(int request,int result,Intent data) {
        if(request==PICK){
            Request r=picker;picker=null;if(r==null)return true;
            if(result!=Activity.RESULT_OK||data==null||data.getData()==null){ok(r,"cancelled",true);return true;}
            openIncoming(data.getData(),r,null);return true;
        }
        if(request==SAVE){
            Request r=saver;File file=saveFile;saver=null;saveFile=null;if(r==null||file==null)return true;
            if(result!=Activity.RESULT_OK||data==null||data.getData()==null){file.delete();ok(r,"cancelled",true);return true;}
            Uri uri=data.getData();
            io.execute(()->{
                // Copy only after the destination has been explicitly chosen by the user.
                try(InputStream in=new BufferedInputStream(new FileInputStream(file));
                    OutputStream out=activity.getContentResolver().openOutputStream(uri,"wt")){
                    if(out==null)throw new IOException("Could not open the selected destination");
                    byte[] buffer=new byte[65536];int n;
                    while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
                    out.flush();ok(r,"saved",true);
                }catch(Exception ex){fail(r,"Save failed: "+error(ex));}finally{file.delete();}
            });return true;
        }
        return false;
    }
    void handleIntent(Intent i){
        if(i==null)return;
        Uri uri=null;
        if(Intent.ACTION_SEND.equals(i.getAction())) {
            // ACTION_SEND is accepted only as an explicit content attachment.
            try{uri=i.getParcelableExtra(Intent.EXTRA_STREAM);}catch(Exception ignored){}
            if(uri==null&&i.getClipData()!=null&&i.getClipData().getItemCount()>0)uri=i.getClipData().getItemAt(0).getUri();
        } else if(Intent.ACTION_VIEW.equals(i.getAction()))uri=i.getData();
        if(uri==null||!"content".equals(uri.getScheme()))return;
        if(eventProxy==null)queuedInbound=uri;
        else openIncoming(uri,null,eventProxy);
    }
    private void openIncoming(Uri uri,Request req,JavaScriptReplyProxy inbound){
        io.execute(()->{
            try{
                if(!"content".equals(uri.getScheme()))throw new IOException("Choose a document from your files");
                if(reader!=null)throw new IOException("Another backup is being read");
                String name="Velocity backup.json";long size=-1;
                try(Cursor c=activity.getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE},null,null,null)){
                    if(c!=null&&c.moveToFirst()){
                        int n=c.getColumnIndex(OpenableColumns.DISPLAY_NAME),s=c.getColumnIndex(OpenableColumns.SIZE);
                        if(n>=0&&!c.isNull(n))name=c.getString(n);
                        if(s>=0&&!c.isNull(s))size=c.getLong(s);
                    }
                }catch(Exception ignored){}
                if(size>LIMIT)throw new IOException("Backup exceeds 128 MB");
                InputStream in=activity.getContentResolver().openInputStream(uri);
                if(in==null)throw new IOException("File could not be opened");
                reader=new BufferedInputStream(in);readToken=UUID.randomUUID().toString();readBytes=0;
                if(req!=null)ok(req,"token",readToken,"name",name,"size",size);
                else message(inbound,json("event","inbound","token",readToken,"name",name,"size",size));
            }catch(Exception ex){if(req!=null)fail(req,error(ex));else message(inbound,json("event","error","error",error(ex)));}
        });
    }
    private void next(Request r,String token)throws Exception{
        if(reader==null||!token.equals(readToken))throw new IOException("Import session has expired");
        byte[] buf=new byte[65536];int n=reader.read(buf);
        if(n<0){clearRead();ok(r,"eof",true);return;}
        readBytes+=n;if(readBytes>LIMIT){clearRead();throw new IOException("Backup exceeds 128 MB");}
        ok(r,"eof",false,"chunk",Base64.encodeToString(buf,0,n,Base64.NO_WRAP));
    }
    private void clearRead(){try{if(reader!=null)reader.close();}catch(Exception ignored){}reader=null;readToken=null;readBytes=0;}
    void destroy(){
        closed=true;eventProxy=null;queuedInbound=null;
        File file=saveFile;if(file!=null)file.delete();
        saver=null;picker=null;saveFile=null;
        io.execute(()->{clearRead();clearWrite(true);});io.shutdown();
    }
}
