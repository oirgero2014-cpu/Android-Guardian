# Serviço opcional de IA Guardian — ambiente de teste privado

O aplicativo aceita um servidor HTTPS de confiança, com protocolo Guardian (`POST /v1/guardian/chat`, JSON `{"messages":[{"role":"user","content":"..."}]}`, resposta `{"answer":"..."}`), ou um proxy compatível com Chat Completions/Responses. O aplicativo não contém a chave OpenAI e não se conecta diretamente à API do provedor.

Este exemplo de proxy Python usa Responses API, guarda a chave no ambiente do **servidor**, não registra mensagens, não inclui ferramentas de execução, exige token de pareamento privado e limita solicitações do teste. Não é um serviço público multiusuário.

1. Provisionar hospedagem de confiança com TLS, limites de requisição e tempo, e configurar proxy reverso HTTPS para 127.0.0.1:8080.
2. Configurar segredos no painel da hospedagem: `OPENAI_API_KEY`, `GUARDIAN_PAIRING_TOKEN` (aleatório, pelo menos 32 caracteres; não é a chave do provedor), e `GUARDIAN_MODEL` (modelo de texto autorizado na API). Definir limite de gastos e monitorar consumo no projeto.
3. Executar `python3 guardian_server.py` no diretório backend e verificar via HTTPS autorizado.
4. No Guardian, selecionar "Conectar IA", inserir a URL HTTPS do proxy, protocolo Guardian e token de sessão. O token não é persistido no celular; reintroduzir em nova sessão. Não enviar senhas ou dados pessoais no chat.
5. Antes de liberar a APK: validar resposta real do modelo, erros de autenticação, timeout, redirecionamentos, consentimento, navegação confirmada e funcionamento físico do Guardian Watch/AutoCAR.

Testes locais: `cd backend && python3 -m unittest -v`. Usam respostas simuladas, não fazem chamadas pagas. O limite em memória é apenas uma proteção experimental; configure controles de custo, autenticação e rate limiting no serviço de hospedagem.
