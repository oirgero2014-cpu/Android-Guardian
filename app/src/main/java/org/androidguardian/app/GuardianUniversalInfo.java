package org.androidguardian.app;

/** Honest product availability labels; no route or platform claims are inferred from artwork. */
final class GuardianUniversalInfo {
    static final String ANDROID_STATUS="Android selecionado neste aparelho";
    static final String IOS_STATUS="iPhone · Apple CarPlay: versão planejada, ainda indisponível";
    static final String[] CAR_TITLES={"Android Auto","Centrais multimídia Android","Multimídias convencionais"};
    static final String[] CAR_DETAILS={
        "Conexão do telefone por USB ou sem fio, se o veículo permitir. O AutoCAR opera no telefone; não é um aplicativo nativo certificado para a tela do Android Auto.",
        "Possível instalação direta da APK em centrais com Android 13 ou mais recente que aceitem APKs. A compatibilidade de cada modelo precisa ser testada.",
        "Reprodução e comandos de mídia por Bluetooth, conforme a central, o player e a rota do Android. O ganho extra depende do suporte de áudio do aparelho."
    };
    static boolean validGoogleSelection(String type,String name) {
        return "com.google".equals(type)&&name!=null&&!name.trim().isEmpty();
    }
    private GuardianUniversalInfo(){}
}
