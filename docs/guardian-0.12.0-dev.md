# Guardian 0.12.0-dev — validação necessária

- Guardian Battery: inventário de apps de usuário, grade, ícones, pesquisa, seleção múltipla, consultas locais pelo Binder do Shizuku e operações explícitas de parada / desabilitação / habilitação do perfil principal.
- Dados de UID não são confundidos com nomes de pacote; UIDs compartilhados ficam sem estimativa. O relatório recebido do POCO contém Wi-Fi em bilhões de mAh. A grade mostra somente participação nas estimativas de CPU em bateria dos aplicativos visíveis, e não o percentual de descarga total. Não contabiliza uso com carregador ou outras categorias. Campos ausentes ou inválidos ficam sem valor.
- Operações fixas, sem shell arbitrário, confirmação por lote, checagem de aplicativos de usuário, proteção de apps administrativos/serviços especiais e do Launcher, Android Auto, Guardian e Shizuku. A ação de desabilitar é reversível via Habilitar ou configurações Android. Testar com app dispensável antes de selecionar vários.
- Shizuku já ativo e autorizado é usado diretamente (sem dependência de aShell, endereço, pareamento Wi-Fi, ADB de rede ou Internet). Se o servidor morrer, o Guardian não pode reiniciá-lo sozinho. O segundo espaço continua sem controle privilegiado nesta versão.
- Android 13 (API 33) está declarado como mínimo, com alternativas de API para monitor e atalho rápido. Não há testes físicos nas versões 13–16 ainda.
- Capa mantém o escudo nativo da versão anterior, textos, versão dinâmica e botão nativos. A imagem original não foi publicada; a arte exata depende de autorização específica.
- Guardian Audio não solicita RECORD_AUDIO. Reinício assistido é uma tentativa explícita e estacionada de reconectar o Android Auto, não uma correção comprovada do roteamento de mídia. Sem captura de áudio, Bluetooth/Wi-Fi permanecem como estavam. O comando que resolve de modo definitivo ainda precisa ser identificado e validado no POCO.

## Validação em aparelho
1. Autorizar Shizuku, desligar conexão de internet sem parar o servidor; atualizar o painel Battery.
2. Conferir ranking e rótulo de CPU, inclusive quando o relatório de Wi-Fi está inválido; buscar apps; não confundir percentual de CPU com bateria restante.
3. Forçar parada de um app dispensável, abrir de novo; desabilitar e reabilitar o mesmo app. Não operar apps essenciais. Conferir resultado individual.
4. Com veículo estacionado, verificar ícone do microfone ausente, consultar rota, tentar reconexão e confirmar áudio no veículo. Comparar A/B se mudo.
5. Testar abertura, atalho rápido e monitoramento em Android 13, 14, 15, 16 antes de anunciar suporte amplo.

A compilação de desenvolvimento não equivale a uma publicação oficial nem a testes físicos.
