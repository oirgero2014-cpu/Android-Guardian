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
