package com.fugth.apply;
import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.JSONObject;

final class Vault {
 private static final String ALIAS="fugth_apply_vault_v1";
 private final AtomicFile file;
 Vault(Context ctx){file=new AtomicFile(new File(ctx.getNoBackupFilesDir(),"profile.enc"));}
 private javax.crypto.SecretKey key() throws Exception {
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias(ALIAS)){
   KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
   gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());gen.generateKey();
  }
  return (javax.crypto.SecretKey)ks.getKey(ALIAS,null);
 }
 JSONObject read() throws Exception {
  if(!file.getBaseFile().exists())return new JSONObject();
  byte[] sealed=file.readFully();if(sealed.length<29||sealed[0]!=1)throw new IOException("Invalid vault");
  byte[] iv=java.util.Arrays.copyOfRange(sealed,1,13);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,iv));
  return new JSONObject(new String(c.doFinal(sealed,13,sealed.length-13),StandardCharsets.UTF_8));
 }
 void save(JSONObject data) throws Exception {
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());byte[] iv=c.getIV(), sealed=c.doFinal(data.toString().getBytes(StandardCharsets.UTF_8));
  if(iv.length!=12)throw new IOException("Unexpected IV");
  FileOutputStream out=null;try{out=file.startWrite();out.write(1);out.write(iv);out.write(sealed);file.finishWrite(out);}catch(Exception e){if(out!=null)file.failWrite(out);throw e;}
 }
 void clear() throws Exception {file.delete();KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);ks.deleteEntry(ALIAS);}
}
