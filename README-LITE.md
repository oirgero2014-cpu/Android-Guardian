# Guardian 0.22.32-dev — Lite
Branch experimental baseada na 0.22.27-dev (PR 17). Apenas AutoCAR e acessibilidade no painel inicial; Shizuku e ADB/DUMP continuam disponíveis.
- O APK de teste usa o identificador separado `org.androidguardian.app.autocar92`; não substitui o instalado. Não execute os dois monitores simultaneamente.
- As ferramentas de limpeza, bateria, análise de APK, gerenciamento em lote, conta Google, assistência genérica e permissões especiais foram removidas do código ativo e do manifesto. Acessibilidade e AutoCAR mantêm seus serviços e dependências.
- AutoCAR: layout original, ganho conjunto, teste de captura sem foco compatível com o Booster quando a rota continuar em modo normal. A plataforma pode não aplicar o efeito à saída física; não há garantia de controle independente por alto-falante.
- Acessibilidade: autorização confirmada no Android, seleção separada de serviços para vigiar; o monitor não força permissões nem impede o Android de revogá-las.
- Testes de campo pendentes: POCO X6 Pro/Android 16, áudio no carro em volume baixo com o veículo parado, Shizuku conectado/desconectado, permissão DUMP e retorno após reiniciar.

- NX Glass 2027: três temas nativos selecionáveis (Esmeralda NX, Titanium Blue NX e Aurora NX), mantendo o painel interno de AutoCAR. A tela principal usa as artes de escudo, acessibilidade e carro recortadas do tríptico aprovado, com cabeçalho e controles nativos do Android.

- AutoCAR: informações Guardian Universal e compatibilidade de conexão em três tipos de central. iOS/CarPlay é um projeto futuro; esta APK não é um app certificado para Android Auto.
- Conta Guardian: seleciona opcionalmente uma conta Google pelo seletor nativo Android; guarda somente o e-mail em preferência privada, sem autenticação online, credenciais ou nuvem.

- Guardian Watch tem aparência independente, três temas, janelas Histórico e Ajustes NX. Assistente monocromático: solicita confirmação para abrir painéis e consentimento de envio; somente mensagens digitadas vão ao servidor HTTPS. Publicação bloqueada até validação do serviço de IA. Nenhuma chave de provedor é incorporada.
