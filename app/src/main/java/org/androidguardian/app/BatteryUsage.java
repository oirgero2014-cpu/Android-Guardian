package org.androidguardian.app;

import java.util.*;
import java.util.regex.*;

/** Parse the state-specific estimates, not the (possibly corrupt) UID totals.
 * Only CPU is ranked: some OEMs return physically impossible Wi-Fi estimates.
 * Percentages are shares of the CPU estimate among the displayed user apps.
 */
final class BatteryUsage {
    private static final Pattern UID = Pattern.compile("^UID (u(\\d+)a(\\d+)):\\s.*");
    private static final Pattern CPU = Pattern.compile("(?:^|\\s)cpu=([0-9.eE+\\-]+)(?=\\s|$)");
    private static final Pattern WIFI = Pattern.compile("(?:^|\\s)wifi[=:]\\s*([0-9.eE+\\-]+)(?=\\s|$)");
    private static final Pattern CAPACITY = Pattern.compile("Capacity:\\s*([0-9.eE+\\-]+),");
    final Map<Integer,Double> cpu = new HashMap<>();
    boolean available, wifiInvalid;
    static BatteryUsage parse(String text, int user) {
        BatteryUsage result = new BatteryUsage();
        if (text == null) return result;
        boolean section = false, hasUid = false;
        int uid = -1;
        double capacity = Double.NaN;
        for (String raw : text.split("\\r?\\n")) {
            String line = raw.trim();
            if (line.startsWith("Estimated power use (mAh)")) { section = true; continue; }
            if (!section) continue;
            if (line.isEmpty()) break;
            Matcher c = CAPACITY.matcher(line);
            if (c.find()) capacity = number(c.group(1));
            Matcher w = WIFI.matcher(line);
            if (w.find()) {
                double value = number(w.group(1));
                if (!Double.isFinite(value) || value < 0 || value > 100000 || (capacity > 0 && value > 10 * capacity)) result.wifiInvalid = true;
            }
            if (line.startsWith("UID ")) {
                uid = -1;
                Matcher m = UID.matcher(line);
                if (m.matches()) {
                    try {
                        int u = Integer.parseInt(m.group(2)), app = Integer.parseInt(m.group(3));
                        if (u == user && app < 90000) { uid = u * 100000 + 10000 + app; hasUid=true; }
                    } catch (NumberFormatException ignored) {}
                }
                continue;
            }
            if (uid < 0 || !(line.startsWith("(on battery, screen on)") || line.startsWith("(on battery, screen off/doze)"))) continue;
            Matcher cpu = CPU.matcher(line);
            if (cpu.find()) {
                double value = number(cpu.group(1));
                if (Double.isFinite(value) && value >= 0 && value <= 100000 && !(capacity > 0 && value > capacity * 10))
                    result.cpu.merge(uid, value, Double::sum);
                else result.cpu.put(uid, Double.NaN);
            }
        }
        result.available = hasUid && result.cpu.values().stream().anyMatch(v -> Double.isFinite(v) && v > 0);
        return result;
    }
    String encode() {
        StringBuilder s=new StringBuilder("CPU1 ").append(available).append(' ').append(wifiInvalid).append('\n');
        for(Map.Entry<Integer,Double> e:cpu.entrySet())s.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
        return s.toString();
    }
    static BatteryUsage decode(String text) {
        BatteryUsage result=new BatteryUsage();
        if(text==null || !text.startsWith("CPU1 "))return result;
        String[] lines=text.split("\\r?\\n");
        String[] head=lines[0].split(" ");
        if(head.length!=3)return result;
        result.wifiInvalid=Boolean.parseBoolean(head[2]);
        try {
            for(int i=1;i<lines.length;i++){
                String[] fields=lines[i].split(" ");
                if(fields.length!=2)return new BatteryUsage();
                int uid=Integer.parseInt(fields[0]);double v=Double.parseDouble(fields[1]);
                if(uid>=10000 && uid<100000 && Double.isFinite(v) && v>=0)result.cpu.put(uid,v);
            }
        }catch(NumberFormatException e){return new BatteryUsage();}
        result.available=Boolean.parseBoolean(head[1]) && !result.cpu.isEmpty();
        return result;
    }
    static double number(String s) {
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return Double.NaN; }
    }
    static Double share(Double value, double total) {
        return value != null && Double.isFinite(value) && value >= 0 && total > 0 ? value * 100 / total : null;
    }
}
