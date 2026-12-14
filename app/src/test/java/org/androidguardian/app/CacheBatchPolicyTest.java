package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class CacheBatchPolicyTest {
    @Test public void protectsSystemAndGuardian(){
        assertTrue(CacheBatchPolicy.eligible("com.example.test",false));
        assertFalse(CacheBatchPolicy.eligible("com.example.test",true));
        assertFalse(CacheBatchPolicy.eligible("org.androidguardian.app.test0150",false));
        assertFalse(CacheBatchPolicy.eligible("moe.shizuku.privileged.api",false));
        assertFalse(CacheBatchPolicy.eligible("com.test; pm clear",false));
    }
    @Test public void requiresCacheOnlySupportAndNeverBuildsDataReset(){
        assertFalse(CacheBatchPolicy.supportsCacheOnly("clear PACKAGE"));
        assertFalse(CacheBatchPolicy.supportsCacheOnly(null));
        assertTrue(CacheBatchPolicy.supportsCacheOnly("clear [--user USER_ID] [--cache-only] PACKAGE"));
        assertArrayEquals(new String[]{"/system/bin/pm","clear","--cache-only","--user","0","com.example.test"},CacheBatchPolicy.command("com.example.test"));
    }
}
