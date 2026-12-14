package org.androidguardian.app;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianDuplicateScanTest {
 private GuardianDuplicateScan.Fingerprint fp(String value)throws IOException{
   return GuardianDuplicateScan.fingerprint(new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8)),100);
 }
 @Test public void identicalBytesHaveSameKey()throws IOException{
   assertEquals(fp("same").key(),fp("same").key());
   assertNotEquals(fp("same").key(),fp("sAme").key());
   assertEquals("3:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",fp("abc").key());
 }
 @Test(expected=IOException.class) public void excessiveFilesAreRejected()throws IOException{
   GuardianDuplicateScan.fingerprint(new ByteArrayInputStream(new byte[4]),3);
 }
 @Test public void onlyRepeatedGroupsAppear(){
   Map<String,List<String>> m=new LinkedHashMap<>();
   m.put("a",Arrays.asList("one","two"));m.put("b",Collections.singletonList("three"));
   assertEquals(Collections.singletonList(Arrays.asList("one","two")),GuardianDuplicateScan.duplicates(m));
 }
}
