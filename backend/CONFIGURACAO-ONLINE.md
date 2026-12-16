# Liberação online — Guardian 0.22.32-dev

## Google
- Preferência: um projeto Firebase autorizado do proprietário, sem Analytics. Habilitar o provedor Google no Firebase Authentication.
- Cadastrar exatamente `org.androidguardian.app.autocar92` (APK experimental paralela).
- Usar certificado de assinatura de teste estável, exclusivo do projeto. O certificado SHA-1/SHA-256 precisa ser cadastrado antes de baixar a configuração atualizada.
- O fluxo usa Credential Manager + Google ID token + Firebase Auth. O perfil só aparece como autenticado após o serviço retornar sessão; seleção local nunca é tratada como login.
- Abrir o Google Cloud/Firebase pelo painel autorizado, não coletar senhas na conversa. Guardar o arquivo de configuração e a chave de assinatura em segredos do GitHub, nunca no código.
- Segredos da CI: GUARDIAN_FIREBASE_CONFIG_B64, GUARDIAN_KEYSTORE_B64, GUARDIAN_STOREPASS, GUARDIAN_KEYPASS. Alias guardian. Usar keystore independente; não substituir assinatura das versões anteriores.
- Realizar login e sair num telefone de teste, com uma conta autorizada. Conferir cancelamento, offline, configuração incorreta, troca de conta e ausência de sincronização implícita.

## IA
- O cliente HTTPS e o proxy Python de IA já estão no repositório. Um serviço confiável precisa ser realmente provisionado; uma API do provedor com chave embutida no APK não é aceitável.
- Configurar o modelo, o segredo do provedor e o token de pareamento no painel da hospedagem. Não incluir chaves no GitHub, em mensagens ou no Android. O token de sessão do proxy é independente da chave do provedor; não é persistido.
- Só executar chamadas reais após autorização do proprietário para serviço e eventuais custos. Testar uma pergunta e uma segunda mensagem com contexto, verificar consentimento e erros.
- Não liberar APK antes de autenticação e resposta real verificadas. Os testes simulados não comprovam a disponibilidade do servidor.

A publicação da versão 0.22.32-dev continua explicitamente bloqueada no workflow.
