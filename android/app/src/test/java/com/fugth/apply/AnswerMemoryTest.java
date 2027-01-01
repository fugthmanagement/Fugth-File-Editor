package com.fugth.apply;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class AnswerMemoryTest {
 private JSONObject e(String key,String value,String mode,String type)throws Exception{return new JSONObject().put("key",key).put("value",value).put("mode",mode).put("type",type);}
 private JSONObject f(String key,String label,String mode)throws Exception{return new JSONObject().put("key",key).put("memoryLabel",label).put("mode",mode);}
 @Test public void exactAndCanonicalAcrossApprovedSites()throws Exception{
  JSONObject known=e("firstName","Invented","safe","text"), custom=e("customQuestion","Calendar\nSpreadsheets","safe","textarea"), schedule=e("workType","Morning","review","select-one");
  JSONObject all=new JSONObject().put("https://a.invalid",new JSONObject().put("given name",known).put("question which office tools do you know",custom).put("preferred work schedule",schedule));
  String host="https://b.invalid";
  assertEquals("Invented",AnswerMemory.resolve(all,new JSONObject(),new JSONObject(),host,f("firstName","first name","safe")));
  assertEquals("Calendar\nSpreadsheets",AnswerMemory.resolve(all,new JSONObject(),new JSONObject(),host,f("customQuestion","question which office tools do you know","safe")));
  assertEquals("Morning",AnswerMemory.resolve(all,new JSONObject(),new JSONObject(),host,f("workType","preferred work schedule","review")));
  assertEquals("",AnswerMemory.resolve(all,new JSONObject(),new JSONObject(),host,f("workType","desired schedule","review")));
  assertEquals("",AnswerMemory.resolve(all,new JSONObject(),new JSONObject(),host,f("customQuestion","question which office tools do you know","review")));
  assertEquals("",AnswerMemory.resolve(all,new JSONObject(),new JSONObject(),AnswerMemory.PRACTICE,f("firstName","first name","safe")));
 }
 @Test public void conflictAndClearNeverGuess()throws Exception{
  JSONObject all=new JSONObject().put("https://a.invalid",new JSONObject().put("given name",e("firstName","One","safe","text"))).put("https://c.invalid",new JSONObject().put("first name",e("firstName","Two","safe","text")));
  JSONObject profile=new JSONObject().put("firstName","Profile");JSONObject field=f("firstName","first name","safe");
  assertEquals("",AnswerMemory.resolve(all,new JSONObject(),profile,"https://b.invalid",field));
  all.put("https://b.invalid",new JSONObject().put("first name",e("firstName","","safe","text").put("cleared",true)));
  assertEquals("",AnswerMemory.resolve(all,new JSONObject(),profile,"https://b.invalid",field));
  assertFalse(AnswerMemory.safeEntry("question your work password",e("customQuestion","Nope","safe","text")));
  assertFalse(AnswerMemory.safeEntry("question why this position",e("customQuestion","Nope","safe","textarea")));
  assertTrue(AnswerMemory.safeEntry("question why this position",e("customQuestion","Review me","review","textarea")));
  assertFalse(AnswerMemory.value("123-45-6789","customQuestion"));
 }
}
