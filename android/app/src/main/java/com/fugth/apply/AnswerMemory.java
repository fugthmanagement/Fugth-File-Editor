package com.fugth.apply;

import org.json.*;
import java.util.*;
import java.util.regex.Pattern;

/** Ordinary, local-only answer bank. Exact questions first, unanimous reusable answers next.
 * No role-specific guesses, no automatic consent, no cross-site transfer without route trust.
 */
final class AnswerMemory {
 static final String CUSTOM="customQuestion", PRACTICE="https://appassets.androidplatform.net";
 static final Set<String> STABLE=new HashSet<>(Arrays.asList("firstName","middleName","lastName","preferredName","fullName","suffix","email","phone","street","street2","city","state","zip","country","county","linkedin","website","education","school","degree","major","skills","languages","certifications","typingSpeed","adminYears","officeLevel","zoomLevel","clericalYears","customerServiceYears","wordLevel","excelLevel","outlookLevel","supervisoryYears","collegeCredits","degreeStatus","bilingual"));
 static final Set<String> TYPES=new HashSet<>(Arrays.asList("text","email","tel","url","number","select-one","radio","textarea","checkbox"));
 static final Pattern PROTECTED=Pattern.compile("\\b(password|passphrase|passcode|pin|secret|captcha|verification|verify|otp|account|routing|iban|swift|bank|payment|tax|ssn|social security|passport|driver license|drivers license|license number|identity|identification|birth|dob|age|medical|disability|health|gender|sex|race|ethnicity|religion|citizen|citizenship|nationality|immigration|visa|sponsor|sponsorship|criminal|conviction|arrest|felony|misdemeanor|consent|agree|certify|attest|signature|authorization|authorize|background|drug|veteran|selective service|marital|relative|relatives|dependent|reference|emergency|protected|eeo|equal opportunity|self identification|accommodation|conflict of interest|terminated|termination|fired|disciplinary|debarred|login|sign in|username|user name|token|security|credit card|debit card)\\b");
 static final Pattern WORK=Pattern.compile("\\b(job|work|working|employment|employer|experience|experienced|skill|skills|qualification|qualifications|education|degree|school|college|training|certificate|certifications|certification|software|computer|office|availability|available|schedule|shift|shifts|weekend|weekends|hours|typing|language|languages|proficient|proficiency|role|position|career|interview|salary|wage|pay|relocate|relocation|travel|supervisor|supervisory|leadership|industry|duties|responsibilities|achievement|achievements|occupation|professional|tools|programs|systems|transportation|commute|referral source|hear about|hear of|find out about|learn about|heard about|computer programs|communication|software applications)\\b");
 static final Pattern CONTEXTUAL=Pattern.compile("\\b(this job|this role|this position|this employer|our company|our organization|our team|why|salary|wage|pay expectation|desired pay|relocate|relocation|start date|available to start|previous employer|prior employer|current employer|reference|supervisor name|reason for leaving|employment history)\\b");
 static boolean customLabel(String label){return label.startsWith("question ")&&label.length()<=480&&WORK.matcher(label).find()&&!PROTECTED.matcher(label).find();}
 static boolean protectedLabel(String label){return PROTECTED.matcher(label).find();}
 static boolean value(String v,String key){
  boolean custom=CUSTOM.equals(key);
  if(v==null||v.trim().isEmpty()||v.length()>(custom?1500:300)||v.matches("(?s).*[\\x00-\\x08\\x0b\\x0c\\x0e-\\x1f].*")||(!custom&&v.matches("(?s).*[\\r\\n].*"))||v.matches("(?s).*\\b\\d{3}[- ]\\d{2}[- ]\\d{4}\\b.*")||v.matches("(?s).*\\b\\d{9}\\b.*")||v.matches("(?s).*\\b\\d{4}-\\d{2}-\\d{2}\\b.*")||v.matches("(?is).*\\b(password|passphrase|secret key|api key|bearer|social security|ssn)\\s*[:=].*"))return false;
  if(v.matches("(?s).*\\b(?:\\d[ -]?){13,19}\\b.*"))return false;
  if(custom&&(v.matches("(?s).*\\b[^\\s@]+@[^\\s@]+\\.[^\\s@]+\\b.*")||v.matches("(?s).*\\b(?:\\+?\\d[ ().-]?){10,15}\\b.*")))return false;
  if(key.equals("email")&&!v.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))return false;
  if(key.equals("phone")&&!v.matches("^[+()\\d .-]{7,25}$"))return false;
  return !(key.equals("linkedin")||key.equals("website"))||v.matches("(?i)^https?://.+");
 }
 static boolean safeEntry(String label,JSONObject e){
  if(e==null||!TYPES.contains(e.optString("type"))||protectedLabel(label))return false;
  String key=e.optString("key");
  if(CUSTOM.equals(key)){
   if(!customLabel(label)||!Arrays.asList("safe","review").contains(e.optString("mode")))return false;
   if("safe".equals(e.optString("mode"))&&(CONTEXTUAL.matcher(label).find()))return false;
  }
  return e.optBoolean("cleared")&&e.optString("value").isEmpty()||value(e.optString("value"),key);
 }
 static JSONObject bucket(JSONObject root,String host){JSONObject a=root.optJSONObject(host);return a==null?new JSONObject():a;}
 static String resolve(JSONObject all,JSONObject ignores,JSONObject profile,String host,JSONObject f){
  String label=f.optString("memoryLabel"),key=f.optString("key"),mode=f.optString("mode");
  if(bucket(ignores,host).optBoolean(label)||protectedLabel(label)||CUSTOM.equals(key)&&!"safe".equals(mode))return "";
  JSONObject local=bucket(all,host).optJSONObject(label);
  if(local!=null&&key.equals(local.optString("key"))&&safeEntry(label,local))return local.optString("value");
  // Unanimous exact non-contextual question or stable canonical facts only.
  boolean stable=STABLE.contains(key),reusable=stable||CUSTOM.equals(key)&&customLabel(label)||Arrays.asList("weekends","overtime","evenings","nights","workType","hours").contains(key)&&!CONTEXTUAL.matcher(label).find();
  if(reusable){LinkedHashSet<String> values=new LinkedHashSet<>();boolean blocked=false;
   Iterator<String> hosts=all.keys();while(hosts.hasNext()){String h=hosts.next();if(PRACTICE.equals(h)!=PRACTICE.equals(host))continue;JSONObject entries=bucket(all,h);Iterator<String> labels=entries.keys();while(labels.hasNext()){String l=labels.next();JSONObject e=entries.optJSONObject(l);if(e==null||!key.equals(e.optString("key"))||CUSTOM.equals(key)&&(!l.equals(label)||!"safe".equals(e.optString("mode")))||!stable&&!l.equals(label)||!safeEntry(l,e))continue;if(bucket(ignores,h).optBoolean(l)||e.optBoolean("cleared")){blocked=true;continue;}values.add(e.optString("value"));}}
   if(blocked||values.size()>1)return "";if(values.size()==1)return values.iterator().next();
  }
  return "safe".equals(mode)&&!CUSTOM.equals(key)?profile.optString(key):"";
 }
}
