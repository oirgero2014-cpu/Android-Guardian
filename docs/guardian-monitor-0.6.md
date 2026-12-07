# Guardian 0.6.0-dev
Resultado anterior: 533 s sem leitura válida em teste POCO de 873 s. A versão 0.6 tenta antecipar a próxima leitura quando o aparelho volta ao estado interativo (ACTION_SCREEN_ON registrado durante sessão ativa) ou quando a atividade é retomada. Apenas se houve pelo menos 60 s desde última tentativa, sem outra consulta em andamento. Cancela o tick pendente para evitar duplicação. Não inicia monitor se parado, não desperta o aparelho, não usa alarmes exatos nem wake locks. Não garante cadência durante suspensão. Relatório inclui quantidade de consultas antecipadas ao despertar/retornar.

Guardian Battery inicial: consulta pontual de carga, estado de carregamento, temperatura informada pelo Android, economia de bateria. Sem ajuste automático, sem diagnóstico de saúde e sem medição de consumo individual. A tela identifica versão e módulos planejados.

Teste de campo: repetir repouso de 10 min e observar primeira leitura após despertar, relatório e contagem de retomadas; abrir Guardian Battery e comparar carga com sistema. Validar parada e ausência de reinício automático.
