package org.androidguardian.app;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/** Read the Android system's own recent exit history for Guardian only. */
final class GuardianExitReport {
    static String read(Context context) {
        ActivityManager manager=context.getSystemService(ActivityManager.class);
        if(manager==null)return "Histórico de encerramento indisponível.";
        try{
            List<ApplicationExitInfo> entries=manager.getHistoricalProcessExitReasons(context.getPackageName(),0,5);
            if(entries.isEmpty())return "Nenhum encerramento recente informado pelo Android.";
            StringBuilder result=new StringBuilder();
            for(ApplicationExitInfo entry:entries){
                if(result.length()>0)result.append("\n\n");
                result.append(DateFormat.getDateTimeInstance().format(new Date(entry.getTimestamp())))
                    .append("\nMotivo informado: ").append(reason(entry.getReason())).append(" (").append(entry.getReason()).append(")");
                String description=entry.getDescription();
                if(description!=null && !description.isEmpty())result.append("\nDescrição: ").append(description);
            }
            return result.append("\n\nA descrição é produzida pelo Android/fabricante. Não prova, por si só, quem iniciou a ação.").toString();
        }catch(RuntimeException error){return "Android não disponibilizou o histórico do Guardian.";}
    }
    private static String reason(int reason){
        switch(reason){
            case ApplicationExitInfo.REASON_OTHER:return "outro encerramento pelo sistema";
            case ApplicationExitInfo.REASON_USER_REQUESTED:return "solicitação do usuário/sistema";
            case ApplicationExitInfo.REASON_LOW_MEMORY:return "memória baixa";
            case ApplicationExitInfo.REASON_ANR:return "aplicativo sem resposta";
            case ApplicationExitInfo.REASON_CRASH:return "falha do aplicativo";
            case ApplicationExitInfo.REASON_CRASH_NATIVE:return "falha nativa";
            case ApplicationExitInfo.REASON_SIGNALED:return "sinal de encerramento";
            default:return "outro ou não identificado";
        }
    }
}
