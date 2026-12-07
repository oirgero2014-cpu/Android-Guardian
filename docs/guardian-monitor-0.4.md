# Guardian Watch — 0.4.0-dev

Acompanhamento do monitor: idade da última consulta válida na tela, alerta visual se passaram pelo menos 120 s sem nova leitura válida, indicação de primeira leitura pendente. Usa tempo monotônico incluindo suspensão do aparelho (SystemClock.elapsedRealtime). Não representa garantia de proteção.

Revisar falhas agora: consulta manual Shizuku e filtro de falhas explícitas, com mensagem quando a consulta não encontra registros. Mantém recuperação assistida e decisão humana. Nenhuma nova permissão.

Histórico: agora registra também mudança no conjunto de serviços habilitados, mesmo com zero falhas; alertas continuam exclusivos de novas falhas explícitas. Amostra desconhecida não apaga estado anterior.

## Teste no POCO X6 Pro
1. Instalar atualização sobre a versão anterior, se assinaturas coincidirem.
2. Iniciar monitor e confirmar primeira leitura válida; observar por 3 min, sem desligar serviços de segurança.
3. Apagar a tela por 5 min; retornar e verificar a idade da leitura, sem presumir execução contínua.
4. Tocar Revisar falhas agora. Se nenhuma falha explícita, confirmar mensagem. Se houver, revisar o alvo e decidir manualmente.
5. Parar monitor; confirmar indicação de parada e ausência da notificação persistente.

Ainda pendente: teste de alertas com falha natural, consumo, comportamento após Doze e compatibilidade com outras versões Android.

## Evidência de campo — 7 de dezembro de 2026
Vídeo de 71,7 s enviado por Rogério, no POCO X6 Pro. A interface da 0.4 abriu com oito habilitados e oito reportados pela API. Solicitação de acesso Shizuku, histórico manual às 18:56:00 (zero falhas), primeiro diagnóstico do monitor às 18:56:28 (oito habilitados, zero falhas), idade de leitura avançando de 2 a 35 s; botão Revisar falhas agora levou ao filtro Falhas registradas, mensagem de nenhuma falha e consulta Shizuku concluída às 18:56:36. Sem travamentos aparentes no vídeo. Não foi observado um segundo ciclo do monitor, atraso acima de 120 s, falha real, parada, tela apagada ou consumo. A versão permanece experimental.
