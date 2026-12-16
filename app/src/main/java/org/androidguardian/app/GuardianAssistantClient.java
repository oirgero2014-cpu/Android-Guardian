package org.androidguardian.app;

import org.json.JSONArray;
import org.json.JSONObject;
import javax.net.ssl.HttpsURLConnection;
import java.net.URL;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Secure transport for an operator-owned HTTPS proxy. No OpenAI API key is embedded. */
final class GuardianAssistantClient {
    static String ask(String endpoint,String protocol,String model,String sessionToken,JSONArray history) throws Exception {
        if(GuardianAssistantPolicy.validateEndpoint(endpoint)==null)throw new IOException("Endereço inválido");
        if(history.length()==0||history.length()>GuardianAssistantPolicy.MAX_HISTORY)throw new IOException("Histórico fora do limite");
        HttpsURLConnection conn=(HttpsURLConnection)new URL(endpoint).openConnection();
        conn.setConnectTimeout(12000);conn.setReadTimeout(45000);conn.setInstanceFollowRedirects(false);
        conn.setRequestMethod("POST");conn.setDoOutput(true);conn.setRequestProperty("Content-Type","application/json; charset=utf-8");
        conn.setRequestProperty("Accept","application/json");
        if(sessionToken!=null&&!sessionToken.isEmpty())conn.setRequestProperty("Authorization","Bearer "+sessionToken);
        JSONObject payload=new JSONObject();
        if("chat".equals(protocol)){
            JSONArray messages=new JSONArray().put(new JSONObject().put("role","system").put("content",GuardianAssistantPolicy.INSTRUCTIONS));
            for(int i=0;i<history.length();i++)messages.put(history.getJSONObject(i));
            payload.put("messages",messages).put("model",model);
        }else if("responses".equals(protocol)){
            payload.put("instructions",GuardianAssistantPolicy.INSTRUCTIONS).put("input",history).put("model",model).put("store",false);
        }else{
            payload.put("messages",history).put("instructions",GuardianAssistantPolicy.INSTRUCTIONS);
        }
        try{
            byte[] body=payload.toString().getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(body.length);
            try(OutputStream out=conn.getOutputStream()){out.write(body);}
            int status=conn.getResponseCode();
            if(status!=200)throw new IOException("Servidor respondeu "+status);
            try(InputStream in=conn.getInputStream();ByteArrayOutputStream buf=new ByteArrayOutputStream()){
                byte[] chunk=new byte[4096];int n;
                while((n=in.read(chunk))!=-1){if(buf.size()+n>65536)throw new IOException("Resposta muito grande");buf.write(chunk,0,n);}
                JSONObject r=new JSONObject(buf.toString("UTF-8"));String answer;
                if("chat".equals(protocol))answer=r.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
                else if("responses".equals(protocol)){
                    StringBuilder text=new StringBuilder();JSONArray output=r.getJSONArray("output");
                    for(int i=0;i<output.length();i++){
                        JSONObject item=output.getJSONObject(i);JSONArray parts=item.optJSONArray("content");if(parts==null)continue;
                        for(int j=0;j<parts.length();j++){JSONObject part=parts.getJSONObject(j);if("output_text".equals(part.optString("type")))text.append(part.optString("text"));}
                    }
                    answer=text.toString();
                }else answer=r.getString("answer");
                if(answer.trim().isEmpty())throw new IOException("Resposta vazia");
                return answer.length()>6000?answer.substring(0,6000)+"…":answer;
            }
        }finally{conn.disconnect();}
    }
    private GuardianAssistantClient(){}
}
