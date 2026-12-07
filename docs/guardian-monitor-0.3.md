# Guardian Watch — 0.3.0-dev

Monitor iniciado explicitamente pelo usuário, serviço em primeiro plano visível com botão Parar. Consulta Shizuku somente leitura aproximadamente a cada 60 segundos enquanto o sistema permitir. Requer Shizuku v13+ via ADB, usuário principal e permissão de notificações. Sem reinício automático, sem wake lock, sem escrita de permissões.

Alertas para falhas novas explicitamente registradas em Crashed services, deduplicação enquanto a falha persistir. Amostras ausentes ou inválidas não representam recuperação, nem novas falhas. Histórico manual e mudanças de falhas do monitor compartilham o histórico local de até 20 entradas. Se Shizuku cair, o status informa indisponibilidade; se consulta exceder o limite, o monitor para e solicita reinício manual.

Filtros de serviços habilitados, falhas, desabilitados e desconhecidos. A recuperação continua assistida; nenhum serviço é reativado sem decisão humana.

## Validação de campo pendente
No POCO X6 Pro: instalação, autorização de notificações, início e parada pelo aplicativo e notificação, consulta com tela apagada, falha natural, alerta único e recorrência após recuperação, perda do Shizuku, revogação de notificações, Doze, consumo de bateria. O Android pode atrasar ou interromper a execução; não promete proteção contínua 24 horas. A adequação para distribuição em lojas precisa ser avaliada antes de publicação oficial.

## Evidência de campo — 7 de dezembro de 2026
Vídeo de 54 s enviado pelo responsável do projeto, no POCO X6 Pro. A tela mostrou oito serviços habilitados e oito reportados pela API, consulta Shizuku concluída às 18:48:56, acesso às configurações (Gator ativado), histórico manual e confirmação de início do monitor. A primeira consulta do monitor às 18:49:20 registrou oito habilitados e zero falhas. O vídeo não cobre um ciclo completo de 60 s após o início, nem demonstra alerta real, parada, independência com tela apagada ou consumo.
