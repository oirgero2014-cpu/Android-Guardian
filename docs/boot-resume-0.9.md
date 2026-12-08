# Guardian Watch 0.9.0-dev — retomada após reinicialização

- Atualização não ativa a retomada por padrão. Abra o Watch, inicie o monitoramento e marque explicitamente a opção de retomada automática.
- Após desbloqueio e recebimento de BOOT_COMPLETED, o receptor solicita o serviço visível specialUse, somente se a preferência e notificações permitirem. Não inicia antes do desbloqueio nem contorna encerramento forçado ou restrições do fabricante.
- Sem Shizuku autorizado, consulta apenas Settings.Secure e a API de acessibilidade. O relatório separa observações básicas de consultas avançadas; ausência de evidência não é falha.
- A chegada do binder do Shizuku aciona nova consulta avançada se autorizado e o monitor estiver em modo básico; a tentativa periódica também permanece disponível. Não solicita autorização em segundo plano.
- Parar pelo app ou pela notificação desabilita a retomada. Existe também controle separado para revogar a retomada sem parar a sessão atual.
- Nenhum wake lock, alarme exato, alteração de permissões ou tentativa de contornar force-stop foi adicionado.

## Validação no aparelho (pendente)
1. Atualizar mantendo a assinatura anterior; confirmar que retomada começa desativada.
2. Iniciar com opção marcada. Reiniciar normalmente e desbloquear, sem abrir o Guardian. Confirmar notificação e serviço em execução.
3. Com Shizuku indisponível, verificar modo básico. Iniciar Shizuku e verificar transição para consulta avançada sem reabrir Guardian, se a autorização ainda for válida.
4. Parar pelo botão da notificação, reiniciar e confirmar ausência de serviço.
5. Repetir teste com opção desmarcada e com notificações revogadas. Não interpretar o resultado como garantia de continuidade durante Doze.
6. Comparar bateria e latência com 0.8 usando sessões e condições semelhantes.
