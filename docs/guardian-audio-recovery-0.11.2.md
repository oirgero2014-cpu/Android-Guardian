# Guardian Audio 0.11.2-dev — atalho de recuperação experimental

## Evidência de campo (13/12/2026)
Rogério relatou que o Android Auto no POCO X6 Pro/Android 16 (HyperOS 3.0.10.0) voltou a emitir áudio ao usar o gravador. A abertura via ação RECORD_SOUND parecia interromper a sessão quando a interface saía da frente. A abertura normal, ACTION_MAIN + CATEGORY_LAUNCHER e pacote com.android.soundrecorder, apresentou áudio estável durante o teste inicial, inclusive ao usar o microfone do ChatGPT. A causa e a estabilidade de longo prazo não estão confirmadas.

## Implementação
- Guardian Audio > Abrir gravador: usa ACTION_MAIN/CATEGORY_LAUNCHER para o pacote identificado pelo teste, sem Shizuku e sem a ação temporária RECORD_SOUND.
- Bloco de Configurações rápidas "Guardian Áudio Car": o usuário adiciona explicitamente via edição do painel. Abre o mesmo aplicativo por PendingIntent depois do desbloqueio. Mostra disponibilidade do gravador, não estado da música ou do microfone.
- Sem permissões de microfone adicionais: Guardian não inicia, salva, transmite ou mantém gravações. O aplicativo externo pode gravar e armazenar voz por ação explícita do usuário; orientar a interromper e descartar a gravação após o teste.
- Se o gravador compatível não estiver disponível, o atalho fica indisponível. Não substituir automaticamente por outra ação ou pacote. Não modifica políticas de bateria, Bluetooth nem volume.
- Preserva os snapshots A/B existentes. Uma recuperação propriamente dita sem gravar será investigada separadamente.

## Teste físico pendente
1. Com carro estacionado e Android Auto conectado, testar o novo botão do Guardian Audio.
2. Iniciar gravação manual, se necessário. Abrir outro app e apagar a tela; testar por 5 minutos.
3. Adicionar o bloco via edição das Configurações rápidas; testar a abertura normal, inclusive a partir de tela bloqueada.
4. Confirmar que não há gravação sem a intervenção do usuário, encerrar e apagar o arquivo externo. Confirmar que a comparação A/B permanece disponível.
5. Testar em aparelho/perfil sem o gravador e verificar mensagem de indisponibilidade.
