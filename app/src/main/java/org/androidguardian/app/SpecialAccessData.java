package org.androidguardian.app;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import java.util.*;

/** Read configuration only. No notification contents, admin APIs that change state, or privilege escalation. */
final class SpecialAccessData {
    static final String NOTIFICATION_SETTING="enabled_notification_listeners";
    static Set<String> read(Context context,SpecialAccessType type){
        try{
            if(type==SpecialAccessType.NOTIFICATION){
                return ServiceComponents.parseSetting(Settings.Secure.getString(context.getContentResolver(),NOTIFICATION_SETTING));
            }
            DevicePolicyManager policy=context.getSystemService(DevicePolicyManager.class);
            if(policy==null)return null;
            List<ComponentName> admins=policy.getActiveAdmins();
            Set<String> result=new LinkedHashSet<>();
            // The API documents null for no active administrators; a failed read is separate.
            if(admins!=null)for(ComponentName item:admins){
                String normalized=item==null?null:ServiceComponents.normalize(item.flattenToString());
                if(normalized==null)return null;
                result.add(normalized);
            }
            return result;
        }catch(RuntimeException e){return null;}
    }
    static Set<String> selected(Context context,SpecialAccessType type){
        Set<String> result=new LinkedHashSet<>();
        for(String value:context.getSharedPreferences("guardian_special_access",Context.MODE_PRIVATE).getStringSet(type.key,Collections.emptySet())){
            String component=ServiceComponents.normalize(value);if(component!=null)result.add(component);
        }
        return result;
    }
    static boolean change(Context context,SpecialAccessType type,String component,boolean checked){
        String key=ServiceComponents.normalize(component);if(key==null)return false;
        // Never add a stale, unknown or currently absent component to the watch.
        if(checked&&!present(read(context,type),key))return false;
        Set<String> values=selected(context,type);
        if(checked)values.add(key);else values.remove(key);
        return context.getSharedPreferences("guardian_special_access",Context.MODE_PRIVATE).edit().putStringSet(type.key,values).commit();
    }
    static boolean present(Set<String> configured,String component){return configured!=null&&configured.contains(component);}
    static Set<String> inventory(Set<String> configured,Set<String> selected){
        Set<String> result=new TreeSet<>();
        if(configured!=null)result.addAll(configured);if(selected!=null)result.addAll(selected);
        return result;
    }
    enum State { PRESENT, ABSENT, UNKNOWN }
    static State state(Set<String> configured,String component){
        return configured==null?State.UNKNOWN:present(configured,component)?State.PRESENT:State.ABSENT;
    }
    private SpecialAccessData(){}
}
