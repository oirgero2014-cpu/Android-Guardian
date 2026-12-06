# Guardian Watch — vigilância de acessibilidade

Monitorar serviços selecionados pelo usuário enquanto a execução for permitida pelo Android. Distinguir habilitado, conectado, desconectado, falha e desconhecido; conexão não prova funcionamento integral. Usar APIs públicas no modo básico e diagnóstico autorizado via Shizuku, ADB ou Root quando disponível.

- Notificar interrupções confirmadas com nome do aplicativo, horário, estado e causa somente quando conhecida. Ações: abrir diagnóstico e solicitar restabelecimento.
- Solicitar permissão de notificações quando necessária. Usar canais de notificação e serviço em primeiro plano somente quando permitido e apropriado; respeitar restrições de execução e bateria. Não prometer vigilância ininterrupta.
- Recuperação opcional, explícita e limitada a serviços previamente autorizados. Não reativar serviços que o usuário desativou intencionalmente; em caso de dúvida solicitar confirmação. Não contornar revogação ou controles de segurança.
- Verificar resultado, limitar tentativas com espera progressiva, evitar ciclos e notificações duplicadas. Registrar histórico local com data, estado e resultado.
- Detectar perda de conexão privilegiada e informar estado desconhecido ou monitoramento limitado. Ao reiniciar, verificar lacunas de monitoramento e retomar quando permitido. Se o Guardian for encerrado pelo sistema, não pode garantir notificação enquanto estiver parado.
- Testar interrupção, falha, serviço habilitado mas não conectado, revogação, reinício, Doze, perda de Shizuku/ADB/root, notificações negadas e consumo de bateria em diferentes fabricantes.
