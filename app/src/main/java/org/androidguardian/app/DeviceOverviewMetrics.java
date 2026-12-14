package org.androidguardian.app;

/** Pure conversions; invalid/missing readings remain unknown instead of looking healthy. */
final class DeviceOverviewMetrics {
    private DeviceOverviewMetrics() {}
    static Integer usedPercent(long total,long available){
        if(total<=0 || available<0 || available>total)return null;
        return (int)Math.round(100.0*(total-available)/total);
    }
    static Double temperature(int tenths){
        return tenths==Integer.MIN_VALUE || tenths < -1000 || tenths > 1500 ? null : tenths/10.0;
    }
    static String soc(String manufacturer,String model){
        String maker=known(manufacturer), name=known(model);
        if(maker.isEmpty())return name;
        if(name.isEmpty() || name.toLowerCase(java.util.Locale.ROOT).startsWith(maker.toLowerCase(java.util.Locale.ROOT)))return name.isEmpty()?maker:name;
        return maker+" "+name;
    }
    private static String known(String value){
        return value==null||value.trim().isEmpty()||"unknown".equalsIgnoreCase(value.trim())?"":value.trim();
    }
}
