# Android Guardian 0.9.2-dev — identidade visual

Versão experimental, código 11, baseada na 0.9.1-dev.

- Ícone original em vetor, escudo verde, monograma A.
- Tela inicial nativa do Android com fundo escuro, seguida de uma capa que permanece disponível para leitura e captura de tela até tocar em Entrar.
- Central de módulos com superfícies gradientes, bordas verdes suaves e texto de alto contraste; sem dependência de desfoque em tempo real.
- Watch em uma tela própria, Battery e Shield mantêm as consultas atuais; Recovery continua assistido. Cleaner, Manager e AI explicitamente marcados em desenvolvimento.
- Voltar do Watch retorna à central; voltar da central retorna à capa. A notificação do monitor abre diretamente o Watch.
- A capa não inicia monitoramento, solicita permissões, ativa retomada automática ou altera configurações do sistema.
- A política de retomada 0.9.1 permanece intacta; a validação do boot no POCO continua pendente.

## Teste de campo (quando houver disponibilidade)
1. Instalar atualização sem limpar dados. Conferir versão 0.9.2-dev.
2. Abrir pelo ícone: capa, Entrar, central e Voltar à capa. Testar tamanho de fonte e navegação.
3. Abrir cada módulo existente, conferir as consultas e voltar.
4. Se o monitor já estiver autorizado, conferir estado e tocar na notificação para abrir o Watch.
5. Retomar o roteiro de boot da versão 0.9.1 com consentimento explícito.
