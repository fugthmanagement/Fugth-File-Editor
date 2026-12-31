package com.fugth.apply;
final class TabGuard {
 static boolean current(boolean loading,int capturedGeneration,int currentGeneration,String capturedUrl,String currentUrl){
  return !loading&&capturedGeneration==currentGeneration&&capturedUrl!=null&&capturedUrl.equals(currentUrl);
 }
}
