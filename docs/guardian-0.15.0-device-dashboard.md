# Android Guardian 0.15.0-dev — central de saúde
APK experimental isolada: org.androidguardian.app.test0150. A tela de módulos incorpora a nova central de saúde, inspirada na ideia de Rogério, sem copiar a interface do aplicativo de referência.
- Memória RAM estimada em uso = total acessível ao kernel menos memória disponível. Pode diferir do anúncio de capacidade física.
- Bateria: nível, temperatura e tensão informados pelo sistema, com atalho para o painel detalhado.
- Processador: identificação SOC e núcleos disponíveis ao processo. Estado térmico do aparelho, quando reportado. Não simula uso de CPU, frequência ou temperatura dos núcleos.
- Armazenamento: capacidade e espaço disponível no volume onde os dados do Guardian estão armazenados, não capacidade comercial nem agregação de todos os volumes.
- Leituras a cada três segundos enquanto a tela principal está em primeiro plano com foco; sem serviço adicional, novas permissões ou coleta remota. Indicadores da barra respeitam animações do sistema.
- Atalhos para Cleaner e triagem APK. Cleaner informa entradas examinadas, candidatos, tamanhos e seleção individual; mantém confirmação vermelha e revalidação. Não apaga automaticamente nem acessa pastas privadas de terceiros. Triagem APK ainda não constitui antivírus.
- Diagnóstico de recursos: presença informada pelo Android, sem ativar microfone, câmera ou sensores. Não equivale a testes físicos de funcionamento.
- Temas verde, preto e claro; painel em português, inglês e espanhol com fallback dos outros idiomas para inglês. Tela de diagnóstico e avisos legados continuam em português.
- Busca no rodapé mantida, incluindo diagnóstico. A autorização Shizuku e o monitoramento preexistentes não são alterados pelo painel.

## Teste físico pendente
1. Instalar sem remover a versão anterior. Abrir a central e comparar as leituras com Configurações do POCO. Verificar os três temas, textos grandes, idioma e tela apagada/retorno.
2. Abrir detalhes da bateria, Cleaner, triagem APK e diagnóstico. Conferir que o Cleaner não marca/apaga nada automaticamente, cancelar a confirmação, testar apenas cópias descartáveis.
3. Verificar ausência de ativação do microfone no novo painel e no inventário de diagnóstico.
4. Retestar navegação, vigia, serviços, áudio e acesso Shizuku. A versão ainda não é oficial nem validada no aparelho.
