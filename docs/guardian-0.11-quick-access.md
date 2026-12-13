# Android Guardian 0.11.0-dev — controle local e atalhos

Base: versão 0.10.0-dev (vigilância selecionada, Guardian Audio e Guardian Manager). Mantém a identidade visual própria do Android Guardian.

## Controle local Shizuku
O botão "Usar Shizuku / Shizuku-Next" na central de módulos salva a escolha no perfil. Desativar interrompe novas consultas avançadas do Guardian e invalida resultados pendentes; a vigilância de autorizações de acessibilidade continua no modo básico enquanto o monitor estiver ativo. Uma RPC que já iniciou pode precisar terminar ou ser cancelada pelo desligamento do UserService; o resultado antigo é descartado. O botão não desliga o servidor global, não modifica ADB, não oculta aplicativos e não revoga autorização do Shizuku. Ao reativar, continuam valendo a disponibilidade do servidor e a autorização concedida pelo usuário. A preferência padrão para instalações anteriores preserva o modo avançado já existente.

## Acessos rápidos
A central mostra até quatro atalhos escolhidos, com opção para abrir todos e editar. A seleção consulta atividades de lançamento disponíveis no perfil atual, busca nome/pacote sem distinção de maiúsculas ou acentos, permite selecionar/desmarcar itens individuais ou resultados da busca e guarda os identificadores localmente. Um aplicativo indisponível continua removível. A abertura usa o Intent oficial do aplicativo; não altera sua configuração nem concede privilégios. Apps sem atividade de lançamento continuam disponíveis no Guardian Manager conforme visibilidade do Android, não como atalhos de abertura.

## Roteiro para teste físico
1. Abra a central e confirme o estado real do Shizuku (conectado/autorizado, indisponível, não autorizado ou pausado).
2. Inicie Guardian Watch e, se permitido pelo servidor v13+ em ADB no usuário principal, execute uma consulta avançada.
3. Pause o uso do Shizuku na central. A última leitura avançada não deve ser apresentada como atual. Confirme que a vigilância básica continua e que outros apps que usam Shizuku não foram desativados.
4. Reabra o Guardian e confirme que o interruptor permaneceu pausado. Reative e confirme nova consulta avançada ou mensagem honesta de indisponibilidade.
5. Em Acessos rápidos, selecione dois apps comuns, pesquise por um terceiro, marque/desmarque somente os resultados e confirme que itens ocultos não mudaram.
6. Volte à central, abra um atalho, retorne, remova um deles e reabra o Guardian para confirmar a persistência.
7. Se houver aplicativo desinstalado, confirme que o atalho informa indisponibilidade e permite remoção.

A versão é experimental. Testes de lógica e verificação de compilação não demonstram por si só que a integração funcione no POCO X6 Pro real.

## 0.11.1 — diagnóstico com Segundo Espaço
O relatório de campo de 13/12/2026 mostrou dois blocos Enabled/Binding/Crashed no POCO com HyperOS 3.0.10.0; dois serviços do primeiro bloco permaneciam habilitados e falhos. Também mostrou o encerramento do Guardian com descrição SwipeUpClean. O seletor agora identifica o bloco explicitamente rotulado do usuário principal (ID 0), quando este é o usuário ativo; ignora blocos de outros perfis, rejeita cabeçalhos/identidades ambíguas e preserva o formato legado de bloco único. A separação foi baseada na estrutura documentada pelo código AOSP e testada com uma reconstrução do relatório do POCO, pois os cabeçalhos completos não foram incluídos na amostra. O Guardian Watch também exibe os últimos encerramentos do próprio aplicativo informados pela API pública Android, sem Shizuku. O sistema ainda pode encerrar o monitor; isso não é uma proteção contra SwipeUpClean.
