# Guardian Battery

Gerenciamento opcional por aplicativo após inatividade configurável (1, 3, 5, 10, 15, 30 minutos). Medir saída do primeiro plano com acesso de uso autorizado; não confundir ausência de interface com ausência de trabalho. Modo básico oferece orientação e configurações disponíveis; ações privilegiadas dependem de Shizuku, ADB ou root autorizados e capacidade verificada.

- Padrão desativado por aplicativo; preservar mensageiros, alarmes, chamadas, reprodução, navegação, VPN, acessibilidade, Guardian e conexões privilegiadas. Se não for possível verificar atividade importante, não encerrar automaticamente.
- Preferir restrições reversíveis quando suportadas; forçar parada é opção separada com consentimento explícito, pois pode impedir notificações, tarefas e reinício automático até abertura manual. Não usar encerramento indiscriminado ou prometer economia.
- Cancelar contagem ao retornar ao primeiro plano; revalidar imediatamente antes de agir. Evitar ciclos de encerramento e reinício. Permitir exceções, pausa e restauração de restrições aplicadas pelo Guardian.
- Integrar com Guardian Watch sem interromper serviços protegidos. Histórico local, notificações opcionais, explicações offline sobre consequências e limitações.
- Interface acessível com tempo configurável e seleção por aplicativo. Testar mensagens, chamadas, mídia, downloads, acessibilidade, reinício, Doze, perda de privilégios e medir consumo real antes de alegar economia. Não garantir execução exata em segundo plano.

## Painel de diagnóstico 0.11.6-dev

Primeira evolução de telemetria local: nível da bateria, estado, temperatura, tensão,
corrente instantânea/média, potência estimada na bateria (magnitude de V × I),
contador de carga restante, energia restante, fonte, tempo aproximado até a carga
completa, condição categórica, ciclos quando fornecidos e tecnologia. Leituras
atualizadas enquanto o painel tem foco; não inicia serviço nem altera configurações.
Propriedades ausentes são identificadas como indisponíveis. A capacidade nominal
e a capacidade máxima real não são inferidas por extrapolação da porcentagem;
saúde em porcentagem não é medida. Atalho para as configurações de economia.
Referência: https://developer.android.com/reference/android/os/BatteryManager
