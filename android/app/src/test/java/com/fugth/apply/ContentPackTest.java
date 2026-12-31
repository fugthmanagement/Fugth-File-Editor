package com.fugth.apply;
import org.junit.Test;
import org.json.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import static org.junit.Assert.*;

public class ContentPackTest {
 static JSONObject descriptor(String path,String raw)throws Exception{
  byte[] b=raw.getBytes(StandardCharsets.UTF_8);return new JSONObject().put("path",path).put("bytes",b.length).put("sha256",ContentPack.sha(b));
 }
 static JSONObject env(JSONArray schema,JSONArray jobs,int version)throws Exception{
  String s=schema.toString(),j=jobs.toString();return new JSONObject().put("schema",s).put("jobs",j).put("manifest",new JSONObject().put("format",ContentPack.FORMAT).put("version",version).put("minBuild",130).put("engineMajor",1).put("files",new JSONObject().put("schema.json",descriptor("schema.json",s)).put("jobs.json",descriptor("jobs.json",j))));
 }
 static String text(Path p)throws Exception{return new String(Files.readAllBytes(p),StandardCharsets.UTF_8);}
 static Path root()throws Exception{Path p=Paths.get("").toAbsolutePath();for(int i=0;i<5&&p!=null;i++,p=p.getParent())if(Files.exists(p.resolve("content/update-manifest.json")))return p;throw new IllegalStateException("repo root not found");}
 @Test public void bundledAndNewAliasVerify()throws Exception{
  Path root=root();String sr=text(root.resolve("schema.json")),jr=text(root.resolve("jobs.json"));JSONObject m=new JSONObject(text(root.resolve("content/update-manifest.json")));
  JSONArray baseline=new JSONArray(sr),jobs=new JSONArray(jr);ContentPack bundle=ContentPack.read(new JSONObject().put("manifest",m).put("schema",sr).put("jobs",jr),baseline);assertEquals(95,bundle.schema.length());
  JSONArray changed=new JSONArray(sr);changed.getJSONObject(0).getJSONArray("aliases").put("applicant given legal name");
  assertEquals(2,ContentPack.read(env(changed,jobs,2),baseline).version);
  JSONObject invalid=env(changed,jobs,2);invalid.put("schema",changed.toString()+" ");
  try{ContentPack.read(invalid,baseline);fail("hash must reject");}catch(Exception expected){}
  changed.getJSONObject(0).put("mode","review");
  try{ContentPack.read(env(changed,jobs,2),baseline);fail("permissions must reject");}catch(Exception expected){}
  changed=new JSONArray(sr);jobs.getJSONObject(0).put("url","http://unsafe.invalid");
  try{ContentPack.read(env(changed,jobs,2),baseline);fail("non HTTPS must reject");}catch(Exception expected){}
 }
 @Test public void privateProfileAndCardsRequireReview()throws Exception{
  JSONArray baseline=new JSONArray(text(root().resolve("schema.json")));
  JSONObject pack=new JSONObject().put("format",ProfilePack.FORMAT).put("profile",new JSONObject().put("firstName","Synthetic Applicant").put("skills","Filing sample records").put("ssn","123-45-6789").put("dob","2000-01-01").put("authorized","Yes").put("unknown","ignored"))
   .put("answerCards",new JSONArray().put(new JSONObject().put("question","Why are you interested in this job?").put("answer","Synthetic review answer").put("category","Court").put("reviewRequired",true))
   .put(new JSONObject().put("question","What is your SSN?").put("answer","123-45-6789").put("reviewRequired",true)).put(new JSONObject().put("question","Unchecked draft").put("answer","do not import")));
  JSONObject accepted=ProfilePack.parse(pack,baseline);assertEquals(2,accepted.getJSONObject("profile").length());assertEquals(1,accepted.getJSONArray("answerCards").length());assertFalse(accepted.toString().contains("123-45-6789"));
 }
}
