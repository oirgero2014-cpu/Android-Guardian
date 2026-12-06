# Guardian Cleaner — limpeza inteligente

Identificar APKs antigos, possíveis resíduos de apps desinstalados, arquivos temporários, pastas vazias, duplicatas por hash e arquivos grandes. Distinguir armazenamento de RAM. Não presumir que pastas desconhecidas ou APKs são descartáveis.

- Usar Storage Access Framework, MediaStore e APIs públicas conforme permissões; Shizuku, ADB e root opcionais, somente com autorização e capacidade verificadas. Respeitar armazenamento restrito e políticas de distribuição.
- Mostrar caminho, tamanho, categoria, evidência de associação ao pacote e incerteza. Conferir apps instalados e perfis acessíveis antes de classificar resíduos. Não excluir automaticamente dados de apps, mídia, backups, documentos ou arquivos de sistema.
- Revisão e confirmação explícita antes da exclusão; preferir lixeira quando disponível, explicar irreversibilidade. Proteger arquivos pessoais, serviços essenciais e Guardian. Evitar seguir links simbólicos e revalidar caminhos e arquivos antes de excluir.
- Cache de outros apps somente quando suportado; nunca substituir limpeza de cache por limpeza de dados. Não prometer acesso universal ou economia de RAM/bateria.
- Verificações periódicas opcionais, sem exclusão automática de arquivos pessoais; histórico local e explicações Guardian AI. Interface acessível com seleção individual e estimativa de espaço sem dupla contagem.
- Testar arquivos compartilhados, falsos positivos, duplicatas, APKs divididos, permissões negadas, perda de privilégios, falhas de exclusão e espaço realmente recuperado antes de publicar.
