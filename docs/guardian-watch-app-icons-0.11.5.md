# Guardian Watch 0.11.5-dev — identificação visual
Solicitação de Rogério a partir do vídeo da lista de serviços de acessibilidade (Shizuku-Next,
Smart Launcher, AppVolMgr, Baxa e outros).
Os cartões do Watch mostram agora o ícone nativo (60 dp de área, 52 dp de imagem),
nome em destaque e nome do serviço quando diferente. O indicador colorido acompanha a descrição
textual já existente, preservando as distinções entre API, conexão não confirmada e falha.
A identidade do Guardian mantém o verde e fundo escuro. O cartão de conexão avançada também usa
o ícone nativo do Shizuku instalado. Se o aplicativo não oferecer um ícone, usa-se o padrão Android.
Os ícones são obtidos localmente com cache limitado, trabalho fora da thread da interface e
descarte quando a Activity é encerrada. A lógica da vigilância, seleção de permissões, histórico,
diagnóstico Shizuku, Manager e Guardian Audio não mudou.

## Testar no aparelho
- Conferir ícones e nomes no Watch (Shizuku-Next, Smart Launcher, CircleAI, AppVolMgr).
- Alternar filtros e refazer diagnóstico, confirmar ícones e estados correspondentes.
- Marcar/desmarcar uma autorização de vigilância; confirmar que não altera permissões do sistema.
- Verificar o cartão Conexão avançada, e ampliar fontes para conferir quebra de texto.
- Confirmar que o Manager e os botões Guardian Audio continuam disponíveis.
