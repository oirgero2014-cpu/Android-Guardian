# Teste de campo 0.6.0-dev — POCO X6 Pro

Data: 2026-12-07, horário local do aparelho. Evidências: vídeos e capturas fornecidos pelo idealizador.

- Início: 19:36:58. Sessão em andamento com duração de 853 s, 4 consultas válidas, 0 indisponíveis, 0 válidas com aparelho não interativo, maior intervalo sem leitura válida 676 s, 0 consultas antecipadas ao despertar/retornar.
- Vídeo após o repouso mostra consultas às 19:48:15 e 19:49:15; captura mostra consulta às 19:50:26, 8 habilitados, 0 falhas registradas; API básica reporta 8/8. Não é teste funcional de cada serviço.
- Battery: início 23%, 37,0 °C; final 21%, 34,5 °C; descarregando, economia desativada. Não atribuir variação de carga ao Guardian.
- Comparação 0.5: 873 s, 5 válidas, 0 indisponíveis, 1 não interativa, maior intervalo 533 s. A cadência durante repouso não melhorou de forma demonstrada. Sobrevivência/retomada observadas; gatilho antecipado não comprovado. A contagem zero não distingue evento não entregue de tick normal já executado antes do gatilho, tentativa ocupada ou intervalo insuficiente.

Resultado: aprovação parcial. Próxima etapa recomendada: distinguir eventos de despertar/retorno recebidos, consultas iniciadas por origem e consultas normais já recentes, registrar latência observável após evento e manter política sem sobreposição. Não presumir continuidade em suspensão nem impor despertar periódico.