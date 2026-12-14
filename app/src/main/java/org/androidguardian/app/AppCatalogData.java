package org.androidguardian.app;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import java.util.*;

/** Local snapshot joining packages with the accessibility services actually reported by Android. */
final class AppCatalogData {
    static final class Service {
        final String component, label;
        final AccessibilityAuthorizationModel.State state;
        Service(String component, String label, AccessibilityAuthorizationModel.State state) {
            this.component=component; this.label=label; this.state=state;
        }
    }
    static final class App {
        final AppInventory.Entry entry;
        final List<Service> services=new ArrayList<>();
        App(AppInventory.Entry entry) { this.entry=entry; }
        boolean hasServices() { return !services.isEmpty(); }
        String searchName() {
            StringBuilder s=new StringBuilder(entry.name);
            for(Service service:services) s.append(' ').append(service.label).append(' ').append(service.component);
            return s.toString();
        }
        boolean hasEnabled() {
            for(Service service:services) if(service.state==AccessibilityAuthorizationModel.State.ENABLED)return true;
            return false;
        }
    }
    final List<App> apps;
    final boolean inventoryKnown, accessibilityKnown;
    AppCatalogData(List<App> apps, boolean inventoryKnown, boolean accessibilityKnown) {
        this.apps=apps;this.inventoryKnown=inventoryKnown;this.accessibilityKnown=accessibilityKnown;
    }
    static AppCatalogData read(Context context, boolean accessibility) {
        PackageManager pm=context.getPackageManager();
        Map<String,App> apps=new LinkedHashMap<>();
        boolean inventoryKnown=true;
        try{
            for(AppInventory.Entry entry:AppInventory.read(pm))apps.put(entry.pkg,new App(entry));
        }catch(RuntimeException e){inventoryKnown=false;}
        boolean accessibilityKnown=false;
        if(accessibility){
            AccessibilityManager manager=context.getSystemService(AccessibilityManager.class);
            Map<String,AccessibilityServiceInfo> services=new LinkedHashMap<>();
            Set<String> reported=new LinkedHashSet<>();
            if(manager!=null){
                try{
                    for(AccessibilityServiceInfo info:manager.getInstalledAccessibilityServiceList())addService(services,info);
                    accessibilityKnown=true;
                }catch(RuntimeException ignored){}
                try{
                    for(AccessibilityServiceInfo info:manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
                        String key=addService(services,info);
                        if(key!=null)reported.add(key);
                    }
                }catch(RuntimeException ignored){}
            }
            Set<String> configured=null;
            try{configured=ServiceComponents.parseSetting(Settings.Secure.getString(context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES));}catch(RuntimeException ignored){}
            for(Map.Entry<String,AccessibilityServiceInfo> value:services.entrySet()){
                try{
                    AccessibilityServiceInfo info=value.getValue();
                    ServiceInfo si=info.getResolveInfo().serviceInfo;
                    String pkg=si.packageName;
                    App app=apps.get(pkg);
                    if(app==null){
                        ApplicationInfo ai=si.applicationInfo;
                        String label=pkg;
                        try{if(ai!=null)label=ai.loadLabel(pm).toString();}catch(RuntimeException ignored){}
                        app=new App(new AppInventory.Entry(label,pkg,ai!=null && (ai.flags&ApplicationInfo.FLAG_SYSTEM)!=0));
                        apps.put(pkg,app);
                    }
                    String title=si.name;
                    try{title=info.getResolveInfo().loadLabel(pm).toString();}catch(RuntimeException ignored){}
                    app.services.add(new Service(value.getKey(),title,AccessibilityAuthorizationModel.state(value.getKey(),configured,reported)));
                }catch(RuntimeException ignored){}
            }
        }
        List<App> sorted=new ArrayList<>(apps.values());
        sorted.sort(Comparator.comparing((App a)->a.entry.name.toLowerCase(Locale.ROOT)).thenComparing(a->a.entry.pkg));
        for(App app:sorted)app.services.sort(Comparator.comparing(s->s.component));
        return new AppCatalogData(sorted,inventoryKnown,accessibilityKnown);
    }
    private static String addService(Map<String,AccessibilityServiceInfo> services, AccessibilityServiceInfo info) {
        if(info==null || info.getResolveInfo()==null || info.getResolveInfo().serviceInfo==null)return null;
        ServiceInfo si=info.getResolveInfo().serviceInfo;
        String key=ServiceComponents.normalize(si.packageName+"/"+si.name);
        if(key!=null)services.put(key,info);
        return key;
    }
}
