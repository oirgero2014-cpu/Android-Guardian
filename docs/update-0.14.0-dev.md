# Guardian 0.14.0-dev — etapas de manutenção e idiomas
Base: 0.13.0-dev. APK debug isolada (`org.androidguardian.app.test0140`) para não sobrescrever a instalação anterior.

- **Idiomas**: 20 opções na seleção do globo, incluindo português europeu, espanhol latino-americano, francês, alemão, italiano, russo, chinês simplificado, japonês, coreano, hindi, árabe, indonésio, turco, vietnamita, tailandês, polonês e ucraniano. Tradução inicial apenas da navegação, temas e busca, com partes legadas em português. Novos idiomas necessitam revisão linguística, inclusive do layout RTL. Operações vermelhas confirmadas pelo Guardian ficam bloqueadas em idiomas de navegação não portugueses enquanto os avisos não estiverem traduzidos/revisados.
- **Cleaner**: busca automática, não recursiva, de candidatos .tmp, .temp e .apk na pasta concedida pelo seletor Android, até 500 entradas. Não acessa cache de outros apps. Nada pré-marcado. Exige marcação individual, aviso vermelho e consentimento para exclusão. Compara nome/tamanho/data novamente antes de excluir. Provedor de arquivos pode ter arquivos em nuvem; revalidação de metadados não é garantia absoluta contra mudanças concorrentes.
- **Análise APK**: calcula SHA-256, consulta pacote, versão, permissões e impressões de certificados disponíveis no Android; permite comparar hash fornecido pelo usuário. Não instala nem executa o APK analisado. Limite de 128 MiB, cópia temporária no cache privado, removida ao terminar quando possível. Não é um motor de detecção de malware; não oferece veredito seguro/inseguro. Uma fonte de inteligência de ameaças confiável e validação são pendentes.
- **Assistente**: busca local de orientações de segurança, por regras do app. Não usa IA generativa, internet ou comandos automáticos.
- **Aparência**: novas telas com painéis nativos translúcidos, respeitando os três temas principais e o ajuste de animação do Android.

## Testes manuais antes de publicar
1. Instalar ao lado de 0.13.0, testar navegação e alternar idiomas, especialmente árabe e textos longos; verificar persistência de tema.
2. Montar uma pasta de teste com cópias descartáveis .tmp, .apk e foto/documento. Confirmar que foto/documento não aparecem; botão de exclusão inativo até seleção, confirmação vermelha exige marcação. Cancelar primeiro. Só depois excluir uma cópia descartável; conferir o resultado no gerenciador de arquivos.
3. Selecionar um APK conhecido. Conferir SHA-256 por uma ferramenta independente, testar comparação igual/diferente; selecionar um arquivo inválido para testar ausência de veredito.
4. Pesquisar "bateria", "dados", "permissões" no assistente e confirmar que nenhum comando é disparado.
5. Retestar monitoramento, bateria e áudio, sem alterar permissões protegidas.
