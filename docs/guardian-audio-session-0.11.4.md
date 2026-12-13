# Guardian Audio 0.11.4-dev — ligar/desligar teste de recuperação
Pedido de Rogério para ativar e desativar diretamente no Guardian Audio. O novo modo é experimental,
distinto do atalho que abre o gravador externo (que continua disponível), e não confirma a rota efetiva
do Android Auto. É iniciado exclusivamente por ação em tela visível, com as permissões de microfone
e notificações. O foreground service tem tipo microphone, não é exportado nem reiniciado
automaticamente. O usuário pode interromper na tela ou com a ação Desligar da notificação.
O serviço usa AudioRecord MIC, só lê amostras transitórias em memória e as zera; não salva,
envia, reproduz ou altera o volume e o roteamento do áudio. O teste termina automaticamente
após até 60 minutos conforme o serviço puder executar, ou antes se houver falha, perda de
permissão ou notificação desativada. A notificação e o indicador de microfone do Android tornam
o uso visível. Status de captura silenciada é separado de sessão aberta.
Não requer Shizuku; o bloco anterior continua abrindo o gravador externo, não acionando captura.
O serviço não deve ser tratado como correção confirmada do Android Auto.

## Testes físicos pendentes
1. Carro estacionado, central conectada, sem o gravador externo ativo; abrir Guardian Audio e tocar Ligar.
2. Negar o microfone: a sessão não deve iniciar. Conceder explicitamente e tocar Ligar.
3. Confirmar indicador do Android e notificação Guardian Audio com ação Desligar. Testar música
   e alternar aplicativos/tela apagada. Verificar que não há arquivo de voz criado.
4. Parar pelo botão da tela e pela notificação; conferir que a sessão é liberada e a música pode
   voltar a ficar muda caso a falha original persista.
5. Testar interrupção por outro aplicativo que usa microfone e recusa de permissão, sem prometer
   uso simultâneo. Desligar nas configurações notificações/permissão do Guardian e verificar parada.
6. Reabrir Guardian Manager e Watch para verificar regressões; testar alternativa gravador externo.
