# Guardian 0.22.28-dev — Lite
Branch experimental baseada na 0.22.27-dev (PR 17). Apenas AutoCAR e acessibilidade no painel inicial; Shizuku e ADB/DUMP continuam disponíveis.
- O APK de teste usa o identificador separado `org.androidguardian.app.autocar88`; não substitui o instalado. Não execute os dois monitores simultaneamente.
- Os componentes de limpeza, bateria, gerenciamento e permissões especiais foram retirados da navegação e do manifesto; algumas classes legadas permanecem como dependências de compilação nesta etapa.
- AutoCAR: layout original, ganho conjunto, teste de captura sem foco compatível com o Booster quando a rota continuar em modo normal. A plataforma pode não aplicar o efeito à saída física; não há garantia de controle independente por alto-falante.
- Acessibilidade: autorização confirmada no Android, seleção separada de serviços para vigiar; o monitor não força permissões nem impede o Android de revogá-las.
- Testes de campo pendentes: POCO X6 Pro/Android 16, áudio no carro em volume baixo com o veículo parado, Shizuku conectado/desconectado, permissão DUMP e retorno após reiniciar.
