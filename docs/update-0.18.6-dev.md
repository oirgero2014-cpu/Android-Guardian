# Guardian 0.18.6 — teste de limpeza e gerenciamento

Base: 0.18.5, ramificação development/guardian-ui-v2. Interface própria do Guardian; não é uma cópia do Segurança POCO.

- Cleaner: painel de tamanho observado, categorias de APK e temporários, indicador de consulta sem porcentagem fictícia, revisão, caixas de seleção, progresso de exclusão por arquivo processado, relatório e botão Finalizar. O tamanho excluído não é uma medição de espaço livre recuperado.
- Manager: ações em duas linhas para legibilidade, filtro Instalados, desinstalação individual por confirmação nativa do Android, com aviso vermelho e aceite explícito. Nenhuma desinstalação em lote; revalida proteções antes de abrir a confirmação.
- Preserva os módulos e a identidade do 0.18.5. A limpeza de arquivos continua limitada a uma pasta autorizada e aos candidatos já definidos pela política. Cache de outros apps segue seu fluxo separado. Não é um antivírus completo.
- APK de depuração usa identificador .test0186 separado de .test0185. Testar lado a lado; não é atualização sobre o pacote anterior.
- Validação em aparelho: cancelar o diálogo de desinstalação, confirmar apenas num app descartável, verificar apps protegidos, analisar pasta de teste, excluir somente arquivo de teste confirmado, conferir relatório, e verificar que o monitor de acessibilidade continua funcionando. Não execute em arquivos importantes.
