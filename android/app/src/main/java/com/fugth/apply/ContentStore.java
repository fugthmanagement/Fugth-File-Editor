package com.fugth.apply;
import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.nio.charset.StandardCharsets;
import org.json.*;

final class ContentStore {
 static final String BASE="https://fugthmanagement.github.io/Fugth-File-Editor/";
 private final AtomicFile active,previous;private final JSONArray baseline;private final ContentPack bundled;
 ContentStore(Context c,JSONObject meta,String schema,String jobs)throws Exception{
  baseline=new JSONArray(schema);bundled=ContentPack.read(new JSONObject().put("manifest",meta).put("schema",schema).put("jobs",jobs),baseline);
  active=new AtomicFile(new File(c.getNoBackupFilesDir(),"apply-data-active.json"));previous=new AtomicFile(new File(c.getNoBackupFilesDir(),"apply-data-previous.json"));
 }
 private ContentPack stored(AtomicFile f){try{return ContentPack.read(new JSONObject(new String(f.readFully(),StandardCharsets.UTF_8)),baseline);}catch(Exception e){return null;}}
 ContentPack current(){ContentPack p=stored(active);return p!=null?p:bundled;}
 private void write(AtomicFile f,ContentPack p)throws Exception{FileOutputStream out=null;try{out=f.startWrite();out.write(p.envelope.toString().getBytes(StandardCharsets.UTF_8));f.finishWrite(out);}catch(Exception e){if(out!=null)f.failWrite(out);throw e;}}
 private static String fetch(String path,int cap)throws Exception{
  if(!path.equals("content/update-manifest.json")&&!path.equals("schema.json")&&!path.equals("jobs.json"))throw new IOException("Not an approved data path");
  HttpsURLConnection c=(HttpsURLConnection)new URL(BASE+path+"?data-check="+System.currentTimeMillis()).openConnection();
  c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(18000);c.setRequestProperty("Accept","application/json");c.setRequestProperty("Cache-Control","no-cache");c.setRequestProperty("User-Agent","FUGTH-Apply-Data/1.3");
  try{if(c.getResponseCode()!=200)throw new IOException("Update unavailable");try(InputStream in=c.getInputStream()){return new String(ResumeImport.limited(in,cap),StandardCharsets.UTF_8);}}finally{c.disconnect();}
 }
 ContentPack fetchCandidate()throws Exception{
  JSONObject manifest=new JSONObject(fetch("content/update-manifest.json",32*1024));if(manifest.optInt("version",0)<=current().version)return null;
  JSONObject env=new JSONObject().put("manifest",manifest).put("schema",fetch("schema.json",ContentPack.MAX_SCHEMA)).put("jobs",fetch("jobs.json",ContentPack.MAX_JOBS));return ContentPack.read(env,baseline);
 }
 void activate(ContentPack candidate)throws Exception{if(candidate.version<=current().version)throw new IllegalArgumentException("Stale data");ContentPack checked=ContentPack.read(candidate.envelope,baseline);write(previous,current());write(active,checked);}
 ContentPack rollback()throws Exception{ContentPack p=stored(previous);if(p==null){active.delete();return bundled;}ContentPack before=current();write(active,p);write(previous,before);return p;}
 ContentPack bundledOnly(){active.delete();previous.delete();return bundled;}
}
