# Guardian 0.22.31-dev — Lite
Branch experimental baseada na 0.22.27-dev (PR 17). Apenas AutoCAR e acessibilidade no painel inicial; Shizuku e ADB/DUMP continuam disponíveis.
- O APK de teste usa o identificador separado `org.androidguardian.app.autocar91`; não substitui o instalado. Não execute os dois monitores simultaneamente.
- As ferramentas de limpeza, bateria, análise de APK, gerenciamento em lote, conta Google, assistência genérica e permissões especiais foram removidas do código ativo e do manifesto. Acessibilidade e AutoCAR mantêm seus serviços e dependências.
- AutoCAR: layout original, ganho conjunto, teste de captura sem foco compatível com o Booster quando a rota continuar em modo normal. A plataforma pode não aplicar o efeito à saída física; não há garantia de controle independente por alto-falante.
- Acessibilidade: autorização confirmada no Android, seleção separada de serviços para vigiar; o monitor não força permissões nem impede o Android de revogá-las.
- Testes de campo pendentes: POCO X6 Pro/Android 16, áudio no carro em volume baixo com o veículo parado, Shizuku conectado/desconectado, permissão DUMP e retorno após reiniciar.

- NX Glass 2027: três temas nativos selecionáveis (Esmeralda NX, Titanium Blue NX e Aurora NX), mantendo o painel interno de AutoCAR. A tela principal usa as artes de escudo, acessibilidade e carro recortadas do tríptico aprovado, com cabeçalho e controles nativos do Android.
