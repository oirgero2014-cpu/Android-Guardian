package org.androidguardian.app;

enum ReviewPhase {
    READY("Executar verificação"), RUNNING("Interromper"), COMPLETE("Finalizar e ver relatório"), REPEAT("Verificar novamente");
    final String title;
    ReviewPhase(String title){this.title=title;}
    static ReviewPhase finished(int processed,int unavailable){
        return processed>unavailable?COMPLETE:REPEAT;
    }
}
