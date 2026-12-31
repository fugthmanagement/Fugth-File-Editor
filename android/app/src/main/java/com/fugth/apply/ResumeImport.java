package com.fugth.apply;
import android.content.Context;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.util.Xml;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;
import java.util.zip.*;
import org.xmlpull.v1.XmlPullParser;
import org.json.JSONObject;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

final class ResumeImport {
 private static final int MAX=12*1024*1024;
 static String filename(Context c,Uri u){try(Cursor q=c.getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(q!=null&&q.moveToFirst())return q.getString(0);}catch(Exception e){}return "resume.txt";}
 static byte[] limited(InputStream in,int cap)throws Exception{ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(b.size()+n>cap)throw new IOException("File too large");b.write(buf,0,n);}return b.toByteArray();}
 static String text(Context c,Uri uri)throws Exception{
  String name=filename(c,uri).toLowerCase(java.util.Locale.ROOT);byte[] bytes;try(InputStream in=c.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException();bytes=limited(in,MAX);}
  if(name.endsWith(".pdf")){PDFBoxResourceLoader.init(c);try(PDDocument doc=PDDocument.load(bytes)){if(doc.getNumberOfPages()>80)throw new IOException("Too many pages");return cap(new PDFTextStripper().getText(doc));}}
  if(name.endsWith(".docx")){try(ZipInputStream z=new ZipInputStream(new ByteArrayInputStream(bytes))){ZipEntry e;int entries=0;while((e=z.getNextEntry())!=null){if(++entries>1500)throw new IOException();if(e.getName().equals("word/document.xml")){byte[] xml=limited(z,4*1024*1024);XmlPullParser p=Xml.newPullParser();p.setFeature("http://xmlpull.org/v1/doc/features.html#process-docdecl",false);p.setInput(new ByteArrayInputStream(xml),"UTF-8");StringBuilder s=new StringBuilder();for(int ev=p.getEventType();ev!=XmlPullParser.END_DOCUMENT;ev=p.next()){if(ev==XmlPullParser.TEXT)s.append(p.getText());if(ev==XmlPullParser.END_TAG&&"p".equals(p.getName()))s.append('\n');if(s.length()>100000)break;}return cap(s.toString());}}}throw new IOException("No DOCX document text");}
  if(name.endsWith(".txt")||name.endsWith(".md")||name.endsWith(".csv"))return cap(new String(bytes,StandardCharsets.UTF_8));throw new IOException("Unsupported file");
 }
 static String cap(String s){return s.substring(0,Math.min(s.length(),100000));}
 private static void match(JSONObject o,String key,String s,String re)throws Exception{Matcher m=Pattern.compile(re,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(s);if(m.find())o.put(key,m.group());}
 static JSONObject suggestions(String t)throws Exception{
  JSONObject r=new JSONObject();String[] lines=t.split("\\r?\\n");
  for(String l:lines){l=l.trim();if(l.isEmpty())continue;if(l.matches("[\\p{L}][\\p{L}'’\\-]+(?: +[\\p{L}][\\p{L}'’\\-]+){1,3}")&&!l.toLowerCase().matches(".*\\b(resume|curriculum|vitae|professional|summary|experience)\\b.*")){String[] p=l.split("\\s+");r.put("fullName",l);r.put("firstName",p[0]);r.put("lastName",p[p.length-1]);if(p.length>2)r.put("middleName",String.join(" ",java.util.Arrays.copyOfRange(p,1,p.length-1)));}break;}
  match(r,"email",t,"\\b[A-Z0-9._%+\\-]+@[A-Z0-9.\\-]+\\.[A-Z]{2,}\\b");match(r,"phone",t,"(?:\\+1[ .-]?)?(?:\\(\\d{3}\\)|\\b\\d{3})[ .-]?\\d{3}[ .-]?\\d{4}\\b");match(r,"linkedin",t,"https?://(?:www\\.)?linkedin\\.com/in/[\\w-]+");
  String[][] keys={{"street","address","street address","mailing address"},{"city","city"},{"state","state"},{"zip","zip","zip code","postal code"},{"school","college","university","school","school name"},{"degree","degree","degree type"},{"major","major","field of study"},{"employer","current employer","most recent employer","employer"},{"jobTitle","current job title","most recent job title","job title"},{"skills","skills","technical skills"},{"certifications","certifications"},{"languages","languages","languages spoken"}};
  for(String line:lines){int colon=line.indexOf(':');if(colon<1||colon>60)continue;String label=line.substring(0,colon).trim().toLowerCase(java.util.Locale.ROOT),value=line.substring(colon+1).trim();if(value.isEmpty()||value.length()>500)continue;for(String[] row:keys)for(int i=1;i<row.length;i++)if(!r.has(row[0])&&row[i].equals(label))r.put(row[0],value);}
  Pattern loc=Pattern.compile("^([A-Za-z][A-Za-z .'-]+),\\s*([A-Z]{2})\\s+(\\d{5}(?:-\\d{4})?)$");
  for(String l:lines){Matcher m=loc.matcher(l.trim());if(m.matches()){if(!r.has("city"))r.put("city",m.group(1));if(!r.has("state"))r.put("state",m.group(2));if(!r.has("zip"))r.put("zip",m.group(3));break;}}
  r.put("resumeText",t.substring(0,Math.min(t.length(),20000)));return r;
 }
}
