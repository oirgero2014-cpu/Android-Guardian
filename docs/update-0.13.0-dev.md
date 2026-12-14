# Guardian 0.13.0-dev — interface e segurança
Base: código local da versão experimental 0.12.4 (inclui os testes opcionais de áudio). A instalação debug usa um identificador separado `org.androidguardian.app.test0130`, preservando as outras instalações.

## Implementação
- Rodapé fixo com cinco acessos; pesquisa de ferramentas e abertura do catálogo de apps com consulta preenchida.
- Globo para português, inglês e espanhol na capa e navegação; os diagnósticos, catálogo e avisos existentes ainda estão em português.
- Seletor de aparência da MainActivity: verde escuro, preto e branco translúcido. Os demais módulos ainda mantêm o próprio tema.
- Navegação principal com transições curtas quando animações do Android estiverem habilitadas.
- Guia de segurança local, determinístico, com informações por operação. Não é um modelo de IA generativa.
- Desabilitar apps e abrir tela de limpeza de dados exige confirmação explícita. A limpeza de cache e dados continua sendo executada pelo próprio Android, não pelo Guardian. As verificações de segurança existentes via Shizuku permanecem.
- Comparador local de SHA-256 e tamanho dos arquivos escolhidos pelo seletor do Android, incluindo fotos e documentos. Não concede acesso amplo, não exclui automaticamente e não envia dados. Limites de 80 arquivos, 128 MiB/arquivo e 512 MiB/consulta.
- Motor antivírus, limpeza de resíduos automática, fotos visualmente semelhantes, tradução integral e IA generativa ainda não disponíveis.

## Testes antes da distribuição
1. Instalar APK experimental ao lado da versão anterior, sem a desinstalar.
2. Conferir capa, rodapé, lupa, busca com acentos, abertura do catálogo com nome/pacote e retorno.
3. Alternar as 3 aparências e os 3 idiomas de navegação, fechar/reabrir e conferir legibilidade.
4. Abrir orientações verdes, amarelas e vermelhas. Confirmar que botão vermelho permanece bloqueado sem marcação. Cancelar sem realizar modificações.
5. Selecionar dois arquivos de teste idênticos e um diferente; verificar um grupo e ausência de exclusão.
6. Retestar monitoramento e permissões no POCO X6 Pro; autorizar Shizuku apenas se necessário.
7. Rodar teste opcional de áudio somente com consentimento e confirmar que encerra o microfone/foco ao parar.
