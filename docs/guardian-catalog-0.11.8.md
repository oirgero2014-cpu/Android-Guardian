# Guardian Manager e Autorizações de acessibilidade — 0.11.8-dev

Novo catálogo em tela cheia com cartões do Guardian, ícones, nome, tipo e pacote,
filtros Todos / Usuário / Sistema e pesquisa. No Manager, o X de seleção permanece
temporário; não concede permissões, fecha ou desinstala apps. Marcar visíveis,
limpar e mostrar somente marcados permanecem disponíveis.

O novo painel Autorizações está na central, Watch e Shield. Lista aplicativos
visíveis no perfil, inclusive aqueles sem serviço anunciado. O filtro "Somente
aplicativos com serviço" usa apenas a enumeração do Android; não deduz necessidade
de acessibilidade a partir do nome, categoria ou outras permissões. Aplicativos
com dois serviços exibem controles separados por componente. O estado configurado
é distinto da saúde/funcionamento do serviço.

O interruptor abre a confirmação e as configurações oficiais; tenta abrir o detalhe
do serviço via ação opcional AOSP e recorre à lista geral se a opção não estiver
disponível. Não grava Settings.Secure, não concede privilégios por Shizuku e não
contorna restrições do Android. Retornar à tela atualiza o inventário e o estado
reportado. Apps ausentes ou dados indisponíveis não são tratados como prova de
ausência de serviço nem de desativação.

Teste no POCO: abrir o painel, selecionar Usuário/Sistema, pesquisar um app com
serviço e outro sem, tocar o interruptor e cancelar a confirmação (estado não muda),
autorizar/desautorizar manualmente nas configurações e retornar; verificar mudança
real. Confirmar filtros e seleção X do Manager, lista extensa e rolagem.
