package org.androidguardian.app;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extract only positive session IDs of explicitly selected, actively playing media UIDs. */
final class AutoCarMediaSessionSelector {
    static final int MAX_SESSIONS=4;
    private static final Pattern PLAYER=Pattern.compile("^(?:\\(not logged\\)\\s*)?(?:AudioPlaybackConfiguration\\s+)?piid:\\d+\\s+.*");
    private static final Pattern UID=Pattern.compile("\\bu/pid:(\\d+)/\\d+\\b");
    private static final Pattern SESSION=Pattern.compile("\\bsessionId:(\\d+)\\b");
    private static final Pattern MEDIA=Pattern.compile("\\busage=USAGE_MEDIA\\b");
    private static final Pattern STARTED=Pattern.compile("\\bstate:started\\b");
    private static final Pattern MUTED=Pattern.compile("\\bmutedState:\\s*(?!none\\b|0\\b)\\S+", Pattern.CASE_INSENSITIVE);
    private final int[] uids;
    private final LinkedHashSet<Integer> sessions=new LinkedHashSet<>();
    AutoCarMediaSessionSelector(int[] uids){this.uids=uids.clone();}
    void accept(String raw){
        if(raw==null||raw.length()>8192||sessions.size()>=MAX_SESSIONS)return;
        String line=raw.trim();
        if(!PLAYER.matcher(line).matches()||!STARTED.matcher(line).find()||!MEDIA.matcher(line).find()||MUTED.matcher(line).find())return;
        Matcher u=UID.matcher(line),id=SESSION.matcher(line);
        if(!u.find()||!id.find())return;
        try{
            int uid=Integer.parseInt(u.group(1)),session=Integer.parseInt(id.group(1));
            if(session<=0||uid<=0)return;
            for(int allowed:uids)if(allowed==uid){sessions.add(session);break;}
        }catch(NumberFormatException ignored){}
    }
    String result(){
        StringBuilder out=new StringBuilder();
        for(int session:sessions){if(out.length()>0)out.append(',');out.append(session);}
        return out.toString();
    }
    /** Null means no change. An empty array is a real loss of the previous target. */
    static final class Changes {
        private int[] previous;
        int[] update(String value) {
            int[] next = decode(value);
            Arrays.sort(next);
            if (Arrays.equals(previous, next)) return null;
            previous = next;
            return next.clone();
        }
    }
    static int[] decode(String value){
        if(value==null||value.isEmpty()||value.length()>48)return new int[0];
        String[] parts=value.split(",",-1);
        if(parts.length>MAX_SESSIONS)return new int[0];
        LinkedHashSet<Integer> unique=new LinkedHashSet<>();
        try{for(String p:parts){int session=Integer.parseInt(p);if(session<=0)return new int[0];unique.add(session);}}
        catch(NumberFormatException e){return new int[0];}
        int[] result=new int[unique.size()];int i=0;for(int session:unique)result[i++]=session;
        return result;
    }
}
