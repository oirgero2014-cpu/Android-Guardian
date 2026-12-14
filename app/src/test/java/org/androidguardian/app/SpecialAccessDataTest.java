package org.androidguardian.app;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class SpecialAccessDataTest {
    private static final String A="com.example/com.example.Reader", B="com.example2/com.example2.Admin";
    @Test public void missingDataNotRevocation(){
        assertEquals(SpecialAccessData.State.UNKNOWN,SpecialAccessData.state(null,A));
        assertEquals(SpecialAccessData.State.ABSENT,SpecialAccessData.state(Collections.emptySet(),A));
        assertEquals(SpecialAccessData.State.PRESENT,SpecialAccessData.state(Collections.singleton(A),A));
        assertFalse(SpecialAccessData.present(null,A));
    }
    @Test public void preservesSelectedOnUnknownOrRemoval(){
        assertEquals(Collections.singleton(A),SpecialAccessData.inventory(null,Collections.singleton(A)));
        assertEquals(new TreeSet<>(Arrays.asList(A,B)),SpecialAccessData.inventory(Collections.singleton(B),Collections.singleton(A)));
    }
    @Test public void categoriesDeduplicateIndependently(){
        PermissionWatch notifications=new PermissionWatch(),admins=new PermissionWatch();
        Set<String> selected=Collections.singleton(A);
        assertTrue(notifications.accept(selected,selected).missing.isEmpty());
        assertFalse(notifications.accept(selected,null).known);
        assertEquals(selected,notifications.accept(selected,Collections.emptySet()).newlyMissing);
        assertTrue(notifications.accept(selected,Collections.emptySet()).newlyMissing.isEmpty());
        assertEquals(selected,admins.accept(selected,Collections.emptySet()).newlyMissing);
        assertEquals(selected,notifications.accept(selected,selected).restored);
        assertNotEquals(SpecialAccessType.NOTIFICATION.notificationId,SpecialAccessType.ADMIN.notificationId);
    }
}
