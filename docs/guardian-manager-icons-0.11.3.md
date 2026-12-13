# Guardian Manager: ícones dos aplicativos (0.11.3-dev)

Pedido do Rogério em 13/12/2026, a partir do vídeo do Guardian Manager mostrando 562 itens visíveis.
Cada linha passa a mostrar o ícone real fornecido pelo Android, nome/tipo (Sistema ou Usuário) e pacote.
A consulta, busca, contagem e toque para abrir configurações oficiais continuam iguais.
Sem baixar imagens, sem nova permissão e sem enviar dados. Pacotes de sistema sem ícone específico
mostram o ícone padrão do Android. Os ícones são carregados em segundo plano conforme as linhas
ficam visíveis, com cache limitado a 6 MiB e descarte ao fechar a lista. A verificação de pacote ao
aplicar o resultado evita troca de ícones nas linhas reutilizadas durante a rolagem.

## Testes físicos
- Abrir Guardian Manager: comparar ícones de apps conhecidos e pacotes do sistema.
- Pesquisar por nome e pacote, rolar rapidamente, limpar a busca: ícone e linha devem corresponder.
- Abrir as configurações de um app por toque; confirmar que continua correto.
- Fechar a lista imediatamente durante o carregamento e reabri-la.
- Verificar legibilidade com fonte ampliada e confirmar Guardian Audio/Watch continuam disponíveis.
