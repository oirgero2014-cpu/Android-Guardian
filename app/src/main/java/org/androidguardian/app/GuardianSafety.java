package org.androidguardian.app;

/** Deterministic safety policy. A privileged capability alone never determines risk. */
final class GuardianSafety {
    enum Level { GREEN, YELLOW, RED }
    enum Operation {
        WATCH(Level.GREEN, "Diagnóstico de acessibilidade", "Consulta estados e falhas; não muda permissões.", "Pode identificar interrupções; a ligação não comprova o funcionamento.", "Não exige restauração."),
        BATTERY(Level.GREEN, "Consultar bateria", "Consulta carga e consumo estimado, quando disponível.", "As estimativas podem ser incompletas; não altera outros apps.", "Não exige restauração."),
        APPS(Level.GREEN, "Consultar aplicativos", "Lista os aplicativos visíveis neste perfil, sem enviar a lista.", "Pode não incluir todos os apps de outros perfis.", "Não exige restauração."),
        PERMISSIONS(Level.YELLOW, "Alterar permissões", "Abre as configurações do Android para revisão.", "Pode interromper funções e notificações; autorize apenas apps confiáveis.", "Revise a mesma permissão nas configurações."),
        STOP(Level.YELLOW, "Forçar parada", "Interrompe o aplicativo selecionado.", "Notificações, sincronização e tarefas podem parar; dados não salvos podem ser perdidos.", "Abra novamente o aplicativo."),
        DISABLE(Level.RED, "Desabilitar aplicativo", "Mantém o aplicativo indisponível até ser habilitado.", "Pode interromper serviços, notificações e dependências. Apps protegidos continuam bloqueados.", "Habilite o aplicativo novamente."),
        ENABLE(Level.YELLOW, "Habilitar aplicativo", "Torna o aplicativo disponível novamente.", "Pode retomar atividades e consumo de energia.", "Desabilite novamente se for seguro."),
        CACHE(Level.YELLOW, "Limpar cache", "Abre as informações do aplicativo para limpar o cache manualmente.", "O próximo uso pode ficar mais lento. Não confunda cache com dados.", "O aplicativo recria o cache conforme necessário."),
        BATCH_CACHE(Level.YELLOW, "Limpar somente cache dos marcados", "Solicita exclusivamente limpeza de cache de apps elegíveis via Shizuku. Não usa limpeza de dados e não remove apps.", "Arquivos temporários podem ser perdidos e o próximo uso pode ficar mais lento. Apps do sistema e serviços protegidos ficam fora do lote. Compatibilidade depende do fabricante.", "O aplicativo pode recriar cache; dados temporários apagados não são recuperados pelo Guardian."),
        CLEAR_DATA(Level.RED, "Limpar dados", "Abre a tela de informações do aplicativo. A exclusão é confirmada no Android.", "Pode apagar contas locais, configurações e arquivos internos. Dados sem backup podem ser irrecuperáveis.", "Faça backup antes; só é possível recuperar dados se houver cópia válida."),
        UNINSTALL(Level.RED, "Desinstalar aplicativo", "Abre a confirmação de desinstalação do Android para um aplicativo selecionado.", "Pode apagar dados e contas locais. Aplicativos protegidos e do sistema não são selecionáveis.", "Faça backup antes; reinstalar não garante recuperar dados."),
        DUPLICATES(Level.GREEN, "Localizar arquivos duplicados", "Compara o conteúdo dos arquivos selecionados; não exclui nada.", "A leitura consome tempo e bateria. Somente arquivos de conteúdo idêntico são agrupados.", "Não exige restauração."),
        AUDIO(Level.YELLOW, "Diagnóstico de áudio", "Permite consultar rotas e testar a recuperação de áudio.", "Testes opcionais podem alterar temporariamente o foco de áudio. Permissão de microfone é explícita.", "Encerre o teste para devolver o foco e pare a sessão de áudio."),
        CLEANER(Level.GREEN, "Examinar arquivos", "Busca possíveis temporários e APKs na pasta escolhida, sem apagar nada na análise.", "Extensão não garante que um arquivo seja descartável. A análise não acessa o cache interno dos outros apps.", "Não exige restauração. Para excluir, revise individualmente e confirme."),
        DELETE_FILES(Level.RED, "Excluir arquivos selecionados", "Solicita a exclusão apenas dos arquivos marcados e revalidados.", "Arquivos importantes podem ser perdidos. A exclusão pelo fornecedor pode ser permanente.", "Faça backup antes. O Guardian não pode garantir recuperação."),
        ANTIVIRUS(Level.GREEN, "Analisar APK", "Calcula SHA-256 e consulta pacote, versão, certificado e permissões declaradas de um APK escolhido.", "Não é um motor antivírus; metadados e hash não permitem declarar um arquivo seguro.", "Não instala, executa, altera nem apaga o arquivo original.");
        final Level level; final String title, purpose, risk, undo;
        Operation(Level level,String title,String purpose,String risk,String undo){
            this.level=level;this.title=title;this.purpose=purpose;this.risk=risk;this.undo=undo;
        }
        String description(){return "O que faz: "+purpose+"\n\nCuidados: "+risk+"\n\nComo desfazer: "+undo;}
    }
    static boolean canProceed(Level level,boolean acknowledged){
        return level!=Level.RED || acknowledged;
    }
    static String label(Level level){
        switch(level){
            case GREEN:return "VERDE · Baixo risco";
            case YELLOW:return "AMARELO · Atenção";
            default:return "VERMELHO · Alto risco";
        }
    }
    private GuardianSafety(){}
}
