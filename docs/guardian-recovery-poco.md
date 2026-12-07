# Guardian Recovery — primeiro ciclo de campo

Em 7 de dezembro de 2026, no POCO X6 Pro (Android 16 / HyperOS), foram observados oito componentes habilitados, sete serviços vinculados por rótulo e uma falha explícita de Mitigator/Gator. O último encerramento registrado do processo era OTHER KILLS BY SYSTEM, descrição OneKeyClean, em 6 de dezembro. A causa de cada tentativa de reconexão malsucedida não ficou estabelecida.

A inicialização direta da atividade recuperou o processo, mas não o vínculo; a reconexão seletiva autorizada pelo usuário via aShell foi seguida de oito serviços vinculados e Crashed services vazio. Isso comprova uma recuperação pontual nesse aparelho, não uma garantia universal nem funcionamento completo de cada serviço.

## Entrega experimental 0.2
- Unir componentes habilitados na configuração do sistema, serviços reportados pela API e lista instalada, normalizando nomes abreviados.
- Diagnóstico explícito via Shizuku (ADB, usuário principal, servidor v13+); apenas seções de componentes habilitados, em conexão e com falha são devolvidas à interface. Não armazenar dump completo, janelas ou conteúdo.
- Não inferir falhas pela ausência na API nem vínculos por rótulos. Formatos incompletos, erros e múltiplas seções são desconhecidos.
- Histórico local limitado às últimas 20 consultas avançadas; pode ser limpo.
- Recuperação assistida por configurações do Android, com confirmação do usuário. Nenhuma escrita privilegiada de permissões nesta etapa.
- Testes de regressão do parser com a estrutura observada no HyperOS.

## Próximos marcos
Validar APK no aparelho, autorização Shizuku-Next, contagem (inclusive serviços sem feedback), falha e retorno, usuários secundários e fabricantes variados. Investigar identificação de componentes vinculados sem adivinhar por rótulos. Só após isso avaliar reconexão seletiva automatizada com consentimento individual, proteção contra alterações concorrentes, revogação intencional, interrupção no meio da operação e tentativas limitadas. Avaliar notificação e monitoramento em segundo plano com as restrições da plataforma. Não ocultar permissões de aplicativos de segurança nem prometer que o sistema não encerrará processos.

## Validação no aparelho — versão 0.2.0-dev, 07/12/2026

Vídeo de campo de 56 segundos, às 18h29 (horário de Brasília), no POCO X6 Pro:
- Aplicativo abriu e exibiu 8 componentes habilitados e 8 reportados pela API.
- Consulta avançada via Shizuku terminou às 18:29:41, sem falhas registradas no histórico local.
- Acesso às configurações de acessibilidade e retorno ao aplicativo funcionaram.
- Histórico local apresentou a consulta efetuada; os itens Gator, Shizuku-Next, Smart Launcher Gestures, Volume++ e Circle To Search aparecem na lista.
- Nenhum travamento visível na gravação.

Resultado: validação positiva da consulta básica e da consulta Shizuku nesse aparelho. A contagem convergiu nesta amostra; isso não comprova saúde funcional individual, monitoramento contínuo, detecção de uma nova falha pelo APK nem recuperação automática. Próximo teste: aguardar uma falha natural, executar diagnóstico e verificar identificação e recuperação assistida sem desabilitar outros serviços.
