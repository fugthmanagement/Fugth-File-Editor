package com.fugth.apply;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;
import java.nio.charset.StandardCharsets;
public class PortableBackupTest {
 @Test public void encryptRoundTripAndRejectTampering() throws Exception {
  JSONObject src=new JSONObject().put("profile",new JSONObject().put("firstName","Invented Example"));
  char[] pass="synthetic-passphrase-for-test".toCharArray();
  byte[] encrypted=PortableBackup.seal(src,pass);
  assertFalse(new String(encrypted,StandardCharsets.UTF_8).contains("Invented Example"));
  assertEquals("Invented Example",PortableBackup.open(encrypted,pass).getJSONObject("profile").getString("firstName"));
  assertFalse(java.util.Arrays.equals(encrypted,PortableBackup.seal(src,pass)));
  try{PortableBackup.open(encrypted,"wrong-test-passphrase".toCharArray());fail("wrong password accepted");}catch(Exception expected){}
  encrypted[encrypted.length-1]^=1;
  try{PortableBackup.open(encrypted,pass);fail("tampering accepted");}catch(Exception expected){}
 }
}
