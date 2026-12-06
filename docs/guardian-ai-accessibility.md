# Guardian AI e acessibilidade visual

## Interface
- Cores vivas com contraste adequado; nunca depender somente da cor para comunicar estados.
- Respeitar escala de fonte Android, oferecer tamanhos normal, grande e extra grande, suportar TalkBack e alvos de toque de pelo menos 48 dp.
- Temas claro, escuro e sistema; textos localizados.

## Assistente
- Primeira etapa: explicações locais revisadas, disponíveis offline, sem alegar uso de IA generativa.
- Explicar finalidade, permissões, consequências, reversibilidade e alternativas de cada operação antes da confirmação.
- Etapa futura: IA generativa opcional, com consentimento, transparência sobre provedor e custos, minimização de dados e sem execução autônoma de comandos.
- Não enviar logs, lista de apps, conteúdo de tela ou credenciais sem consentimento específico.
- Forçar parada pode interromper serviços e notificações; limpar cache preserva normalmente dados; limpar dados pode apagar dados locais; desinstalar apps de sistema para o usuário pode afetar funções essenciais; restauração não garante recuperar dados.
- Shizuku e ADB: verificar autorização real e disponibilidade; não prometer proteção permanente contra restrições Android.
- Confirmação explícita para operações destrutivas, bloqueio de componentes críticos e histórico local.

## Validação
Testar escala de fonte, contraste, TalkBack, traduções, explicações offline e confirmações. Não afirmar que testes foram realizados sem evidência.
