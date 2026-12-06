# Modo Root opcional

Adicionar ao painel os modos Shizuku, Root (SU), ADB Wireless, ADB USB assistido e básico. Não remover modos existentes.

- Detectar disponibilidade e verificar autorização efetiva separadamente; para SU verificar identidade retornada por id -u após consentimento explícito. Não solicitar root automaticamente na abertura.
- Prever compatibilidade com Magisk, KernelSU e APatch, sujeita a testes reais. Não instalar root nem alterar bootloader.
- Mostrar estados indisponível, aguardando autorização, autorizado e conexão perdida.
- Usar privilégio mínimo; não alternar silenciosamente para root. Limitar operações a comandos estruturados e validados, sem execução arbitrária por IA.
- Proteger componentes críticos, exigir confirmação de operações destrutivas, preservar escolhas de acessibilidade do usuário e permitir revogar acesso.
- Explicar riscos e limitações de cada modo com orientação local acessível.
- Testar concessão, recusa, revogação, timeout e retorno ao modo básico, em dispositivos com e sem root. Não declarar compatibilidade sem testes.
