# Guardian 0.22.49-dev · código 110

A ramificação de teste parte de `d4269f9` da 47. O fluxo **Android development build** gera o APK de depuração `org.androidguardian.app.nx49trial`, verifica a assinatura, lê o manifesto compilado e grava a soma SHA-256. Os provedores usam o identificador da instalação de teste. O APK não herda permissões ou dados de outras versões.

## Referências e limites

A [issue 19](https://github.com/oirgero2014-cpu/Android-Guardian/issues/19) descreve a captura MIC, PCM16, estéreo a 48 kHz. O gravador da 47 já solicitava esse formato, com alternativa mono. A recuperação da captura agora também tenta primeiro o estéreo. O aplicativo descarta o áudio e mostra o formato da entrada aberta pelo Android. A validação de paridade depende de obter o APK da 48 e as imagens aprovadas. O visual segue os recursos NX disponíveis no projeto.

No painel **Sensibilidade**, o controle define o limiar de detecção do indicador de entrada. O pico corresponde a uma janela de 200 ms em dBFS e expira sem leituras recentes. A preferência salva contém apenas o ajuste. A escala não representa pressão sonora em dB SPL nem altera o ganho físico.

O **Bluetooth Universal** separa pareamento, conexão por perfil e saída de mídia prevista pelo Android. O valor em dBm vem da última descoberta quando o Android fornece o RSSI. A central controla a reprodução física.

O **Volume Booster** mostra o ganho aceito pelo efeito Android. O controle de mídia reflete os níveis do sistema. Com o Booster ativo, a cabine usa canais esquerdo e direito se disponíveis ou o ganho conjunto. O editor do diagrama é independente e não controla portas físicas.

## Cobertura do Actions

Os testes usam emuladores Android 16 descartáveis. Os modos normal e foco original usam uma sessão conhecida de AudioTrack no APK de instrumentação para exercitar os efeitos Android e o gravador durante dois minutos. O teste externo usa um player separado, sem Shizuku, verifica o ganho, a recusa segura quando falta uma sessão válida, a leitura de entrada e a continuidade. O teste Bluetooth solicita autorização, inicia e interrompe a busca e verifica a navegação em tela de 360 dp. Os scripts de dispositivo são exclusivos para os emuladores.

É preciso confirmar no aparelho a compatibilidade com Shizuku, o pareamento com acessórios e a reprodução audível pela central durante a captura. Comece com o veículo parado e volume baixo. Não mantenha dois monitores ou gravadores ativos simultaneamente.
