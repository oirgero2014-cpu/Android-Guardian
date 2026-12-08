# Teste de campo — Guardian 0.7.0-dev

**Data local:** 07/12/2026. **Aparelho:** POCO X6 Pro, Android 16 / HyperOS. Evidências: relatórios de estabilidade e diagnóstico enviados pelo testador.

## Monitoramento com tela ligada

Sessão 20:57:51: 95 s, 2 consultas válidas, 0 indisponíveis, intervalo máximo 60 s. O testador confirmou encerramento manual. Consultas periódicas confirmadas neste teste curto.

## Monitoramento com aparelho não interativo

Sessão 21:03:15: ainda em andamento no momento do relatório (208 s). 3 consultas válidas, 0 indisponíveis, 2 válidas com aparelho não interativo. Maior intervalo sem leitura válida: 93 s. Receptor de tela registrado; 3 eventos de tela ligada, 3 de apagada, 1 retorno à atividade, 0 gatilhos antecipados, 4 eventos sem nova consulta por leitura recente, 0 por consulta ocupada. 3 tentativas iniciais/periódicas. Idade da última leitura no último evento: 27 s; latência até próxima leitura não observada. Suspensão estimada pelos relógios: 61 s.

O teste confirma consultas pontuais em estado não interativo e recebimento de eventos de tela. Não confirma monitoramento contínuo, duração exata da tela apagada ou recuperação após interrupção do processo.

## Sessão anterior e limpeza do sistema

Sessão 20:34:12 terminou após 15 s (1 consulta válida); causa não confirmada. O diagnóstico do sistema registrou encerramento do processo do Guardian por SwipeUpClean às 20:51:08, após aquela sessão. Não é evidência da causa do encerramento anterior. Os crashes enviados eram do dia anterior; nenhuma falha interna contemporânea foi identificada nos logs fornecidos.

## Próxima validação

Repouso de dez minutos sem encerrar monitoramento ou remover o aplicativo dos recentes; observar sessão, intervalos sem leitura, eventos de tela, leituras não interativas e eventual consulta antecipada ao retornar. Ainda não há evidência de recuperação automática após morte do processo.
