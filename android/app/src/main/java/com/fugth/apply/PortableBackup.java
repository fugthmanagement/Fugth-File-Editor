package com.fugth.apply;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONObject;

final class PortableBackup {
 private static final byte[] MAGIC="FUGTH-AUTO1".getBytes(StandardCharsets.US_ASCII);
 private static final int MAX=16*1024*1024;
 private static SecretKeySpec key(char[] pass,byte[] salt)throws Exception{
  if(pass==null||pass.length<12)throw new IllegalArgumentException("Passphrase too short");
  PBEKeySpec spec=new PBEKeySpec(pass,salt,300000,256);
  try{return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),"AES");}finally{spec.clearPassword();}
 }
 static byte[] seal(JSONObject obj,char[] pass)throws Exception{
  byte[] plain=obj.toString().getBytes(StandardCharsets.UTF_8);if(plain.length>MAX)throw new IllegalArgumentException("Backup too large");
  byte[] salt=new byte[16],iv=new byte[12];SecureRandom r=new SecureRandom();r.nextBytes(salt);r.nextBytes(iv);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(pass,salt),new GCMParameterSpec(128,iv));c.updateAAD(MAGIC);byte[] sealed=c.doFinal(plain);
  byte[] out=new byte[MAGIC.length+28+sealed.length];System.arraycopy(MAGIC,0,out,0,MAGIC.length);System.arraycopy(salt,0,out,MAGIC.length,16);System.arraycopy(iv,0,out,MAGIC.length+16,12);System.arraycopy(sealed,0,out,MAGIC.length+28,sealed.length);Arrays.fill(plain,(byte)0);return out;
 }
 static JSONObject open(byte[] blob,char[] pass)throws Exception{
  if(blob.length<MAGIC.length+44||blob.length>MAX+128||!Arrays.equals(MAGIC,Arrays.copyOfRange(blob,0,MAGIC.length)))throw new IllegalArgumentException("Invalid backup");
  byte[] salt=Arrays.copyOfRange(blob,MAGIC.length,MAGIC.length+16),iv=Arrays.copyOfRange(blob,MAGIC.length+16,MAGIC.length+28);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(pass,salt),new GCMParameterSpec(128,iv));c.updateAAD(MAGIC);byte[] plain=c.doFinal(blob,MAGIC.length+28,blob.length-MAGIC.length-28);
  try{return new JSONObject(new String(plain,StandardCharsets.UTF_8));}finally{Arrays.fill(plain,(byte)0);}
 }
}
