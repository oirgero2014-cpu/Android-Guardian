# Guardian Audio 0.11.7 — comando direto, sem gravador

O comando que funcionou no POCO de Rogério foi
`am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p com.android.soundrecorder`.
Ele abre o gravador normal. Não equivale a manter a entrada ativa sem arquivo.
Esta versão remove essa opção, inclusive do bloco de configurações rápidas e do diagnóstico A/B.

- Ligar: exige permissão de microfone e notificações, e Shizuku ADB autorizado
  no usuário principal. UserService isolado executa somente o comando fixo
  `am start -W --user 0 -a org.androidguardian.app.ACTIVATE_CAR_AUDIO -n org.androidguardian.app/.CarAudioActivationActivity`.
  Não abre aShell nem outro aplicativo. O componente protegido por DUMP inicia
  somente diante de autorização local recente, consumível uma vez, ou toque explícito.
- Teste direto: usa o mesmo serviço sem Shizuku. Comando opcional copiável abre o
  controle interno e requer confirmação quando executado manualmente.
- Serviço microphone FGS usa VOICE_COMMUNICATION em vez de MIC. Chama
  startRecording para abrir a sessão de entrada, mas nunca lê amostras e não
  salva, reproduz ou transmite áudio. Buffer do sistema é limitado; indicador
  do microfone e notificação continuam visíveis. Não altera parâmetros globais,
  Bluetooth, volume, foco ou permissões de outros apps. Sem ativação em boot.
- Desligar na tela ou notificação; máximo 60 minutos enquanto o sistema permite.
- Status confirma somente o estado da sessão informado pelo Android, não o som no carro.

## Teste físico
Carro estacionado, música tocando sem som; verificar Shizuku autorizado, tocar Ligar,
aguardar painel e notificação, testar música por mais de 30 s e com tela apagada;
desligar e confirmar fim do indicador. Se ainda não houver som, registrar status e
comparação A/B. Não presumir equivalência dos drivers de voz ou correção definitiva.
