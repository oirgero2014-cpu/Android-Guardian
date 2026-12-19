# Guardian 0.22.49-dev · código 110

A ramificação de teste parte de `d4269f9` da 47. O fluxo **Android development build** gera o APK de depuração `org.androidguardian.app.nx49escudo`, verifica a assinatura, lê o manifesto compilado e grava a soma SHA-256. Os provedores usam o identificador da instalação de teste. O APK não herda permissões ou dados de outras versões.

## Escudo na tela inicial

O painel Esmeralda NX abre com o escudo verde e a letra A, recriado a partir da referência enviada. Toque na imagem ou entre em **Aparência** para alternar entre **Escudo A** e **Raio**. As duas imagens usam a mesma paleta Esmeralda. A escolha é local e a arte dos outros temas permanece disponível.

O pacote de teste **Guardian Escudo** é separado da 48 e do teste Guardian Volume. O instalador deve oferecer uma nova instalação.

## Referências e limites

A [issue 19](https://github.com/oirgero2014-cpu/Android-Guardian/issues/19) descreve a captura MIC, PCM16, estéreo a 48 kHz. O gravador da 47 já solicitava esse formato, com alternativa mono. A recuperação da captura agora também tenta primeiro o estéreo. O aplicativo descarta o áudio e mostra o formato da entrada aberta pelo Android. A validação de paridade depende do APK da 48. A referência visual recebida para o Controle Bluetooth Universal orienta o painel opcional.

No painel **Sensibilidade**, o controle define o limiar de detecção do indicador de entrada. O pico corresponde a uma janela de 200 ms em dBFS e expira sem leituras recentes. A preferência salva contém apenas o ajuste. A escala não representa pressão sonora em dB SPL nem altera o ganho físico.

O atalho **Bluetooth Universal** e os botões **Volume opcional** e **Bluetooth** no AutoCAR abrem o controle da referência. O painel tem dois controles verticais. Volume, Aumentar, Diminuir e Mudo comandam a mídia do Android. Extra controla o ganho gradual do Booster, com confirmação de risco, ajuste em porcentagem e leitura do efeito em dB. Os dois painéis usam o mesmo efeito para evitar amplificação em duplicidade. Mudo, pausa pelo painel e mudanças de saída detectadas zeram o ganho. O painel não inicia o gravador.

Os controles de faixa enviam teclas ao player escolhido pelo Android. Aleatório e Repetir consultam a sessão depois de o usuário autorizar acesso às notificações e só enviam comandos compatíveis anunciados pelo player. A confirmação de envio não garante que ele alterou a fila.

As quatro categorias permitem associar uma saída Bluetooth disponibilizada pelo Android a cada perfil. Reconexão automática exige uma saída selecionada e confirmação. Com o painel aberto, há uma tentativa de retorno quando a saída salva reaparece como transferível e o áudio está no alto-falante do telefone. O sistema determina a conexão de rádio, os perfis disponíveis e as restrições de roteamento. A engrenagem e o símbolo Bluetooth abrem a busca e o pareamento.

A **Central Bluetooth** separa pareamento, conexão por perfil e saída de mídia prevista pelo Android. O valor em dBm vem da última descoberta quando o Android fornece o RSSI. A central controla a reprodução física.

O **Volume Booster** mostra o ganho aceito pelo efeito Android. O controle de mídia reflete os níveis do sistema. Com o Booster ativo, a cabine usa canais esquerdo e direito se disponíveis ou o ganho conjunto. O editor do diagrama é independente e não controla portas físicas.

## Cobertura do Actions

Os testes usam emuladores descartáveis Android 13 para navegação, Android 15 para o player externo e Android 16 para navegação e áudio. Para validar novamente um APK arquivado, o fluxo manual aceita o identificador da execução que o gerou em `external_run_id` e a API Android em `external_api`. A soma do arquivo é validada antes da instalação no emulador. Os modos normal e foco original usam uma sessão conhecida de AudioTrack no APK de instrumentação para exercitar os efeitos Android e o gravador durante dois minutos. O teste externo usa um player separado, sem Shizuku, verifica o ganho, a recusa segura quando falta uma sessão válida, a leitura de entrada e a continuidade. O teste Bluetooth solicita autorização, inicia e interrompe a busca e verifica a navegação em tela de 360 dp. O teste universal usa um segundo aplicativo para verificar a entrega dos comandos de reprodução e confere os níveis de mídia, mudo e ganho. Os scripts de dispositivo são exclusivos para os emuladores.

É preciso confirmar no aparelho a compatibilidade com Shizuku, o pareamento com acessórios e a reprodução audível pela central durante a captura. Comece com o veículo parado e volume baixo. Não mantenha dois monitores ou gravadores ativos simultaneamente.
