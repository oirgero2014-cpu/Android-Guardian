# Pesquisa e inventário de aplicativos

- Consultar PackageManager.getInstalledApplications/getInstalledPackages, não apenas atividades launcher.
- Avaliar QUERY_ALL_PACKAGES para a finalidade central de gerenciamento; documentar restrições de distribuição e privacidade. Sem visibilidade ampla, indicar inventário parcial.
- Com Shizuku/ADB autorizado, consultar pm list packages --user ID e variantes -s, -3, -d, -u; distinguir desinstalados para o usuário dos instalados e não confundir perfis. Não prometer acesso universal.
- Buscar nome localizado e identificador de pacote, sem distinção de maiúsculas/minúsculas; incluir apps sem ícone, desativados e componentes de sistema. Classificar por flags de sistema e atualização de sistema.
- Filtros Todos, Usuário, Sistema, Desativados e Removidos para usuário (quando detectáveis). Atualizar após mudanças de pacote e manualmente. Ordenar por nome, tamanho e data quando disponíveis.
- Exibir origem e limitações da consulta; proteger componentes essenciais; explicar riscos antes de operações.
- Testar pesquisa por nome e pacote, apps sem launcher, desativados, perfis, modo básico e privilegiado no Android 16 e outros aparelhos.
