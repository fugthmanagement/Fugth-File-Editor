package com.fugth.apply;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.net.URI;
import java.util.*;
import org.json.*;

final class ContentPack {
 static final int BUILD=130, MAX_SCHEMA=1024*1024,MAX_JOBS=128*1024;
 static final String FORMAT="fugth-apply-data-v1";
 final int version;final JSONArray schema,jobs;final JSONObject envelope;
 private ContentPack(int v,JSONArray s,JSONArray j,JSONObject e){version=v;schema=s;jobs=j;envelope=e;}
 static String sha(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
 private static byte[] file(JSONObject manifest,String path,String raw,int cap)throws Exception{
  JSONObject f=manifest.getJSONObject("files").getJSONObject(path);byte[] bytes=raw.getBytes(StandardCharsets.UTF_8);
  if(!path.equals(f.optString("path"))||bytes.length<=0||bytes.length>cap||bytes.length!=f.optInt("bytes",-1)||!sha(bytes).equals(f.optString("sha256")))throw new IllegalArgumentException("Content checksum or length mismatch");
  return bytes;
 }
 static ContentPack read(JSONObject env,JSONArray baseline)throws Exception{
  JSONObject m=env.getJSONObject("manifest");int v=m.optInt("version",0);
  if(!FORMAT.equals(m.optString("format"))||m.optInt("engineMajor",-1)!=1||m.optInt("minBuild",-1)<130||m.optInt("minBuild",Integer.MAX_VALUE)>BUILD||v<1||v>100000||m.getJSONObject("files").length()!=2)throw new IllegalArgumentException("Incompatible content");
  String schemaRaw=env.getString("schema"),jobsRaw=env.getString("jobs");
  file(m,"schema.json",schemaRaw,MAX_SCHEMA);file(m,"jobs.json",jobsRaw,MAX_JOBS);
  JSONArray schema=new JSONArray(schemaRaw),jobs=new JSONArray(jobsRaw);
  if(schema.length()!=baseline.length()||schema.length()>200||jobs.length()>150)throw new IllegalArgumentException("Unexpected data size");
  HashMap<String,JSONObject> defs=new HashMap<>();for(int i=0;i<baseline.length();i++){JSONObject f=baseline.getJSONObject(i);defs.put(f.getString("key"),f);}
  HashSet<String> seen=new HashSet<>();
  for(int i=0;i<schema.length();i++){JSONObject f=schema.getJSONObject(i);String key=f.getString("key");JSONObject base=defs.get(key);
   if(base==null||!seen.add(key)||!base.getString("mode").equals(f.getString("mode"))||!base.getString("section").equals(f.getString("section"))||!base.getString("title").equals(f.getString("title")))throw new IllegalArgumentException("Cannot change profile field permissions");
   JSONArray aliases=f.getJSONArray("aliases");if(aliases.length()<1||aliases.length()>400)throw new IllegalArgumentException("Too many question variants");
   HashSet<String> aa=new HashSet<>();for(int a=0;a<aliases.length();a++){String text=aliases.getString(a);if(text.length()>250||!text.matches("[a-z0-9]+(?: [a-z0-9]+)*")||!aa.add(text))throw new IllegalArgumentException("Invalid alias");}
   JSONArray tags=f.optJSONArray("tags");if(tags!=null){if(tags.length()>12)throw new IllegalArgumentException("Too many tags");for(int t=0;t<tags.length();t++)if(!tags.getString(t).matches("[a-z0-9-]{1,40}"))throw new IllegalArgumentException("Invalid tag");}
  }
  for(int i=0;i<jobs.length();i++){JSONObject j=jobs.getJSONObject(i);URI u=new URI(j.getString("url"));
   if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||j.getString("url").length()>2000||j.optString("title").isEmpty()||j.optString("title").length()>200||j.optString("employer").length()>200||j.optString("note").length()>1000)throw new IllegalArgumentException("Invalid public job link");
  }
  return new ContentPack(v,schema,jobs,env);
 }
}
