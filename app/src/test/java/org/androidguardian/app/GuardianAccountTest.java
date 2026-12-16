package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class GuardianAccountTest {
    @Test public void googleAccountOnly(){
        assertTrue(GuardianAccount.valid("com.google","example@gmail.com"));
        assertFalse(GuardianAccount.valid("other","example@gmail.com"));
        assertFalse(GuardianAccount.valid(null,"example@gmail.com"));
        assertFalse(GuardianAccount.valid("com.google",null));
        assertFalse(GuardianAccount.valid("com.google","  "));
    }
}