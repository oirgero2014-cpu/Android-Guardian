package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class ShizukuConnectionModelTest {
    @Test public void onlyConnectedAndAuthorizedLooksActive(){
        for(ShizukuUsage.State state:ShizukuUsage.State.values())assertEquals(state==ShizukuUsage.State.AUTHORIZED,ShizukuConnectionModel.checked(state));
    }
    @Test public void controlRequestsDependOnRealState(){
        assertEquals(ShizukuConnectionModel.Action.PAUSE,ShizukuConnectionModel.action(ShizukuUsage.State.AUTHORIZED));
        assertEquals(ShizukuConnectionModel.Action.RESUME,ShizukuConnectionModel.action(ShizukuUsage.State.PAUSED));
        assertEquals(ShizukuConnectionModel.Action.OPEN_MANAGER,ShizukuConnectionModel.action(ShizukuUsage.State.OFFLINE));
        assertEquals(ShizukuConnectionModel.Action.AUTHORIZE,ShizukuConnectionModel.action(ShizukuUsage.State.NEEDS_PERMISSION));
        assertEquals(ShizukuConnectionModel.Action.NONE,ShizukuConnectionModel.action(ShizukuUsage.State.UNSUPPORTED));
    }
}
