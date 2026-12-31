package com.fugth.apply;
import org.json.*;
import java.util.*;
import java.util.regex.Pattern;

final class ProfilePack {
 static final String FORMAT="fugth-apply-profile-v1";
 private static final Pattern PROTECTED=Pattern.compile("(?i)\\b(ssn|social security|date of birth|birthdate|password|bank account|routing number|credit card|passport|citizenship|immigration status|work authorization|sponsorship|criminal|conviction|felony|misdemeanor|race|ethnicity|gender|disability|veteran|medical|signature|certify|attest|consent|selective service|background check|relatives|fired|terminated)\\b");
 static boolean ordinary(JSONObject f){String section=f.optString("section");return !f.optString("key").isEmpty()&&!Arrays.asList("Sensitive","Review","References").contains(section)&&!"sensitive".equals(f.optString("mode"));}
 static boolean portable(JSONObject f){return ordinary(f)&&!Arrays.asList("resumeText","coverLetter").contains(f.optString("key"));}
 static boolean safeText(String s,int cap){return s!=null&&!s.trim().isEmpty()&&s.length()<=cap&&!s.matches("(?s).*\\b\\d{3}-\\d{2}-\\d{4}\\b.*")&&!s.matches("(?s).*\\b(?:\\d[ -]?){13,19}\\b.*")&&!s.matches("^\\d{9}$");}
 static JSONObject parse(JSONObject raw,JSONArray schema)throws Exception{
  if(!FORMAT.equals(raw.optString("format")))throw new IllegalArgumentException("Unknown profile pack format");
  JSONObject input=raw.optJSONObject("profile"),profile=new JSONObject();if(input==null)throw new IllegalArgumentException("Missing profile");
  for(int i=0;i<schema.length();i++){JSONObject f=schema.getJSONObject(i);String key=f.optString("key");Object v=input.opt(key);if(ordinary(f)&&v instanceof String&&safeText((String)v,key.equals("resumeText")?20000:3000))profile.put(key,((String)v).trim());}
  JSONArray cards=new JSONArray(),source=raw.optJSONArray("answerCards");
  if(source!=null)for(int i=0;i<Math.min(50,source.length());i++){JSONObject c=source.optJSONObject(i);if(c==null||!c.optBoolean("reviewRequired",false))continue;String q=c.optString("question").trim(),a=c.optString("answer").trim(),category=c.optString("category","General").trim();
   if(!safeText(q,400)||!safeText(a,3000)||PROTECTED.matcher(q).find())continue;
   cards.put(new JSONObject().put("question",q).put("answer",a).put("category",category.substring(0,Math.min(80,category.length()))).put("reviewRequired",true));
  }
  return new JSONObject().put("profile",profile).put("answerCards",cards);
 }
}
