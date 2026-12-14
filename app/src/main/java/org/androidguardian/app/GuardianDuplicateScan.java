package org.androidguardian.app;

import java.io.*;
import java.security.*;
import java.util.*;

/** Byte-identical file detection; never writes or deletes data. */
final class GuardianDuplicateScan {
    static final long MAX_BYTES_PER_FILE=128L*1024*1024;
    static final long MAX_TOTAL_BYTES=512L*1024*1024;
    static final int MAX_FILES=80;
    static final class Fingerprint {
        final String sha256;final long size;
        Fingerprint(String sha256,long size){this.sha256=sha256;this.size=size;}
        String key(){return size+":"+sha256;}
    }
    static Fingerprint fingerprint(InputStream in,long limit) throws IOException {
        if(in==null)throw new IOException("File unavailable");
        try{
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            byte[] buffer=new byte[65536];long size=0;
            for(int n;(n=in.read(buffer))!=-1;){
                if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                if(n==0)continue;
                size+=n;if(size>limit)throw new IOException("Limit exceeded");
                digest.update(buffer,0,n);
            }
            StringBuilder hex=new StringBuilder();
            for(byte b:digest.digest()){int value=b&255;hex.append(Character.forDigit(value>>>4,16)).append(Character.forDigit(value&15,16));}
            return new Fingerprint(hex.toString(),size);
        }catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    static <T> List<List<T>> duplicates(Map<String,List<T>> grouped){
        List<List<T>> result=new ArrayList<>();
        for(List<T> group:grouped.values())if(group.size()>1)result.add(new ArrayList<>(group));
        return result;
    }
    private GuardianDuplicateScan(){}
}
