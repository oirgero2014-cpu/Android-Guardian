# Guardian Shield

Análise preventiva de APKs acessíveis, por seleção de arquivo, compartilhamento ou fluxo de instalação iniciado pelo Guardian. Não prometer interceptação universal de downloads ou instalações de outras lojas. Bloquear instalação iniciada pelo próprio Guardian quando houver ameaça crítica confirmada; em outros fluxos alertar e orientar cancelamento, conforme capacidades reais.

- Calcular SHA-256 localmente; verificar estrutura, assinatura e metadados do APK, permissões e reputação. Assinatura válida não garante segurança; permissões isoladas não provam malware.
- VirusTotal opcional, mediante consentimento para consultas externas, respeitando licença, limites e termos da API. Não enviar APKs automaticamente; envio de arquivo exige consentimento específico e explicação de compartilhamento. Não embutir chaves secretas no APK.
- Estados: ameaça detectada, suspeito, nenhuma ameaça conhecida, análise inconclusiva e não analisado. Nunca garantir ausência de malware. Tratar falsos positivos e resultados antigos.
- Preservar Play Protect e controles Android. Não remover apps ou arquivos automaticamente; oferecer ação explícita e segura. Sem vigilância invasiva de conteúdo de outros apps.
- Guardian AI explica evidências e limitações, sem inventar diagnósticos. Interface acessível, histórico local, opção de análise de apps instalados quando arquivos/metadados estiverem acessíveis.
- Testar APKs benignos e amostras de teste inofensivas, arquivos corrompidos, APKs divididos, falhas de rede, limites de API, privacidade e instalação por outras lojas. Não alegar eficácia antivírus sem validação independente.
