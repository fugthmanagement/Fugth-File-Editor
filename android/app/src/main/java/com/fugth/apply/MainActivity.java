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
 private static final int RESUME=101, UPLOAD=102, CONFIRM_DEVICE=103, BACKUP_SAVE=104, BACKUP_OPEN=105, PROFILE_PACK=106;
 private static final String PRACTICE="https://appassets.androidplatform.net/practice.html";
 private final Handler handler=new Handler(Looper.getMainLooper());
 private WebView web;private FrameLayout webHost;private EditText address;private TextView origin,status;private Button scanButton,stopButton,tabsButton;
 private static final int MAX_TABS=4;
 private static final class BrowserTab {final WebView view;boolean loading=true,failed=false;BrowserTab(WebView v){view=v;}}
 private final ArrayList<BrowserTab> tabs=new ArrayList<>();private int activeTab=-1;private String screenshotUrl="";private int screenshotEpoch=0;
 private Vault vault;private ContentStore contentStore;private int contentVersion=1;private JSONObject data=new JSONObject();private JSONArray schema,jobs;private String engine;private boolean vaultOK=true, filling=false,loading=true;private int generation=0,operation=0;
 private static final Set<String> AUTO_KEYS=new HashSet<>(Arrays.asList("firstName","middleName","lastName","preferredName","fullName","suffix","email","phone","street","street2","city","state","zip","country","county","linkedin","website","education","school","degree","major","skills","languages","certifications","weekends","overtime","evenings","nights","workType","hours","typingSpeed","adminYears","officeLevel","zoomLevel","clericalYears","customerServiceYears","wordLevel","excelLevel","outlookLevel","supervisoryYears","collegeCredits","degreeStatus","bilingual"));
 private String watcherToken="",watcherUrl="";private boolean autoPaused=false,autoBusy=false,activityVisible=true;private int autoEpoch=0,pollCount=0;private final Set<String> attemptedAuto=new HashSet<>();
 private byte[] pendingBackup;private Runnable afterDeviceAuth;private ValueCallback<Uri[]> uploadCallback;private final int bg=Color.rgb(16,27,48),mint=Color.rgb(141,226,197),white=Color.rgb(235,242,250);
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
  vault=new Vault(this);try{engine=asset("engine.js");String baseSchema=asset("schema.json"),baseJobs=asset("jobs.json");contentStore=new ContentStore(this,new JSONObject(asset("content/update-manifest.json")),baseSchema,baseJobs);ContentPack current=contentStore.current();schema=current.schema;jobs=current.jobs;contentVersion=current.version;}catch(Exception e){finish();return;}
  try{data=vault.read();}catch(Exception e){vaultOK=false;}
  LinearLayout root=column();root.setBackgroundColor(bg);root.setPadding(dp(8),dp(4),dp(8),dp(3));
  LinearLayout head=row();TextView title=txt("FUGTH / APPLY",19,mint);head.addView(title,new LinearLayout.LayoutParams(0,dp(40),1));head.addView(button("Profile",this::profileMenu));head.addView(button("Jobs",this::jobsMenu));head.addView(button("⋮",this::browserMenu));root.addView(head);
  LinearLayout nav=row();nav.addView(button("‹",()->{secureNow();cancelFill();if(web.canGoBack())web.goBack();}));nav.addView(button("›",()->{secureNow();cancelFill();if(web.canGoForward())web.goForward();}));
  address=new EditText(this);address.setTextSize(13);address.setSingleLine(true);address.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);address.setHint("Paste an HTTPS job link");address.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);address.setOnEditorActionListener((v,a,e)->{navigate(address.getText().toString());return true;});nav.addView(address,new LinearLayout.LayoutParams(0,dp(48),1));nav.addView(button("Go",()->navigate(address.getText().toString())));tabsButton=button("1 tab",this::tabsMenu);nav.addView(tabsButton);root.addView(nav);
  origin=txt("Local practice • no real submission",12,mint);root.addView(origin);
  webHost=new FrameLayout(this);root.addView(webHost,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout actions=row();scanButton=button("Scan & fill",this::quickFill);weight(actions,scanButton);weight(actions,button("Auto / Memory",this::autoMenu));stopButton=button("Stop",()->{pauseAuto();notice("Auto stopped. Resume from Auto / Memory.");});weight(actions,stopButton);weight(actions,button("Reload",()->{secureNow();cancelFill();web.reload();}));root.addView(actions);
  status=txt(vaultOK?"Profile stays on-device. Review every page before submitting.":"Vault cannot be opened. Reset it in Profile if you accept data loss.",12,white);status.setMinHeight(dp(34));root.addView(status);setContentView(root);
  createTab(PRACTICE);
 }
 private void setupWeb(WebView target){
  WebView.setWebContentsDebuggingEnabled(false);WebSettings s=target.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(true);s.setGeolocationEnabled(false);s.setSaveFormData(false);s.setSafeBrowsingEnabled(true);
  CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(target,false);
  target.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){if(!r.isForMainFrame())return false;String u=r.getUrl().toString();if(!valid(u)){if(w==web)notice("Blocked non-HTTPS navigation.");return true;}if(w==web){secureNow();cancelFill();stopAutoDocument();}return false;}
   @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){if(r.getUrl().toString().equals(PRACTICE)){try{return new WebResourceResponse("text/html","utf-8",getAssets().open("practice.html"));}catch(Exception ignored){}}if("appassets.androidplatform.net".equals(r.getUrl().getHost()))return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));return null;}
   @Override public void onPageStarted(WebView w,String url,android.graphics.Bitmap icon){BrowserTab t=findTab(w);if(t!=null){t.loading=true;t.failed=false;}if(w!=web)return;secureNow();generation++;stopAutoDocument();cancelFill();loading=true;address.setText(url);origin.setText(site(url));scanButton.setEnabled(false);}
   @Override public void onPageFinished(WebView w,String url){if(!Objects.equals(url,w.getUrl()))return;BrowserTab t=findTab(w);if(t!=null)t.loading=t.failed;if(w!=web)return;loading=t!=null&&t.failed;address.setText(url);origin.setText(site(url));scanButton.setEnabled(vaultOK&&!loading);if(loading){notice("Page failed. Try Reload.");return;}notice(trusted(url)&&!autoPaused?"Trusted application route. Checking automatic memory…":"Ready. Use Auto / Memory once to approve this job site.");if(!autoPaused&&trusted(url))startAuto(url,generation);}
   @Override public void onReceivedSslError(WebView w,SslErrorHandler h,SslError e){h.cancel();BrowserTab t=findTab(w);if(t!=null){t.failed=true;t.loading=true;}if(w!=web)return;secureNow();stopAutoDocument();cancelFill();loading=true;notice("Certificate error: autofill blocked.");}
   @Override public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame()){BrowserTab t=findTab(w);if(t!=null){t.failed=true;t.loading=true;}if(w!=web)return;secureNow();stopAutoDocument();cancelFill();loading=true;scanButton.setEnabled(false);notice("Page unavailable. Check the link / Internet.");}}
   @Override public void doUpdateVisitedHistory(WebView w,String url,boolean reload){if(w!=web)return;if(!screenshotUrl.isEmpty()&&!screenshotUrl.equals(url))secureNow();if(!loading&&!watcherUrl.isEmpty()&&!watcherUrl.equals(url)){stopAutoDocument();if(trusted(url)&&!autoPaused)handler.postDelayed(()->{if(live(url,generation))startAuto(url,generation);},500);}}
  });
  target.setWebChromeClient(new WebChromeClient(){
   @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
   @Override public boolean onCreateWindow(WebView source,boolean dialog,boolean userGesture,Message result){if(source!=web||!userGesture||tabs.size()>=MAX_TABS)return false;WebView n=createTab(null);if(n==null)return false;Object transport=result.obj;if(!(transport instanceof WebView.WebViewTransport)){closeTab(activeTab);return false;}((WebView.WebViewTransport)transport).setWebView(n);result.sendToTarget();return true;}
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams p){if(w!=web)return false;if(uploadCallback!=null)uploadCallback.onReceiveValue(null);uploadCallback=cb;try{Intent i=p.createIntent();i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,UPLOAD);}catch(Exception e){uploadCallback.onReceiveValue(null);uploadCallback=null;notice("Cannot open upload picker.");}return true;}
  });
 }
 private BrowserTab findTab(WebView w){for(BrowserTab t:tabs)if(t.view==w)return t;return null;}
 private WebView createTab(String url){
  if(tabs.size()>=MAX_TABS){notice("Four tabs maximum. Close one before opening another.");return null;}
  WebView w=new WebView(this);w.setBackgroundColor(Color.WHITE);BrowserTab t=new BrowserTab(w);tabs.add(t);setupWeb(w);switchTab(tabs.size()-1);
  if(url!=null)navigate(url);return w;
 }
 private void switchTab(int index){
  if(index<0||index>=tabs.size()||index==activeTab)return;
  secureNow();cancelFill();stopAutoDocument();generation++;
  if(uploadCallback!=null){uploadCallback.onReceiveValue(null);uploadCallback=null;}
  if(web!=null){web.onPause();webHost.removeView(web);}
  activeTab=index;BrowserTab t=tabs.get(index);web=t.view;loading=t.loading||t.failed;
  webHost.addView(web,new FrameLayout.LayoutParams(-1,-1));web.onResume();String url=web.getUrl();address.setText(url==null?"":url);origin.setText(site(url));tabsButton.setText(tabs.size()+" tab"+(tabs.size()==1?"":"s"));scanButton.setEnabled(vaultOK&&!loading);
  notice("Tab "+(index+1)+" / "+tabs.size()+". Other tabs are paused.");
  if(!loading&&valid(url)&&trusted(url)&&!autoPaused)startAuto(url,generation);
 }
 private void closeTab(int index){
  if(index<0||index>=tabs.size())return;
  if(tabs.size()==1){navigate(PRACTICE);return;}
  boolean active=index==activeTab;BrowserTab t=tabs.get(index);if(active){secureNow();stopAutoDocument();cancelFill();generation++;webHost.removeView(t.view);web=null;activeTab=-1;}
  tabs.remove(index);t.view.stopLoading();t.view.destroy();if(active)switchTab(Math.min(index,tabs.size()-1));else{if(index<activeTab)activeTab--;tabsButton.setText(tabs.size()+" tabs");}
 }
 private void tabsMenu(){
  ArrayList<String> items=new ArrayList<>();items.add("New tab");items.add("Close current tab");
  for(int i=0;i<tabs.size();i++){WebView w=tabs.get(i).view;String title=w.getTitle(),u=w.getUrl();items.add((i==activeTab?"✓ ":"")+(i+1)+". "+(title==null||title.isEmpty()?"Application tab":title.substring(0,Math.min(title.length(),65)))+"\n"+site(u));}
  new AlertDialog.Builder(this).setTitle("Browser tabs · 4 maximum").setItems(items.toArray(new String[0]),(d,i)->{if(i==0)newTabDialog();else if(i==1)closeTab(activeTab);else switchTab(i-2);}).show();
 }
 private void newTabDialog(){
  if(tabs.size()>=MAX_TABS){notice("Close a tab before opening another.");return;}EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);input.setHint("HTTPS job URL");
  new AlertDialog.Builder(this).setTitle("New browser tab").setView(input).setNegativeButton("Cancel",null).setNeutralButton("Practice",(d,w)->createTab(PRACTICE)).setPositiveButton("Open",(d,w)->{String u=input.getText().toString().trim();if(!u.contains("://"))u="https://"+u;if(valid(u))createTab(u);else notice("HTTPS link required.");}).show();
 }
 private void secureNow(){screenshotEpoch++;screenshotUrl="";getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);}
 private void screenshotMode(){
  if(!screenshotUrl.isEmpty()){secureNow();notice("Screenshot mode off.");return;}
  final String url=web.getUrl();final int page=generation;if(!live(url,page)){notice("Open an ordinary HTTPS page first.");return;}
  web.evaluateJavascript(engine+".captureSafe("+JSONObject.quote(url)+","+localPractice(url)+")",raw->{if(!live(url,page)||!"true".equals(raw)){notice("Screenshot mode unavailable on protected or sensitive pages.");return;}
   new AlertDialog.Builder(this).setTitle("Allow screenshots on this page?").setMessage("Android screenshots and assistant overlays may see ordinary personal info on this page. Enable only when you intend to share or inspect it. Profile, memory, sensitive pages and new tabs stay protected. This does not grant Gemini access or bypass its own permissions.").setNegativeButton("Keep protected",null).setPositiveButton("Allow this page",(d,w)->{if(!live(url,page))return;web.evaluateJavascript(engine+".captureSafe("+JSONObject.quote(url)+",false)",again->{if(live(url,page)&&"true".equals(again)){int epoch=++screenshotEpoch;screenshotUrl=url;getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);notice("Screenshot mode on for this page only.");checkScreenshot(url,page,epoch);}});}).show();
  });
 }
 private void checkScreenshot(String url,int page,int epoch){handler.postDelayed(()->{if(epoch!=screenshotEpoch||!url.equals(screenshotUrl))return;if(!live(url,page)){secureNow();return;}web.evaluateJavascript(engine+".captureSafe("+JSONObject.quote(url)+",false)",raw->{if(epoch!=screenshotEpoch)return;if(!live(url,page)||!"true".equals(raw)){secureNow();notice("Screenshot mode disabled: page became protected.");}else checkScreenshot(url,page,epoch);});},650);}
 private boolean valid(String url){try{Uri u=Uri.parse(url);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&!u.getHost().isEmpty()&&u.getUserInfo()==null;}catch(Exception e){return false;}}
 private String site(String url){try{Uri u=Uri.parse(url);return "https://"+u.getHost()+(u.getPort()==-1?"":":"+u.getPort());}catch(Exception e){return "";}}
 private void navigate(String u){secureNow();u=u.trim();if(!u.contains("://"))u="https://"+u;if(!valid(u)){notice("HTTPS link required.");return;}cancelFill();stopAutoDocument();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);address.clearFocus();web.loadUrl(u);}
 private void cancelFill(){operation++;filling=false;}
 private boolean live(String url,int page){return web!=null&&valid(url)&&TabGuard.current(loading,page,generation,url,web.getUrl());}
 private String route(String url){if(!valid(url))return "";Uri u=Uri.parse(url);String path=u.getEncodedPath();return site(url)+(path==null||path.isEmpty()?"/":path);}
 private boolean trusted(String url){String r=route(url);return !r.isEmpty()&&(obj(data,"autoTrust").optBoolean(r,false)||obj(data,"autoTrust").optBoolean(site(url)+"/*",false));}
 private JSONObject remembered(String host){return obj(obj(data,"autoMemory"),host);}
 private JSONObject ignored(String host){return obj(obj(data,"autoIgnored"),host);}
 private boolean localPractice(String url){return PRACTICE.equals(url);}
 private void pauseAuto(){autoPaused=true;stopAutoDocument();cancelFill();}
 private void stopAutoDocument(){
  autoEpoch++;autoBusy=false;attemptedAuto.clear();String token=watcherToken,url=watcherUrl;watcherToken="";watcherUrl="";
  if(web!=null&&!token.isEmpty()&&!url.isEmpty())web.evaluateJavascript("(()=>{const x=globalThis["+JSONObject.quote(token)+"];if(!x||!x.drain)return {ok:false};const res=x.drain(true);x.dispose();return res})()",raw->{JSONObject r=parseResult(raw);if(r!=null&&r.optBoolean("ok")&&trusted(url)&&vaultOK)rememberEntries(url,r.optJSONArray("entries"));});
 }
 private boolean autoLive(String url,int page,int epoch){return vaultOK&&activityVisible&&!autoPaused&&autoEpoch==epoch&&trusted(url)&&live(url,page);}
 private String norm(String value){return java.text.Normalizer.normalize(value.replaceAll("([a-z])([A-Z])","$1 $2"),java.text.Normalizer.Form.NFKD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ").trim();}
 private boolean memoryValue(String value,String key){return (AUTO_KEYS.contains(key)||AnswerMemory.CUSTOM.equals(key))&&AnswerMemory.value(value,key);}
 private boolean supportedLabel(String host,String label,String key){
  if(label.isEmpty()||!norm(label).equals(label)||AnswerMemory.protectedLabel(label))return false;
  if(AnswerMemory.CUSTOM.equals(key))return AnswerMemory.customLabel(label);
  if(!AUTO_KEYS.contains(key)||label.length()>250)return false;
  JSONObject def=fieldDef(key);JSONArray aliases=def.optJSONArray("aliases");
  if(aliases!=null)for(int i=0;i<aliases.length();i++)if(label.equals(aliases.optString(i)))return true;
  return key.equals(mappings(host).optString(label));
 }
 private void startAuto(String url,int page){
  if(!live(url,page)||!trusted(url)||autoPaused||!vaultOK||!activityVisible)return;
  if(url.equals(watcherUrl)&&!watcherToken.isEmpty())return;
  stopAutoDocument();int epoch=autoEpoch;String token="fugth_"+UUID.randomUUID().toString().replace("-","");watcherToken=token;watcherUrl=url;pollCount=0;
  web.evaluateJavascript(engine+".jobPage("+JSONObject.quote(url)+","+localPractice(url)+")",gate->{if(!autoLive(url,page,epoch))return;if(!obj(data,"autoTrust").optBoolean(route(url),false)&&!"true".equals(gate)){stopAutoDocument();notice("Auto waits for an application page.");return;}
  web.evaluateJavascript(engine+".installWatcher("+schema+","+mappings(site(url))+","+JSONObject.quote(url)+","+JSONObject.quote(token)+","+localPractice(url)+")",raw->{JSONObject r=parseResult(raw);if(!autoLive(url,page,epoch))return;if(r==null||!r.optBoolean("ok")){stopAutoDocument();notice("Auto skipped: not a safe application document.");return;}notice("Auto memory on · real edits saved automatically.");autoScan(url,page,epoch);pollMemory(url,page,epoch,token);});});
 }
 private void pollMemory(String url,int page,int epoch,String token){
  if(!autoLive(url,page,epoch)||!token.equals(watcherToken))return;
  handler.postDelayed(()->{if(!autoLive(url,page,epoch)||!token.equals(watcherToken))return;
   web.evaluateJavascript("(()=>{const x=globalThis["+JSONObject.quote(token)+"];return x&&x.drain?x.drain():{ok:false,entries:[]}})()",raw->{
    if(!autoLive(url,page,epoch)||!token.equals(watcherToken))return;JSONObject r=parseResult(raw);
    if(r==null||!r.optBoolean("ok")){stopAutoDocument();notice("Auto stopped: document changed.");return;}
    JSONArray entries=r.optJSONArray("entries");int count=rememberEntries(url,entries);if(count>0)notice(count==1?"Question & answer saved.":count+" questions & answers saved.");
    if(++pollCount%5==0&&!autoBusy&&!filling)autoScan(url,page,epoch);
    pollMemory(url,page,epoch,token);
   });
  },300);
 }
 private int rememberEntries(String url,JSONArray entries){
  if(entries==null||!trusted(url)||!vaultOK)return 0;String host=site(url);JSONObject memory=remembered(host);int changed=0;int total=0;JSONObject all=obj(data,"autoMemory");Iterator<String> countHosts=all.keys();while(countHosts.hasNext()){JSONObject h=all.optJSONObject(countHosts.next());if(h!=null)total+=h.length();}ArrayList<JSONObject> saved=new ArrayList<>();
  for(int i=0;i<Math.min(entries.length(),200);i++){JSONObject e=entries.optJSONObject(i);if(e==null)continue;String label=e.optString("label"),key=e.optString("key"),value=e.optString("value").trim(),type=e.optString("type"),mode=e.optString("mode");
   if(!host.equals(e.optString("origin"))||ignored(host).optBoolean(label)||!supportedLabel(host,label,key)||!AnswerMemory.safeEntry(label,e)||!Arrays.asList("safe","review").contains(mode)||!AnswerMemory.TYPES.contains(type))continue;
   JSONObject old=memory.optJSONObject(label);if(old!=null&&value.equals(old.optString("value"))&&key.equals(old.optString("key")))continue;
   if(old==null&&(memory.length()>=1000||total>=5000)){notice("Memory limit reached. Review or remove old answers.");continue;}if(old==null)total++;
   try{memory.put(label,new JSONObject().put("value",value).put("key",key).put("mode",mode).put("type",type).put("question",e.optString("question",label).substring(0,Math.min(250,e.optString("question",label).length()))).put("context",e.optString("context").substring(0,Math.min(250,e.optString("context").length()))).put("cleared",e.optBoolean("cleared")).put("tags",AnswerMemory.CUSTOM.equals(key)?new JSONArray(Arrays.asList("application","custom-question",mode)):fieldDef(key).optJSONArray("tags")).put("savedAt",System.currentTimeMillis()).put("event","question_answer_saved"));saved.add(e);changed++;}catch(Exception ignored){}
  }
  if(changed>0){if(!persist())return 0;int page=generation;for(JSONObject e:saved)if(live(url,page))web.evaluateJavascript(engine+".markSaved("+schema+","+mappings(host)+","+JSONObject.quote(url)+","+e+","+localPractice(url)+")",null);}return changed;
 }
 private String automaticValue(String host,JSONObject f){
  String label=f.optString("memoryLabel"),key=f.optString("key");if(!supportedLabel(host,label,key))return "";
  String value=AnswerMemory.resolve(obj(data,"autoMemory"),obj(data,"autoIgnored"),profile(),host,f);
  return memoryValue(value,key)&&choiceMatches(f,value)?value:"";
 }
 private String fieldIdentity(JSONObject f){return f.optString("memoryLabel")+"|"+f.optString("name")+"|"+f.optString("id")+"|"+f.optInt("index")+"|"+f.optString("option");}
 private void autoScan(String url,int page,int epoch){
  if(!autoLive(url,page,epoch)||autoBusy||filling)return;autoBusy=true;String host=site(url);
  web.evaluateJavascript(engine+".autoScan("+schema+","+mappings(host)+","+JSONObject.quote(url)+","+localPractice(url)+")",raw->{
   if(!autoLive(url,page,epoch))return;JSONObject r=parseResult(raw);JSONArray a=r==null?null:r.optJSONArray("fields");
   if(a==null||!url.equals(r.optString("url"))){autoBusy=false;notice("Auto skipped unsafe or changed document.");return;}
   ArrayList<JSONObject> chosen=new ArrayList<>();for(int i=0;i<a.length();i++){JSONObject f=a.optJSONObject(i);if(f==null||attemptedAuto.contains(fieldIdentity(f))||automaticValue(host,f).isEmpty())continue;attemptedAuto.add(fieldIdentity(f));chosen.add(f);}
   if(chosen.isEmpty()){autoBusy=false;return;}autoFillNext(url,page,epoch,chosen,0,0);
  });
 }
 private void autoFillNext(String url,int page,int epoch,ArrayList<JSONObject> chosen,int at,int success){
  if(!autoLive(url,page,epoch))return;
  if(at>=chosen.size()){autoBusy=false;notice("Auto filled "+success+" / "+chosen.size()+". Check remaining answers and submit yourself.");return;}
  JSONObject f=chosen.get(at);String value=automaticValue(site(url),f);
  if(value.isEmpty()){autoFillNext(url,page,epoch,chosen,at+1,success);return;}
  notice("Auto filling "+(at+1)+"/"+chosen.size()+" · "+f.optString("label"));
  web.evaluateJavascript(engine+".autoApply("+schema+","+mappings(site(url))+","+JSONObject.quote(url)+","+f+","+JSONObject.quote(value)+","+localPractice(url)+")",raw->{if(!autoLive(url,page,epoch))return;JSONObject r=parseResult(raw);int n=success+(r!=null&&r.optBoolean("ok")?1:0);handler.postDelayed(()->autoFillNext(url,page,epoch,chosen,at+1,n),350);});
 }
 private void autoMenu(){
  if(!vaultOK){notice("Unlock or reset the vault first.");return;}
  String url=web.getUrl(),host=site(url),r=route(url);boolean yes=trusted(url);
  String[] options={yes?(autoPaused?"Resume automatic memory":"Pause automatic memory"):"Trust this application route","Review / remove remembered answers","Review ignored fields","Revoke this application route","Clear all automatic memory and trust","Encrypted backup / restore","All remembered sites","Fill remembered answers now","Review profile fill (manual)","Approve job pages on this site"};
  new AlertDialog.Builder(this).setTitle((yes?"Trusted route":"Auto / Memory")+" · "+host).setItems(options,(d,i)->{
   if(i==0){if(yes){if(autoPaused){autoPaused=false;startAuto(url,generation);}else{pauseAuto();notice("Auto paused.");}}else if(!loading&&valid(url)){
    int page=generation;web.evaluateJavascript(engine+".applicationPage("+JSONObject.quote(url)+","+localPractice(url)+")",raw->{if(!live(url,page)||!"true".equals(raw)){notice("Auto unavailable on this login/account or unsafe page.");return;}
     new AlertDialog.Builder(this).setTitle("Enable automatic learning?").setMessage(host+"\nAutomatically remember your ordinary answers and fill blank matching questions. Reuse consistent answers from other approved job sites. Sensitive/legal questions and role-specific drafts stay manual. The site can read filled values immediately.").setNegativeButton("Cancel",null).setNeutralButton("This page only",(a,b)->grantAuto(url,page,r)).setPositiveButton("Job pages on this site",(a,b)->grantAuto(url,page,site(url)+"/*")).show();});
   }}else if(i==1)memoryMenu(host,false);else if(i==2)memoryMenu(host,true);else if(i==3){pauseAuto();obj(data,"autoTrust").remove(r);obj(data,"autoTrust").remove(host+"/*");persist();notice("Trust revoked for this site and route.");}
   else if(i==5)backupMenu();else if(i==6)allMemorySites();else if(i==8)scan();else if(i==9){if(loading||!valid(url))return;int page=generation;web.evaluateJavascript(engine+".applicationPage("+JSONObject.quote(url)+","+localPractice(url)+")",raw->{if(!live(url,page)||!"true".equals(raw)){notice("Open a safe job application first.");return;}new AlertDialog.Builder(this).setTitle("Approve job pages on "+host+"?").setMessage("Remember ordinary edits and reuse consistent answers on job application pages only. Sensitive and contextual answers stay manual.").setNegativeButton("Cancel",null).setPositiveButton("Approve",(a,b)->grantAuto(url,page,host+"/*")).show();});}else if(i==7){if(!trusted(url)){notice("Approve this application first.");return;}autoPaused=false;stopAutoDocument();startAuto(url,generation);}else new AlertDialog.Builder(this).setTitle("Clear all automatic answers and trust?").setMessage("Saved profile and manually learned mappings are kept. Automatic answers, ignored labels and all trusted routes are removed.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(a,b)->{pauseAuto();data.remove("autoMemory");data.remove("autoIgnored");data.remove("autoTrust");persist();notice("Automatic memory cleared.");}).show();
  }).show();
 }
 private void grantAuto(String url,int page,String scope){if(!live(url,page))return;try{obj(data,"autoTrust").put(scope,true);obj(data,"autoTrust").put(route(url),true);}catch(Exception ignored){}if(persist()){autoPaused=false;stopAutoDocument();startAuto(url,page);}}
 private void backupMenu(){secureNow();pauseAuto();new AlertDialog.Builder(this).setTitle("Portable encrypted backup").setMessage("Back up ordinary profile answers and learned values using a separate passphrase. DOB, SSN, résumé text, passwords and trust permissions are excluded. Restoring requires approving application routes again.").setNegativeButton("Cancel",null).setNeutralButton("Restore",(d,w)->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,BACKUP_OPEN);}).setPositiveButton("Export",(d,w)->backupPass(null)).show();}
 private JSONObject safeBackup()throws Exception{
  JSONObject p=new JSONObject();for(int i=0;i<schema.length();i++){JSONObject f=schema.optJSONObject(i);String key=f.optString("key"),value=profile().optString(key);if(ProfilePack.portable(f)&&ProfilePack.safeText(value,3000))p.put(key,value);}
  JSONObject result=new JSONObject().put("profile",p).put("memory",obj(data,"autoMemory")).put("ignored",obj(data,"autoIgnored")).put("answerCards",cards()).put("bookmarks",bookmarks());return result;
 }
 private void backupPass(Uri restoring){secureNow();
  EditText input=new EditText(this);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);input.setHint("At least 12 characters");
  new AlertDialog.Builder(this).setTitle(restoring==null?"Create backup passphrase":"Backup passphrase").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->{
   char[] pass=input.getText().toString().toCharArray();input.setText("");if(pass.length<12){Arrays.fill(pass,'\0');notice("Backup passphrase must be at least 12 characters.");return;}
   new Thread(()->{try{
    if(restoring==null){JSONObject safe=safeBackup();byte[] blob=PortableBackup.seal(safe,pass);runOnUiThread(()->{pendingBackup=blob;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/octet-stream");i.putExtra(Intent.EXTRA_TITLE,"FUGTH-Apply-Memory.fugth");startActivityForResult(i,BACKUP_SAVE);});}
    else{byte[] blob;try(InputStream in=getContentResolver().openInputStream(restoring)){if(in==null)throw new IOException();blob=ResumeImport.limited(in,16*1024*1024+128);}JSONObject data=PortableBackup.open(blob,pass);runOnUiThread(()->restoreBackup(data));}
   }catch(Exception e){runOnUiThread(()->notice("Backup failed. Check the passphrase or file."));}finally{Arrays.fill(pass,'\0');}}).start();
  }).show();
 }
 private void restoreBackup(JSONObject backup){secureNow();
  new AlertDialog.Builder(this).setTitle("Restore ordinary profile and memory?").setMessage("Matching ordinary values will be replaced. Sensitive fields are not imported. All application trust is cleared and must be approved again.").setNegativeButton("Cancel",null).setPositiveButton("Restore",(d,w)->{
   pauseAuto();JSONObject p=backup.optJSONObject("profile");if(p!=null)for(int i=0;i<schema.length();i++){JSONObject f=schema.optJSONObject(i);String key=f.optString("key"),v=p.optString(key);if(ProfilePack.portable(f)&&ProfilePack.safeText(v,3000))try{profile().put(key,v);}catch(Exception ignored){}}
   JSONObject mem=backup.optJSONObject("memory");if(mem!=null){Iterator<String> hosts=mem.keys();int max=0;while(hosts.hasNext()&&max++<100){String host=hosts.next();if(!valid(host)||!site(host).equals(host))continue;JSONObject entries=mem.optJSONObject(host);if(entries==null)continue;Iterator<String> it=entries.keys();int n=0;while(it.hasNext()&&n++<1000){String label=it.next();JSONObject e=entries.optJSONObject(label);if(e==null)continue;String key=e.optString("key"),value=e.optString("value");if(supportedLabel(host,label,key)&&AnswerMemory.safeEntry(label,e))try{remembered(host).put(label,new JSONObject().put("key",key).put("value",value).put("mode",e.optString("mode")).put("type",e.optString("type")).put("cleared",e.optBoolean("cleared")).put("question",e.optString("question",label)).put("context",e.optString("context")).put("tags",e.optJSONArray("tags")));}catch(Exception ignored){}}}}
   JSONObject ignores=backup.optJSONObject("ignored");if(ignores!=null){Iterator<String> hosts=ignores.keys();int max=0;while(hosts.hasNext()&&max++<100){String host=hosts.next();if(!valid(host)||!site(host).equals(host))continue;JSONObject labels=ignores.optJSONObject(host);if(labels==null)continue;Iterator<String> it=labels.keys();int n=0;while(it.hasNext()&&n++<1000){String label=it.next();if(label.length()<=480&&norm(label).equals(label)&&labels.optBoolean(label))try{ignored(host).put(label,true);}catch(Exception ignored){}}}}
   try{JSONArray incoming=backup.optJSONArray("answerCards");if(incoming!=null){JSONObject validated=ProfilePack.parse(new JSONObject().put("format",ProfilePack.FORMAT).put("profile",new JSONObject()).put("answerCards",incoming),schema);JSONArray safe=validated.optJSONArray("answerCards");if(safe!=null)for(int i=0;i<safe.length()&&cards().length()<100;i++)cards().put(safe.optJSONObject(i));}}catch(Exception ignored){}JSONArray marks=backup.optJSONArray("bookmarks");if(marks!=null)for(int i=0;i<Math.min(marks.length(),100)&&bookmarks().length()<100;i++){JSONObject b=marks.optJSONObject(i);if(b==null)continue;String title=b.optString("title"),url=b.optString("url");if(!title.isEmpty()&&title.length()<=120&&safeBookmark(url))try{bookmarks().put(new JSONObject().put("title",title).put("url",url));}catch(Exception ignored){}}data.remove("autoTrust");persist();notice("Ordinary memory restored. Trust application routes again.");
  }).show();
 }
 private void allMemorySites(){secureNow();
  pauseAuto();LinkedHashSet<String> hosts=new LinkedHashSet<>();Iterator<String> a=obj(data,"autoMemory").keys();while(a.hasNext())hosts.add(a.next());Iterator<String> b=obj(data,"autoIgnored").keys();while(b.hasNext())hosts.add(b.next());ArrayList<String> list=new ArrayList<>(hosts);
  if(list.isEmpty()){notice("No site memory yet.");return;}
  new AlertDialog.Builder(this).setTitle("All remembered sites").setItems(list.toArray(new String[0]),(d,i)->new AlertDialog.Builder(this).setTitle(list.get(i)).setItems(new String[]{"Remembered answers","Ignored labels"},(x,j)->memoryMenu(list.get(i),j==1)).show()).show();
 }
 private void memoryMenu(String host,boolean listIgnored){secureNow();
  pauseAuto();JSONObject values=listIgnored?ignored(host):remembered(host);ArrayList<String> labels=new ArrayList<>(),names=new ArrayList<>();Iterator<String> it=values.keys();while(it.hasNext()){String label=it.next();labels.add(label);JSONObject entry=values.optJSONObject(label);names.add(listIgnored||entry==null?label:entry.optString("question",label)+"\n"+(entry.optBoolean("cleared")?"Cleared — do not refill":entry.optString("value"))+" · "+(AnswerMemory.CUSTOM.equals(entry.optString("key"))&&"review".equals(entry.optString("mode"))?"review only":entry.optString("key")));}
  if(labels.isEmpty()){notice(listIgnored?"No ignored fields on this site.":"No remembered answers on this site yet.");return;}
  new AlertDialog.Builder(this).setTitle((listIgnored?"Ignored fields":"Remembered answers")+" · "+host).setItems(names.toArray(new String[0]),(d,i)->{
   String label=labels.get(i);new AlertDialog.Builder(this).setTitle(listIgnored?"Allow this field again?":"Remove and ignore this answer?").setMessage(label+(listIgnored?"\nFuture real edits can be learned when Auto is resumed.":"\nRemoves the learned value and prevents automatic fill from the profile for this label.")).setNegativeButton("Cancel",null).setNeutralButton(listIgnored?"Close":"Copy reviewed answer",(a,b)->{JSONObject entry=values.optJSONObject(label);if(!listIgnored&&entry!=null){android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);clipboard.setPrimaryClip(ClipData.newPlainText("Reviewed answer",entry.optString("value")));notice("Answer copied. Review before pasting.");}}).setPositiveButton(listIgnored?"Allow":"Remove",(a,b)->{if(listIgnored)ignored(host).remove(label);else{remembered(host).remove(label);try{ignored(host).put(label,true);}catch(Exception ignored){}}persist();notice(listIgnored?"Field allowed again. Resume Auto when ready.":"Answer removed. Auto remains paused.");}).show();
  }).show();
 }
 private JSONObject parseResult(String raw){try{return new JSONObject(raw);}catch(Exception e){try{return new JSONObject(new JSONTokener(raw).nextValue().toString());}catch(Exception ignored){return null;}}}
 private void scanMeta(java.util.function.BiConsumer<JSONObject,Integer> ready){
  if(!vaultOK||loading||!valid(web.getUrl())){notice("Open a loaded HTTPS page and unlock your profile first.");return;}
  String url=web.getUrl(),host=site(url);int page=generation;
  web.evaluateJavascript(engine+".scan("+schema+","+mappings(host)+","+JSONObject.quote(host)+","+JSONObject.quote(url)+")",raw->{JSONObject r=parseResult(raw);if(!live(url,page)||r==null||!url.equals(r.optString("url"))||!host.equals(r.optString("origin"))){notice("Page changed or scan unavailable.");return;}ready.accept(r,page);});
 }
 private JSONObject fieldDef(String key){for(int i=0;i<schema.length();i++){JSONObject f=schema.optJSONObject(i);if(f.optString("key").equals(key))return f;}return new JSONObject();}
 private boolean choiceMatches(JSONObject f,String value){if("checkbox".equals(f.optString("type")))return "Yes".equals(value);if(!"radio".equals(f.optString("type")))return true;String t=f.optString("option").trim().toLowerCase(Locale.ROOT);return t.equals(value.trim().toLowerCase(Locale.ROOT));}
 private void quickFill(){
  String url=web.getUrl();if(trusted(url)&&!loading&&vaultOK){if(autoPaused){autoPaused=false;startAuto(url,generation);}else if(!watcherUrl.equals(url)||watcherToken.isEmpty())startAuto(url,generation);else autoScan(url,generation,autoEpoch);notice("Checking remembered answers. Use Auto / Memory for manual review.");}else scan();
 }
 private void scan(){pauseAuto();cancelFill();notice("Scanning visible form fields…");scanMeta((result,page)->showPlan(result,page));}
 private void showPlan(JSONObject result,int page){secureNow();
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
 private void learn(){pauseAuto();cancelFill();scanMeta((r,page)->{
  JSONArray arr=r.optJSONArray("fields");ArrayList<JSONObject> eligible=new ArrayList<>();ArrayList<String> labels=new ArrayList<>();if(arr==null)return;
  for(int i=0;i<arr.length();i++){JSONObject f=arr.optJSONObject(i);String reason=f.optString("reason");if(!f.optString("explicit").isEmpty()&&!reason.contains("protected")&&!reason.contains("sensitive")&&!reason.contains("already")&&!reason.contains("mismatch")&&!f.optString("mode").equals("sensitive")){eligible.add(f);labels.add(f.optString("label"));}}
  if(eligible.isEmpty()){notice("No eligible labelled field to learn.");return;}
  new AlertDialog.Builder(this).setTitle("Choose a field to remember").setItems(labels.toArray(new String[0]),(d,i)->{JSONObject f=eligible.get(i);ArrayList<String> keys=new ArrayList<>(),names=new ArrayList<>();for(int j=0;j<schema.length();j++){JSONObject def=schema.optJSONObject(j);if(!def.optString("mode").equals("sensitive")){keys.add(def.optString("key"));names.add(def.optString("title"));}}
   new AlertDialog.Builder(this).setTitle("Map “"+f.optString("label")+"” to…").setItems(names.toArray(new String[0]),(a,b)->{String url=r.optString("url");if(!live(url,page)){notice("Page changed.");return;}String host=site(url);String normalized=f.optString("label").replaceAll("([a-z])([A-Z])","$1 $2").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+"," ").trim();try{mappings(host).put(normalized,keys.get(b));if(persist())notice("Learned exact label for "+host+". Scan again.");}catch(Exception e){notice("Could not save mapping.");}}).show();}).show();
 });}
 private void profileMenu(){secureNow();
  pauseAuto();if(!vaultOK){new AlertDialog.Builder(this).setTitle("Encrypted vault unavailable").setMessage("Reset permanently clears this device's saved profile.").setNegativeButton("Cancel",null).setPositiveButton("Reset vault",(d,w)->resetVault()).show();return;}
  LinkedHashSet<String> sections=new LinkedHashSet<>();for(int i=0;i<schema.length();i++)sections.add(schema.optJSONObject(i).optString("section"));
  ArrayList<String> menu=new ArrayList<>(sections);menu.add("Import resume (PDF / DOCX / TXT)");menu.add("Import private profile JSON");menu.add("Answer cards · review and compare");menu.add("Forget learned fields");menu.add("Clear profile and browsing data");
  new AlertDialog.Builder(this).setTitle("Private profile · encrypted on device").setItems(menu.toArray(new String[0]),(d,i)->{
   if(i<sections.size()){String section=menu.get(i);if("Sensitive".equals(section))authenticateDevice(()->editSection(section));else editSection(section);}else if(i==sections.size())pickResume();else if(i==sections.size()+1)pickProfilePack();else if(i==sections.size()+2)answerCardsMenu("");else if(i==sections.size()+3)new AlertDialog.Builder(this).setTitle("Forget all site mappings?").setNegativeButton("Cancel",null).setPositiveButton("Forget",(a,b)->{data.remove("mappings");persist();notice("Mappings cleared.");}).show();
   else new AlertDialog.Builder(this).setTitle("Clear all local data?").setMessage("This removes saved profile, learned mappings, browser cookies and site storage.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(a,b)->resetVault()).show();}).show();
 }
 private void resetVault(){secureNow();pauseAuto();try{vault.clear();data=new JSONObject();vaultOK=true;generation++;if(uploadCallback!=null){uploadCallback.onReceiveValue(null);uploadCallback=null;}for(BrowserTab t:new ArrayList<>(tabs)){t.view.stopLoading();t.view.clearCache(true);t.view.clearHistory();webHost.removeView(t.view);t.view.destroy();}tabs.clear();web=null;activeTab=-1;WebStorage.getInstance().deleteAllData();CookieManager.getInstance().removeAllCookies(done->{CookieManager.getInstance().flush();if(web==null)createTab(PRACTICE);notice("Local profile, memory, tabs and browsing data cleared.");});}catch(Exception e){notice("Could not clear vault.");}}
 private void authenticateDevice(Runnable action){secureNow();
  KeyguardManager km=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
  if(km==null||!km.isDeviceSecure()){notice("Set an Android screen lock before using sensitive information.");return;}
  Intent prompt=km.createConfirmDeviceCredentialIntent("FUGTH Apply","Confirm your device lock to access sensitive information.");
  if(prompt==null){notice("Could not verify device lock.");return;}
  afterDeviceAuth=action;startActivityForResult(prompt,CONFIRM_DEVICE);
 }
 private void editSection(String section){secureNow();
  ScrollView sc=new ScrollView(this);LinearLayout body=column();body.setPadding(dp(16),dp(8),dp(16),dp(8));sc.addView(body);Map<String,EditText> edits=new LinkedHashMap<>();
  if(section.equals("Sensitive"))body.addView(txt("Optional, first test this preview with invented data. Do not save a real SSN until you have verified the app on your handset and stable update/signing support is available. Prefer typing SSN yourself. Sharing requires a separate page confirmation and device lock.",13,mint));else if(section.equals("Review"))body.addView(txt("Explicitly confirm these answers for every application; protected legal fields remain manual.",13,mint));
  for(int i=0;i<schema.length();i++){JSONObject f=schema.optJSONObject(i);if(!section.equals(f.optString("section")))continue;String key=f.optString("key");body.addView(txt(f.optString("title"),13,white));EditText e=new EditText(this);e.setTextSize(15);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);e.setText(profile().optString(key,""));e.setInputType(InputType.TYPE_CLASS_TEXT|(key.equals("ssn")?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));e.setMaxLines(key.equals("resumeText")||key.equals("duties")||key.equals("coverLetter")?7:2);body.addView(e);edits.put(key,e);}
  new AlertDialog.Builder(this).setTitle(section).setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{for(Map.Entry<String,EditText> e:edits.entrySet()){String v=e.getValue().getText().toString().trim();try{if(v.isEmpty())profile().remove(e.getKey());else profile().put(e.getKey(),v.substring(0,Math.min(v.length(),20000)));}catch(Exception ignored){}}if(persist())notice("Encrypted profile saved.");}).show();
 }
 private void pickResume(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/pdf","application/vnd.openxmlformats-officedocument.wordprocessingml.document","text/plain","text/markdown"});startActivityForResult(i,RESUME);}
 @Override protected void onActivityResult(int req,int code,Intent result){super.onActivityResult(req,code,result);if(req==PROFILE_PACK){if(code==RESULT_OK&&result!=null&&result.getData()!=null){Uri u=result.getData();secureNow();new Thread(()->{try(InputStream in=getContentResolver().openInputStream(u)){if(in==null)throw new IOException();JSONObject raw=new JSONObject(new String(ResumeImport.limited(in,512*1024),StandardCharsets.UTF_8));JSONObject pack=ProfilePack.parse(raw,schema);runOnUiThread(()->reviewProfilePack(pack));}catch(Exception e){runOnUiThread(()->notice("Profile pack could not be read. Use FUGTH private profile JSON."));}}).start();}return;}if(req==BACKUP_SAVE){byte[] blob=pendingBackup;pendingBackup=null;if(code==RESULT_OK&&result!=null&&result.getData()!=null&&blob!=null){try(OutputStream o=getContentResolver().openOutputStream(result.getData())){if(o==null)throw new IOException();o.write(blob);notice("Encrypted backup saved.");}catch(Exception e){notice("Backup write failed.");}}if(blob!=null)Arrays.fill(blob,(byte)0);return;}if(req==BACKUP_OPEN){if(code==RESULT_OK&&result!=null&&result.getData()!=null)backupPass(result.getData());return;}if(req==CONFIRM_DEVICE){Runnable pending=afterDeviceAuth;afterDeviceAuth=null;if(code==RESULT_OK&&pending!=null)pending.run();else notice("Sensitive access cancelled.");return;}if(req==UPLOAD){if(uploadCallback!=null){uploadCallback.onReceiveValue(code==RESULT_OK?WebChromeClient.FileChooserParams.parseResult(code,result):null);uploadCallback=null;}return;}
  if(req==RESUME&&code==RESULT_OK&&result!=null&&result.getData()!=null){Uri u=result.getData();notice("Extracting resume on this device…");new Thread(()->{try{JSONObject p=ResumeImport.suggestions(ResumeImport.text(this,u));runOnUiThread(()->reviewResume(p));}catch(Exception e){runOnUiThread(()->notice("Could not extract resume. Try a text PDF, DOCX or TXT."));}}).start();}
 }
 private void pickProfilePack(){secureNow();pauseAuto();Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"application/json","text/plain","application/octet-stream"});startActivityForResult(i,PROFILE_PACK);}
 private JSONArray cards(){JSONArray a=data.optJSONArray("answerCards");if(a==null){a=new JSONArray();try{data.put("answerCards",a);}catch(Exception ignored){}}return a;}
 private void reviewProfilePack(JSONObject pack){
  secureNow();pauseAuto();JSONObject proposed=pack.optJSONObject("profile");JSONArray proposedCards=pack.optJSONArray("answerCards");ScrollView sc=new ScrollView(this);LinearLayout l=column();l.setPadding(dp(16),dp(8),dp(16),dp(8));sc.addView(l);
  l.addView(txt("Check only details you have verified. Nothing is submitted. Answer cards are manual reference material only. The original JSON is plaintext; remove it after import if appropriate.",13,mint));
  Map<String,CheckBox> checks=new LinkedHashMap<>();Map<String,EditText> fields=new LinkedHashMap<>();
  if(proposed!=null){Iterator<String> it=proposed.keys();while(it.hasNext()){String key=it.next();CheckBox c=new CheckBox(this);c.setText(fieldDef(key).optString("title",key));l.addView(c);EditText e=new EditText(this);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);e.setText(proposed.optString(key));e.setMaxLines(4);l.addView(e);checks.put(key,c);fields.put(key,e);}}
  ArrayList<CheckBox> cardChecks=new ArrayList<>();ArrayList<JSONObject> candidateCards=new ArrayList<>();
  if(proposedCards!=null)for(int j=0;j<proposedCards.length();j++){JSONObject c=proposedCards.optJSONObject(j);if(c==null)continue;CheckBox check=new CheckBox(this);check.setText(c.optString("question")+" · "+c.optString("category"));l.addView(check);l.addView(txt(c.optString("answer"),14,white));cardChecks.add(check);candidateCards.add(c);}
  new AlertDialog.Builder(this).setTitle("Review private profile pack").setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save checked",(d,w)->{int count=0;for(String key:fields.keySet())if(checks.get(key).isChecked()){String v=fields.get(key).getText().toString().trim();if(ProfilePack.ordinary(fieldDef(key))&&ProfilePack.safeText(v,key.equals("resumeText")?20000:3000))try{profile().put(key,v);count++;}catch(Exception ignored){}}
   JSONArray a=cards();for(int j=0;j<cardChecks.size();j++)if(cardChecks.get(j).isChecked()&&a.length()<100){JSONObject c=candidateCards.get(j);boolean duplicate=false;for(int k=0;k<a.length();k++){JSONObject old=a.optJSONObject(k);if(old!=null&&norm(old.optString("question")).equals(norm(c.optString("question")))&&old.optString("answer").equals(c.optString("answer"))){duplicate=true;break;}}if(!duplicate){a.put(c);count++;}}
   if(persist())notice("Saved "+count+" reviewed private items.");
  }).show();
 }
 private void answerCardsMenu(String exactQuestion){
  secureNow();pauseAuto();JSONArray a=cards();ArrayList<JSONObject> show=new ArrayList<>();ArrayList<Integer> indexes=new ArrayList<>();ArrayList<String> names=new ArrayList<>();
  for(int i=0;i<a.length();i++){JSONObject c=a.optJSONObject(i);if(c!=null){show.add(c);indexes.add(i);String aKey=canonicalQuestion(c.optString("question")),qKey=canonicalQuestion(exactQuestion);boolean match=!exactQuestion.isEmpty()&&(norm(c.optString("question")).equals(norm(exactQuestion))||!aKey.isEmpty()&&aKey.equals(qKey));names.add((match?"MATCH · ":"")+c.optString("category")+" · "+c.optString("question"));}}
  if(show.isEmpty()){notice("No reviewed answer cards yet. Import your private profile JSON.");return;}
  new AlertDialog.Builder(this).setTitle(exactQuestion.isEmpty()?"Reviewed answer cards":"Compare exact question: "+exactQuestion).setItems(names.toArray(new String[0]),(d,i)->{JSONObject c=show.get(i);String comparison=exactQuestion.isEmpty()?"":(norm(c.optString("question")).equals(norm(exactQuestion))?"Exact normalized question match.":(!canonicalQuestion(exactQuestion).isEmpty()&&canonicalQuestion(exactQuestion).equals(canonicalQuestion(c.optString("question")))?"Same canonical question category; review the wording.":"Different question: review carefully before use."))+"\n\n";
   new AlertDialog.Builder(this).setTitle(c.optString("question")).setMessage(comparison+c.optString("answer")+"\n\nReview this answer for the current application. Copy is manual; no automatic insertion or submission.").setNegativeButton("Close",null).setNeutralButton("Remove",(x,y)->{cards().remove(indexes.get(i));persist();notice("Answer card removed.");}).setPositiveButton("Copy reviewed answer",(x,y)->{ClipData clip=ClipData.newPlainText("Reviewed answer",c.optString("answer"));if(Build.VERSION.SDK_INT>=33){PersistableBundle extras=new PersistableBundle();extras.putBoolean("android.content.extra.IS_SENSITIVE",true);clip.getDescription().setExtras(extras);}((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(clip);notice("Reviewed answer copied. Paste it yourself if appropriate.");}).show();
  }).show();
 }
 private void compareCards(){
  secureNow();pauseAuto();scanMeta((r,page)->{JSONArray a=r.optJSONArray("fields");ArrayList<String> labels=new ArrayList<>();if(a!=null)for(int i=0;i<a.length();i++){JSONObject f=a.optJSONObject(i);if(f!=null&&!f.optString("label").isEmpty()&&!labels.contains(f.optString("label")))labels.add(f.optString("label"));}
   if(labels.isEmpty()){answerCardsMenu("");return;}new AlertDialog.Builder(this).setTitle("Compare a visible question").setItems(labels.toArray(new String[0]),(d,i)->answerCardsMenu(labels.get(i))).show();});
 }
 private void reviewResume(JSONObject p){secureNow();ScrollView sc=new ScrollView(this);LinearLayout l=column();l.setPadding(dp(16),dp(8),dp(16),dp(8));sc.addView(l);Map<String,EditText> fields=new LinkedHashMap<>();Map<String,CheckBox> checks=new LinkedHashMap<>();
  Iterator<String> it=p.keys();while(it.hasNext()){String key=it.next();CheckBox check=new CheckBox(this);check.setText(fieldDef(key).optString("title"));check.setChecked(false);l.addView(check);EditText e=new EditText(this);e.setText(p.optString(key));e.setTextSize(14);e.setMaxLines(key.equals("resumeText")?8:2);l.addView(e);checks.put(key,check);fields.put(key,e);}
  new AlertDialog.Builder(this).setTitle("Review extracted resume suggestions").setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save checked",(d,w)->{for(String k:fields.keySet())if(checks.get(k).isChecked())try{profile().put(k,fields.get(k).getText().toString());}catch(Exception ignored){}if(persist())notice("Reviewed resume information saved.");}).show();
 }
 private void browserMenu(){
  new AlertDialog.Builder(this).setTitle("Browser tools").setItems(new String[]{"Open current page in system browser","Copy a field label (no answer)","Local practice form","Manually learn field mapping","Bookmarks","Compare question with answer cards","Screenshot mode: "+(screenshotUrl.isEmpty()?"off":"on"),"GitHub data updates"},(d,i)->{
   if(i==0){String url=web.getUrl();if(!valid(url)||PRACTICE.equals(url)){notice("Open a real HTTPS job page first.");return;}try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){notice("No external browser available.");}}
   else if(i==1)copyLabel();else if(i==2)navigate(PRACTICE);else if(i==3)learn();else if(i==4)bookmarksMenu();else if(i==5)compareCards();else if(i==6)screenshotMode();else updatesMenu();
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
 private JSONArray bookmarks(){JSONArray a=data.optJSONArray("bookmarks");if(a==null){a=new JSONArray();try{data.put("bookmarks",a);}catch(Exception ignored){}}return a;}
 private boolean safeBookmark(String u){
  if(!valid(u)||u.length()>2000)return false;try{Uri uri=Uri.parse(u);String fragment=uri.getFragment();if(fragment!=null&&fragment.matches("(?is).*(token|session|auth|secret|credential|password|otp|ticket)[:=].*"))return false;for(String key:uri.getQueryParameterNames())if(key.matches("(?i).*(token|session|password|auth|secret|credential|otp|assertion|ticket).*")||key.equalsIgnoreCase("code")||key.equalsIgnoreCase("state"))return false;return true;}catch(Exception e){return false;}
 }
 private void openChoice(String u){new AlertDialog.Builder(this).setTitle("Open job link").setMessage(site(u)).setNegativeButton("Cancel",null).setNeutralButton("Current tab",(d,w)->navigate(u)).setPositiveButton("New tab",(d,w)->createTab(u)).show();}
 private void bookmarksMenu(){
  secureNow();ArrayList<String> names=new ArrayList<>();JSONArray a=bookmarks();names.add("Bookmark current page");names.add("Add a URL");
  for(int i=0;i<a.length();i++){JSONObject q=a.optJSONObject(i);if(q!=null)names.add(q.optString("title")+"\n"+site(q.optString("url")));}
  new AlertDialog.Builder(this).setTitle("Private bookmarks").setItems(names.toArray(new String[0]),(d,i)->{
   if(i==0)editBookmark(-1,web.getTitle(),web.getUrl());else if(i==1)editBookmark(-1,"","");else{int n=i-2;JSONObject q=a.optJSONObject(n);if(q==null)return;new AlertDialog.Builder(this).setTitle(q.optString("title")).setItems(new String[]{"Open in current tab","Open in new tab","Edit","Delete"},(x,y)->{if(y==0)navigate(q.optString("url"));else if(y==1)createTab(q.optString("url"));else if(y==2)editBookmark(n,q.optString("title"),q.optString("url"));else new AlertDialog.Builder(this).setTitle("Delete bookmark?").setNegativeButton("Cancel",null).setPositiveButton("Delete",(z,w)->{bookmarks().remove(n);persist();notice("Bookmark deleted.");}).show();}).show();}
  }).show();
 }
 private void editBookmark(int index,String title,String url){
  secureNow();LinearLayout l=column();l.setPadding(dp(16),dp(8),dp(16),dp(8));EditText t=new EditText(this),u=new EditText(this);t.setHint("Bookmark name");t.setText(title==null?"":title);u.setHint("HTTPS job URL");u.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);u.setText(url==null?"":url);l.addView(t);l.addView(u);
  new AlertDialog.Builder(this).setTitle(index<0?"Add bookmark":"Edit bookmark").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{String link=u.getText().toString().trim(),name=t.getText().toString().trim();if(!safeBookmark(link)||name.isEmpty()||name.length()>120){notice("Use a valid HTTPS job URL without session/auth tokens and a short name.");return;}try{JSONObject b=new JSONObject().put("title",name).put("url",link);if(index>=0)bookmarks().put(index,b);else if(bookmarks().length()<100)bookmarks().put(b);else{notice("Bookmark limit reached.");return;}persist();notice("Bookmark saved.");}catch(Exception e){notice("Bookmark not saved.");}}).show();
 }
 private String canonicalQuestion(String question){String q=norm(question),found="";for(int i=0;i<schema.length();i++){JSONObject f=schema.optJSONObject(i);JSONArray aliases=f.optJSONArray("aliases");if(aliases==null)continue;for(int j=0;j<aliases.length();j++)if(q.equals(aliases.optString(j))){if(!found.isEmpty()&&!found.equals(f.optString("key")))return "";found=f.optString("key");break;}}return found;}
 private void activateContent(ContentPack p){secureNow();pauseAuto();schema=p.schema;jobs=p.jobs;contentVersion=p.version;notice("Data version "+contentVersion+" active. Resume Auto for a trusted route.");}
 private void updatesMenu(){
  secureNow();new AlertDialog.Builder(this).setTitle("GitHub data updates · version "+contentVersion).setMessage("Download public question aliases and job bookmarks from this project's GitHub Pages. Validated by SHA-256 and permissions; no app code, personal data or credentials are downloaded or sent. Native features still require a signed APK upgrade.").setNegativeButton("Close",null).setNeutralButton("Rollback options",(d,w)->new AlertDialog.Builder(this).setItems(new String[]{"Restore previous checked data","Use built-in data only"},(x,i)->{try{activateContent(i==0?contentStore.rollback():contentStore.bundledOnly());}catch(Exception e){notice("Rollback unavailable; current data retained.");}}).show()).setPositiveButton("Check GitHub",(d,w)->{
   notice("Checking public GitHub data…");new Thread(()->{try{ContentPack p=contentStore.fetchCandidate();runOnUiThread(()->{if(p==null){notice("Already on the latest checked data version.");return;}new AlertDialog.Builder(this).setTitle("Data update "+p.version+" verified").setMessage("Apply "+p.schema.length()+" profile keys and "+p.jobs.length()+" public job links? Your encrypted profile, bookmarks and learned answers are untouched.").setNegativeButton("Cancel",null).setPositiveButton("Apply",(a,b)->{try{contentStore.activate(p);activateContent(p);}catch(Exception e){notice("Update rejected. Previous data retained.");}}).show();});}catch(Exception e){runOnUiThread(()->notice("Unable to verify GitHub data. Existing data retained."));}}).start();
  }).show();
 }
 private void jobsMenu(){secureNow();
  ArrayList<String> names=new ArrayList<>();names.add("Local practice form (fake data only)");names.add("My bookmarks");for(int i=0;i<jobs.length();i++){JSONObject j=jobs.optJSONObject(i);String label=j.optString("title")+"\n"+j.optString("employer");String deadline=j.optString("deadline");if(!deadline.isEmpty())try{label+=java.time.Instant.parse(deadline).isBefore(java.time.Instant.now())?" · deadline passed":" · closes "+java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a",Locale.US).withZone(java.time.ZoneId.of("America/New_York")).format(java.time.Instant.parse(deadline))+" ET";}catch(Exception ignored){}names.add(label);}
  new AlertDialog.Builder(this).setTitle("Job links · confirm current availability").setItems(names.toArray(new String[0]),(d,i)->{if(i==0)navigate(PRACTICE);else if(i==1)bookmarksMenu();else openChoice(jobs.optJSONObject(i-2).optString("url"));}).show();
 }
 @Override public void onBackPressed(){secureNow();cancelFill();if(web!=null&&web.canGoBack())web.goBack();else if(tabs.size()>1)closeTab(activeTab);else super.onBackPressed();}
 @Override protected void onPause(){super.onPause();activityVisible=false;stopAutoDocument();cancelFill();}
 @Override protected void onResume(){super.onResume();activityVisible=true;if(web!=null&&!loading&&!autoPaused&&trusted(web.getUrl()))handler.postDelayed(()->{if(!loading&&activityVisible&&!autoPaused&&trusted(web.getUrl()))startAuto(web.getUrl(),generation);},500);}
 @Override protected void onStop(){secureNow();super.onStop();}
 @Override protected void onDestroy(){secureNow();stopAutoDocument();cancelFill();if(uploadCallback!=null)uploadCallback.onReceiveValue(null);for(BrowserTab t:tabs){t.view.stopLoading();webHost.removeView(t.view);t.view.destroy();}tabs.clear();web=null;super.onDestroy();}
}
