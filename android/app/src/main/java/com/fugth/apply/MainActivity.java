package com.fugth.apply;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

public class MainActivity extends Activity {
 private static final int RESUME=101, UPLOAD=102, CONFIRM_DEVICE=103;
 private static final String PRACTICE="https://appassets.androidplatform.net/practice.html";
 private final Handler handler=new Handler(Looper.getMainLooper());
 private WebView web;private EditText address;private TextView origin,status;private Button scanButton,stopButton;
 private Vault vault;private JSONObject data=new JSONObject();private JSONArray schema,jobs;private String engine;private boolean vaultOK=true, filling=false,loading=true;private int generation=0,operation=0;
 private Runnable afterDeviceAuth;private ValueCallback<Uri[]> uploadCallback;private final int bg=Color.rgb(16,27,48),mint=Color.rgb(141,226,197),white=Color.rgb(235,242,250);
 private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 private String asset(String name)throws Exception{try(InputStream i=getAssets().open(name)){ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=i.read(b))>=0)o.write(b,0,n);return o.toString("UTF-8");}}
 private JSONObject obj(JSONObject o,String k){JSONObject p=o.optJSONObject(k);if(p==null){p=new JSONObject();try{o.put(k,p);}catch(Exception ignored){}}return p;}
 private JSONObject profile(){return obj(data,"profile");}
 private JSONObject mappings(String site){return obj(obj(data,"mappings"),site);}
 private boolean persist(){try{vault.save(data);return true;}catch(Exception e){notice("Could not save encrypted profile.");return false;}}
 private void notice(String s){status.setText(s);}
 private TextView txt(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 private Button button(String label,Runnable r){Button b=new Button(this);b.setText(label);b.setTextSize(12);b.setAllCaps(false);b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setPadding(dp(7),0,dp(7),0);b.setOnClickListener(v->r.run());return b;}
 private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private void weight(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,dp(48),1));}
 @Override public void onCreate(Bundle b){
  super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  vault=new Vault(this);try{engine=asset("engine.js");schema=new JSONArray(asset("schema.json"));jobs=new JSONArray(asset("jobs.json"));}catch(Exception e){finish();return;}
  try{data=vault.read();}catch(Exception e){vaultOK=false;}
  LinearLayout root=column();root.setBackgroundColor(bg);root.setPadding(dp(8),dp(4),dp(8),dp(3));
  LinearLayout head=row();TextView title=txt("FUGTH / APPLY",19,mint);head.addView(title,new LinearLayout.LayoutParams(0,dp(40),1));head.addView(button("Profile",this::profileMenu));head.addView(button("Jobs",this::jobsMenu));head.addView(button("⋮",this::browserMenu));root.addView(head);
  LinearLayout nav=row();nav.addView(button("‹",()->{cancelFill();if(web.canGoBack())web.goBack();}));nav.addView(button("›",()->{cancelFill();if(web.canGoForward())web.goForward();}));
  address=new EditText(this);address.setTextSize(13);address.setSingleLine(true);address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);address.setHint("Paste an HTTPS job link");address.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);address.setOnEditorActionListener((v,a,e)->{navigate(address.getText().toString());return true;});nav.addView(address,new LinearLayout.LayoutParams(0,dp(48),1));nav.addView(button("Go",()->navigate(address.getText().toString())));root.addView(nav);
  origin=txt("Local practice • no real submission",12,mint);root.addView(origin);
  web=new WebView(this);web.setBackgroundColor(Color.WHITE);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout actions=row();scanButton=button("Scan & fill",this::scan);weight(actions,scanButton);weight(actions,button("Learn field",this::learn));stopButton=button("Stop",()->{cancelFill();notice("Stopped.");});weight(actions,stopButton);weight(actions,button("Reload",()->{cancelFill();web.reload();}));root.addView(actions);
  status=txt(vaultOK?"Profile stays on-device. Review every page before submitting.":"Vault cannot be opened. Reset it in Profile if you accept data loss.",12,white);status.setMinHeight(dp(34));root.addView(status);setContentView(root);
  setupWeb();navigate(PRACTICE);
 }
 private void setupWeb(){
  WebView.setWebContentsDebuggingEnabled(false);WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);s.setGeolocationEnabled(false);s.setSaveFormData(false);s.setSafeBrowsingEnabled(true);
  CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){if(!r.isForMainFrame())return false;String u=r.getUrl().toString();if(!valid(u)){notice("Blocked non-HTTPS navigation.");return true;}cancelFill();return false;}
   @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){if(r.getUrl().toString().equals(PRACTICE)){try{return new WebResourceResponse("text/html","utf-8",getAssets().open("practice.html"));}catch(Exception ignored){}}if("appassets.androidplatform.net".equals(r.getUrl().getHost()))return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));return null;}
   @Override public void onPageStarted(WebView w,String url,android.graphics.Bitmap icon){generation++;cancelFill();loading=true;address.setText(url);origin.setText(site(url));scanButton.setEnabled(false);}
   @Override public void onPageFinished(WebView w,String url){if(!Objects.equals(url,w.getUrl()))return;loading=false;address.setText(url);origin.setText(site(url));scanButton.setEnabled(vaultOK);notice("Ready. Scan & fill uses confirmed profile answers only.");}
   @Override public void onReceivedSslError(WebView w,SslErrorHandler h,SslError e){h.cancel();cancelFill();notice("Certificate error: autofill blocked.");}
   @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame()){cancelFill();loading=true;scanButton.setEnabled(false);notice("Page unavailable. Check the link / Internet.");}}
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams p){if(uploadCallback!=null)uploadCallback.onReceiveValue(null);uploadCallback=cb;try{Intent i=p.createIntent();i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,UPLOAD);}catch(Exception e){uploadCallback.onReceiveValue(null);uploadCallback=null;notice("Cannot open upload picker.");}return true;}
  });
 }
 private boolean valid(String url){try{Uri u=Uri.parse(url);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&!u.getHost().isEmpty()&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 private String site(String url){try{Uri u=Uri.parse(url);return "https://"+u.getHost()+(u.getPort()==-1?"":":"+u.getPort());}catch(Exception e){return "";}}
 private void navigate(String u){u=u.trim();if(!u.contains("://"))u="https://"+u;if(!valid(u)){notice("HTTPS link required.");return;}cancelFill();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);address.clearFocus();web.loadUrl(u);}
 private void cancelFill(){operation++;filling=false;}
 private boolean live(String url,int page){return !loading&&page==generation&&url!=null&&valid(url)&&url.equals(web.getUrl());}
 private JSONObject parseResult(String raw){try{return new JSONObject(raw);}catch(Exception e){try{return new JSONObject(new JSONTokener(raw).nextValue().toString());}catch(Exception ignored){return null;}}}
 private void scanMeta(java.util.function.BiConsumer<JSONObject,Integer> ready){
  if(!vaultOK||loading||!valid(web.getUrl())){notice("Open a loaded HTTPS page and unlock your profile first.");return;}
  String url=web.getUrl(),host=site(url);int page=generation;
  web.evaluateJavascript(engine+".scan("+schema+","+mappings(host)+","+JSONObject.quote(host)+","+JSONObject.quote(url)+")",raw->{JSONObject r=parseResult(raw);if(!live(url,page)||r==null||!url.equals(r.optString("url"))||!host.equals(r.optString("origin"))){notice("Page changed or scan unavailable.");return;}ready.accept(r,page);});
 }
 private JSONObject fieldDef(String key){for(int i=0;i<schema.length();i++){JSONObject f=schema.optJSONObject(i);if(f.optString("key").equals(key))return f;}return new JSONObject();}
 private boolean choiceMatches(JSONObject f,String value){if(!"radio".equals(f.optString("type")))return true;String t=f.optString("option").trim().toLowerCase(Locale.ROOT);return t.equals(value.trim().toLowerCase(Locale.ROOT));}
 private void scan(){cancelFill();notice("Scanning visible form fields…");scanMeta((result,page)->showPlan(result,page));}
 private void showPlan(JSONObject result,int page){
  JSONArray a=result.optJSONArray("fields");if(a==null)return;
  ArrayList<JSONObject> list=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();ArrayList<Boolean> checked=new ArrayList<>();int manual=0;
  String url=result.optString("url");
  for(int i=0;i<a.length();i++){JSONObject f=a.optJSONObject(i);String key=f.optString("key",""),mode=f.optString("mode",""),v=profile().optString(key,"");
   if(v.isEmpty()||key.equals("null")||!choiceMatches(f,v)||("sensitive".equals(mode)&&PRACTICE.equals(url))){manual++;continue;}
   list.add(f);labels.add(f.optString("label")+" → "+fieldDef(key).optString("title")+(mode.equals("safe")?"":mode.equals("sensitive")?" [SENSITIVE]":" [review]"));checked.add("safe".equals(mode));}
  if(list.isEmpty()){notice("No confirmed matching fields. "+manual+" skipped; edit Profile or Learn field.");return;}
  boolean[] selected=new boolean[checked.size()];for(int i=0;i<selected.length;i++)selected[i]=checked.get(i);
  new AlertDialog.Builder(this).setTitle("Review plan · "+site(url)).setMultiChoiceItems(labels.toArray(new String[0]),selected,(d,i,b)->selected[i]=b).setNegativeButton("Cancel",null).setPositiveButton("Fill selected",(d,w)->{
   ArrayList<JSONObject> chosen=new ArrayList<>(),sensitive=new ArrayList<>();for(int i=0;i<selected.length;i++)if(selected[i]){JSONObject f=list.get(i);if("sensitive".equals(f.optString("mode")))sensitive.add(f);else chosen.add(f);}
   if(!sensitive.isEmpty()){StringBuilder names=new StringBuilder();for(JSONObject f:sensitive)names.append("\n• ").append(f.optString("label"));new AlertDialog.Builder(this).setTitle("Share sensitive data with this site?").setMessage(site(url)+" will receive the selected values in its live form:"+names+"\nOnly continue if you trust the employer and the exact address. Websites can read values immediately.").setNegativeButton("Skip sensitive",(a2,b)->beginFill(url,page,chosen)).setPositiveButton("Authorize this page only",(a2,b)->{authenticateDevice(()->{chosen.addAll(sensitive);beginFill(url,page,chosen);});}).show();}
   else beginFill(url,page,chosen);
  }).show();notice("Plan: "+list.size()+" matches · "+manual+" left for manual review.");
 }
 private void beginFill(String url,int page,ArrayList<JSONObject> chosen){if(!live(url,page)||chosen.isEmpty()){notice("Nothing filled.");return;}int op=++operation;filling=true;fillNext(url,page,op,chosen,0,0);}
 private void fillNext(String url,int page,int op,ArrayList<JSONObject> chosen,int at,int success){
  if(!filling||operation!=op||!live(url,page)){notice("Stopped because the page changed.");return;}
  if(at==chosen.size()){filling=false;notice("Filled "+success+" / "+at+" selected. Review the form, attach files, solve CAPTCHA and submit yourself.");return;}
  JSONObject f=chosen.get(at);String value=profile().optString(f.optString("key"),"");String mode=f.optString("mode");notice("Filling "+(at+1)+"/"+chosen.size()+" · "+f.optString("label"));
  String script=engine+".applyOne("+schema+","+mappings(site(url))+","+JSONObject.quote(url)+","+f+","+JSONObject.quote(value)+","+JSONObject.quote(mode)+")";
  web.evaluateJavascript(script,raw->{if(operation!=op||!live(url,page))return;JSONObject r=parseResult(raw);int count=success+(r!=null&&r.optBoolean("ok")?1:0);handler.postDelayed(()->fillNext(url,page,op,chosen,at+1,count),350);});
 }
 private void learn(){cancelFill();scanMeta((r,page)->{
  JSONArray arr=r.optJSONArray("fields");ArrayList<JSONObject> eligible=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();if(arr==null)return;
  for(int i=0;i<arr.length();i++){JSONObject f=arr.optJSONObject(i);String reason=f.optString("reason");if(!f.optString("explicit").isEmpty()&&!reason.contains("protected")&&!reason.contains("sensitive")&&!reason.contains("already")&&!reason.contains("mismatch")&&!f.optString("mode").equals("sensitive")){eligible.add(f);labels.add(f.optString("label"));}}
  if(eligible.isEmpty()){notice("No eligible labelled field to learn.");return;}
  new AlertDialog.Builder(this).setTitle("Choose a field to remember").setItems(labels.toArray(new String[0]),(d,i)->{JSONObject f=eligible.get(i);ArrayList<String> keys=new ArrayList<>(),names=new ArrayList<>();for(int j=0;j<schema.length();j++){JSONObject def=schema.optJSONObject(j);if(!def.optString("mode").equals("sensitive")){keys.add(def.optString("key"));names.add(def.optString("title"));}}
   new AlertDialog.Builder(this).setTitle("Map “"+f.optString("label")+"” to…").setItems(names.toArray(new String[0]),(a,b)->{String url=r.optString("url");if(!live(url,page)){notice("Page changed.");return;}String host=site(url);String normalized=f.optString("label").replaceAll("([a-z])([A-Z])","$1 $2").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ").trim();try{mappings(host).put(normalized,keys.get(b));if(persist())notice("Learned exact label for "+host+". Scan again.");}catch(Exception e){notice("Could not save mapping.");}}).show();}).show();
 });}
 private void profileMenu(){
  cancelFill();if(!vaultOK){new AlertDialog.Builder(this).setTitle("Encrypted vault unavailable").setMessage("Reset permanently clears this device's saved profile.").setNegativeButton("Cancel",null).setPositiveButton("Reset vault",(d,w)->resetVault()).show();return;}
  LinkedHashSet<String> sections=new LinkedHashSet<>();for(int i=0;i<schema.length();i++)sections.add(schema.optJSONObject(i).optString("section"));
  ArrayList<String> menu=new ArrayList<>(sections);menu.add("Import resume (PDF / DOCX / TXT)");menu.add("Forget learned fields");menu.add("Clear profile and browsing data");
  new AlertDialog.Builder(this).setTitle("Private profile · encrypted on device").setItems(menu.toArray(new String[0]),(d,i)->{
   if(i<sections.size()){String section=menu.get(i);if("Sensitive".equals(section))authenticateDevice(()->editSection(section));else editSection(section);}else if(i==sections.size())pickResume();else if(i==sections.size()+1)new AlertDialog.Builder(this).setTitle("Forget all site mappings?").setNegativeButton("Cancel",null).setPositiveButton("Forget",(a,b)->{data.remove("mappings");persist();notice("Mappings cleared.");}).show();
   else new AlertDialog.Builder(this).setTitle("Clear all local data?").setMessage("This removes saved profile, learned mappings, browser cookies and site storage.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(a,b)->resetVault()).show();}).show();
 }
 private void resetVault(){try{vault.clear();data=new JSONObject();vaultOK=true;CookieManager.getInstance().removeAllCookies(null);CookieManager.getInstance().flush();WebStorage.getInstance().deleteAllData();web.clearCache(true);web.clearHistory();scanButton.setEnabled(!loading);notice("Local data cleared.");}catch(Exception e){notice("Could not clear vault.");}}
 private void authenticateDevice(Runnable action){
  KeyguardManager km=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
  if(km==null||!km.isDeviceSecure()){notice("Set an Android screen lock before using sensitive information.");return;}
  Intent prompt=km.createConfirmDeviceCredentialIntent("FUGTH Apply","Confirm your device lock to access sensitive information.");
  if(prompt==null){notice("Could not verify device lock.");return;}
  afterDeviceAuth=action;startActivityForResult(prompt,CONFIRM_DEVICE);
 }
 private void editSection(String section){
  ScrollView sc=new ScrollView(this);LinearLayout body=column();body.setPadding(dp(16),dp(8),dp(16),dp(8));sc.addView(body);Map<String,EditText> edits=new LinkedHashMap<>();
  if(section.equals("Sensitive"))body.addView(txt("Optional, first test this preview with invented data. Do not save a real SSN until you have verified the app on your handset and stable update/signing support is available. Prefer typing SSN yourself. Sharing requires a separate page confirmation and device lock.",13,mint));else if(section.equals("Review"))body.addView(txt("Explicitly confirm these answers for every application; protected legal fields remain manual.",13,mint));
  for(int i=0;i<schema.length();i++){JSONObject f=schema.optJSONObject(i);if(!section.equals(f.optString("section")))continue;String key=f.optString("key");body.addView(txt(f.optString("title"),13,white));EditText e=new EditText(this);e.setTextSize(15);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);e.setText(profile().optString(key,""));e.setInputType(InputType.TYPE_CLASS_TEXT|(key.equals("ssn")?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));e.setMaxLines(key.equals("resumeText")||key.equals("duties")||key.equals("coverLetter")?7:2);body.addView(e);edits.put(key,e);}
  new AlertDialog.Builder(this).setTitle(section).setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{for(Map.Entry<String,EditText> e:edits.entrySet()){String v=e.getValue().getText().toString().trim();try{if(v.isEmpty())profile().remove(e.getKey());else profile().put(e.getKey(),v.substring(0,Math.min(v.length(),20000)));}catch(Exception ignored){}}if(persist())notice("Encrypted profile saved.");}).show();
 }
 private void pickResume(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/pdf","application/vnd.openxmlformats-officedocument.wordprocessingml.document","text/plain","text/markdown"});startActivityForResult(i,RESUME);}
 @Override protected void onActivityResult(int req,int code,Intent result){super.onActivityResult(req,code,result);if(req==CONFIRM_DEVICE){Runnable pending=afterDeviceAuth;afterDeviceAuth=null;if(code==RESULT_OK&&pending!=null)pending.run();else notice("Sensitive access cancelled.");return;}if(req==UPLOAD){if(uploadCallback!=null){uploadCallback.onReceiveValue(code==RESULT_OK?WebChromeClient.FileChooserParams.parseResult(code,result):null);uploadCallback=null;}return;}
  if(req==RESUME&&code==RESULT_OK&&result!=null&&result.getData()!=null){Uri u=result.getData();notice("Extracting resume on this device…");new Thread(()->{try{JSONObject p=ResumeImport.suggestions(ResumeImport.text(this,u));runOnUiThread(()->reviewResume(p));}catch(Exception e){runOnUiThread(()->notice("Could not extract resume. Try a text PDF, DOCX or TXT."));}}).start();}
 }
 private void reviewResume(JSONObject p){ScrollView sc=new ScrollView(this);LinearLayout l=column();l.setPadding(dp(16),dp(8),dp(16),dp(8));sc.addView(l);Map<String,EditText> fields=new LinkedHashMap<>();Map<String,CheckBox> checks=new LinkedHashMap<>();
  Iterator<String> it=p.keys();while(it.hasNext()){String key=it.next();CheckBox check=new CheckBox(this);check.setText(fieldDef(key).optString("title"));check.setChecked(false);l.addView(check);EditText e=new EditText(this);e.setText(p.optString(key));e.setTextSize(14);e.setMaxLines(key.equals("resumeText")?8:2);l.addView(e);checks.put(key,check);fields.put(key,e);}
  new AlertDialog.Builder(this).setTitle("Review extracted resume suggestions").setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save checked",(d,w)->{for(String k:fields.keySet())if(checks.get(k).isChecked())try{profile().put(k,fields.get(k).getText().toString());}catch(Exception ignored){}if(persist())notice("Reviewed resume information saved.");}).show();
 }
 private void browserMenu(){
  new AlertDialog.Builder(this).setTitle("Browser tools").setItems(new String[]{"Open current page in system browser","Copy a field label (no answer)","Local practice form"},(d,i)->{
   if(i==0){String url=web.getUrl();if(!valid(url)||PRACTICE.equals(url)){notice("Open a real HTTPS job page first.");return;}try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){notice("No external browser available.");}}
   else if(i==1)copyLabel();else navigate(PRACTICE);
  }).show();
 }
 private void copyLabel(){
  cancelFill();scanMeta((r,page)->{JSONArray a=r.optJSONArray("fields");if(a==null||a.length()==0){notice("No visible labels.");return;}ArrayList<String> names=new ArrayList<>();
   for(int i=0;i<a.length();i++){String label=a.optJSONObject(i).optString("label");if(!label.isEmpty())names.add(label);}
   new AlertDialog.Builder(this).setTitle("Choose a label to report").setItems(names.toArray(new String[0]),(d,i)->{
    String label=names.get(i);new AlertDialog.Builder(this).setTitle("Copy this label only?").setMessage(label+"\n\nNo answer or profile data will be copied. Check that the label itself contains no private information.").setNegativeButton("Cancel",null).setPositiveButton("Copy label",(a2,b)->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Field label",label));notice("Label copied. You can report the mismatch without revealing your data.");}).show();
   }).show();
  });
 }
 private void jobsMenu(){
  ArrayList<String> names=new ArrayList<>();names.add("Local practice form (fake data only)");for(int i=0;i<jobs.length();i++){JSONObject j=jobs.optJSONObject(i);String label=j.optString("title")+"\n"+j.optString("employer");String deadline=j.optString("deadline");if(!deadline.isEmpty())try{label+=java.time.Instant.parse(deadline).isBefore(java.time.Instant.now())?" · deadline passed":" · closes "+java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a",Locale.US).withZone(java.time.ZoneId.of("America/New_York")).format(java.time.Instant.parse(deadline))+" ET";}catch(Exception ignored){}names.add(label);}
  new AlertDialog.Builder(this).setTitle("Job links · confirm current availability").setItems(names.toArray(new String[0]),(d,i)->navigate(i==0?PRACTICE:jobs.optJSONObject(i-1).optString("url"))).show();
 }
 @Override public void onBackPressed(){cancelFill();if(web.canGoBack())web.goBack();else super.onBackPressed();}
 @Override protected void onPause(){super.onPause();cancelFill();}
 @Override protected void onDestroy(){cancelFill();if(uploadCallback!=null)uploadCallback.onReceiveValue(null);if(web!=null){web.stopLoading();web.destroy();}super.onDestroy();}
}
