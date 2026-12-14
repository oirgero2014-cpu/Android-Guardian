# Guardian Audio 0.11.9 — retirada da sessão de microfone

Teste em campo: o Guardian 0.11.7/0.11.8 mostrava comunicação ativa, indicador
de microfone e Shizuku autorizado, mas o som do Android Auto permanecia mudo.
Rogério relatou interferência com a entrada de voz de outros aplicativos.
A sessão de voz, serviço, Activity de ativação e comando aShell correspondente
foram removidos; o APK não declara RECORD_AUDIO ou FOREGROUND_SERVICE_MICROPHONE.
O bloco rápido abre apenas a consulta do Guardian Audio.

Diagnóstico de mídia:
- Indicadores públicos (modo, volume, saída prevista para USAGE_MEDIA, saídas
  disponíveis e dispositivo de comunicação). A previsão não prova a rota física
  de mídia do Android Auto.
- Shizuku ADB consulta somente `dumpsys -t 5 audio`. Um seletor devolve campos
  limitados de STREAM_MUSIC e modo de áudio, ocultando endereços Bluetooth.
  Não executa comandos de mudança de roteamento, foco, modo, volume ou Bluetooth.
- Comparar A (carro conectado e mudo) e B (carro conectado e som presente), usando
  os indicadores locais e Shizuku quando autorizado. Capturas são texto local,
  sem gravação, e não iniciam microfone. Histórico antigo separado.
- Atalho para configurações do Android Auto, sem reiniciar conexão automaticamente.

A correção da falha de mídia ainda não está comprovada. O microfone compartilhado
não pode ser reservado ao Android Auto por um app comum. Não tentar contornar
o gerenciamento de entradas do Android. Fazer o próximo teste estacionado,
confirmar que o Guardian já não aparece entre os aplicativos com microfone ativo,
e comparar os diagnósticos A/B para localizar o que muda na rota.
