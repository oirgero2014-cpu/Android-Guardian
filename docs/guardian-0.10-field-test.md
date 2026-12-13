# Android Guardian 0.10.0-dev — protocolo de validação

Base: 0.9.2-dev (942f632), incluindo a identidade visual, o monitor de falhas do Android, a retomada de boot autorizada e o diagnóstico read-only via Shizuku ADB. Android 14+; o diagnóstico avançado permanece limitado ao usuário principal e Shizuku v13+ em modo ADB.

## Novidades
- Vigilância explícita por componente de acessibilidade (marcação individual). Se um serviço escolhido sair da lista de habilitados, o Guardian emite alerta e registra o evento; não presume motivo, nem concede permissões automaticamente. Consulta periódica e observador de configuração com atraso de 2 segundos quando o processo está ativo.
- Modo básico acompanha a configuração habilitada mesmo quando Shizuku está indisponível. O diagnóstico de falha de execução exige evidência avançada.
- Guardian Manager: consulta local do inventário do perfil ativo, inclusive aplicativos de sistema visíveis à API. Busca nome/pacote e abre a página oficial de cada app. Na compilação de testes (debug), QUERY_ALL_PACKAGES é declarada apenas para o inventário local acionado e confirmado pelo usuário; nenhum dado é enviado. A variante release não declara a permissão ampla, e sua consulta é limitada à visibilidade concedida pelo Android. Aprovação de loja não foi obtida. Ainda não oferece ações avançadas em lote.
- Guardian Audio: captura A/B da condição de áudio observada, volume, estado de mudo, modo, dispositivo de comunicação, tipos de saída disponíveis. Não grava áudio, não acessa o microfone e não altera roteamento. As capturas ocorrem 12 segundos após pedido se o processo/atividade ainda existir; são locais e podem ser copiadas ou apagadas.

## Primeiro teste real (carro estacionado)
1. Instalar APK de desenvolvimento. Se houver conflito de assinatura, não remover instalação anterior antes de exportar registros desejados. O APK não é uma versão pública estável.
2. Abrir Guardian Watch, conceder notificações e iniciar monitoramento. Autorizar o Shizuku ADB se desejar diagnóstico avançado. Escolher um serviço habilitado não essencial; não escolher o leitor de tela se for necessário para usar o telefone.
3. Desabilitar intencionalmente apenas esse serviço nas configurações. Confirmar alerta e registro. Reabilitar manualmente, verificar registro de retorno. Remover a seleção quando não desejar mais vigiar o serviço.
4. Repetir sem Shizuku. A configuração deve continuar sendo acompanhada enquanto o monitor está ativo. Dados indisponíveis não provam perda.
5. Verificar modo do monitor após tela apagada 15 min e, com consentimento de boot ativado, após uma reinicialização. HyperOS pode suspender ou encerrar processos; não é garantida vigilância contínua.
6. Abrir Guardian Manager e pesquisar nome/pacote conhecido de usuário e de sistema. Conferir que o toque abre informações do app (não desinstala nem limpa dados).
7. No carro parado, abrir Guardian Audio, iniciar a música e capturar A com falha e B com microfone aberto conforme o teste anterior. Copiar comparação. Uma lista de saídas disponíveis não equivale à rota efetiva do áudio de mídia.

## Limites
Não restaura autorização sem consentimento específico do usuário; a recuperação é assistida pelas configurações. Não promete impedir encerramentos do HyperOS, nem recuperar funcionamento interno de outros apps, nem corrigir Android Auto. Root, alterações de sistema, antivírus e limpeza seletiva não implementados nesta etapa. Não inclui ocultação de depuração ou de apps de segurança. O binário de debug precisa ser validado no aparelho antes de publicação estável.
