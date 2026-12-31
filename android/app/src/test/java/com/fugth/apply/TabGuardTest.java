package com.fugth.apply;
import org.junit.Test;
import static org.junit.Assert.*;
public class TabGuardTest {
 @Test public void noStaleOperationsAcrossTabTransitions(){
  String url="https://example.invalid/application";
  assertTrue(TabGuard.current(false,3,3,url,url));
  assertFalse(TabGuard.current(false,3,4,url,url)); // same URL on different active tab
  assertFalse(TabGuard.current(false,3,3,url,url+"?next"));
  assertFalse(TabGuard.current(true,3,3,url,url)); // navigation in progress
  assertFalse(TabGuard.current(false,3,3,url,null)); // closed tab
 }
}
