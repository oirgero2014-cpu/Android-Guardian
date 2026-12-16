package org.androidguardian.app;

import java.net.URI;
import java.util.Locale;

/** Only user-authored chat messages are sent. Model responses are never executable. */
final class GuardianAssistantPolicy {
    static final int MAX_MESSAGE=2000;
    static final int MAX_HISTORY=12;
    static final String INSTRUCTIONS="Você é o Assistente Guardian, em português brasileiro. Ajude com perguntas sobre o Android Guardian e explique benefícios, limites e riscos de cada função. "
        +"Acessibilidade: monitora serviços que o usuário escolhe, informa interrupções observadas; não impede o Android de revogar permissões, não garante funcionamento nem reativa autorizações automaticamente. "
        +"Shizuku: acesso avançado autorizado pelo usuário; DUMP via ADB: diagnóstico de leitura, não root. AutoCAR: controle de mídia e volume, ganho extra dependente de rota e aparelho; microfone opcional de teste, pode interferir com outros apps, não salva áudio. "
        +"Teste som com o veículo parado e volume baixo. Android Auto: operação no telefone, não app certificado na central; iOS/CarPlay planejados. Perfil Google: identificação local, login autenticado e backup online não disponíveis. "
        +"Não invente estados do aparelho, resultados de testes ou ações executadas. Não solicite senhas, tokens ou dados pessoais. Para corrigir erros, sugira passos seguros e reversíveis; nunca execute comandos, conceda permissões, desative proteção ou prometa reparo automático. Quando faltarem dados, pergunte.";
    static String validateEndpoint(String input){
        if(input==null)return null;
        try{
            URI u=new URI(input.trim());String host=u.getHost();
            if(!"https".equalsIgnoreCase(u.getScheme())||host==null||u.getUserInfo()!=null||u.getFragment()!=null||u.getRawQuery()!=null||u.getPath()==null||u.getPath().isEmpty())return null;
            // The app never accepts the vendor API URL: secret keys must remain on a server.
            if(host.equalsIgnoreCase("api.openai.com")||"localhost".equalsIgnoreCase(host))return null;
            return u.toASCIIString();
        }catch(Exception invalid){return null;}
    }
    static boolean validMessage(String input){return input!=null&&!input.trim().isEmpty()&&input.length()<=MAX_MESSAGE;}
    static String help(String s){
        String m=s.toLowerCase(Locale.ROOT);
        if(m.contains("shizuku")||m.contains("adb")||m.contains("dump"))return "Shizuku autoriza consultas avançadas. ADB/DUMP permite ler diagnósticos mesmo sem Shizuku conectado, se você conceder e ativar a permissão. São opções sensíveis; não conceda a outros apps sem necessidade. Abra o painel de acessibilidade e confira a autorização.";
        if(m.contains("áudio")||m.contains("audio")||m.contains("som")||m.contains("volume")||m.contains("booster")||m.contains("autocar"))return "O AutoCAR controla a mídia e tenta aplicar ganho extra quando a rota suporta. Volume elevado pode distorcer ou prejudicar a audição e os alto-falantes. Teste com o veículo parado e volume baixo. O teste opcional de microfone pode interferir com outros aplicativos e não salva áudio.";
        if(m.contains("acess")||m.contains("servi")||m.contains("monitor"))return "O Guardian acompanha serviços de acessibilidade que você selecionar. Pode avisar sobre interrupções observadas, mas não impede o Android de desligar uma permissão. Consulte os estados no Guardian Watch e confirme qualquer alteração nos ajustes do Android.";
        if(m.contains("google")||m.contains("conta"))return "A escolha de perfil Google é local e opcional. Não salva senhas, não autentica na nuvem e não faz backup online nesta versão.";
        return "A ajuda local explica acessibilidade, Shizuku, ADB/DUMP, AutoCAR e conta Google. Para perguntas abertas, conecte o serviço de inteligência artificial online.";
    }
    private GuardianAssistantPolicy(){}
}
