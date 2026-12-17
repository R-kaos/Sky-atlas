# ATLAS SKY 0.4 — Planejador de IA supervisionado

## Fluxo de confiança
1. Comandos locais conhecidos continuam offline.
2. Um comando desconhecido ou enviado por Interpretar com IA é apresentado integralmente para revisão.
3. Somente após tocar Enviar somente texto o Android envia a frase ao gateway HTTPS configurado.
4. O gateway autentica o token do cliente, limita solicitações e chama a OpenAI Responses API com JSON Schema estrito e store=false.
5. Servidor e Android só aceitam planos dos tipos open_app e none, com campos exatos action, app_name e reason.
6. A IA só sugere um app. Para localizá-lo, o usuário confirma a proposta. Depois escolhe um resultado e confirma novamente a abertura.
7. Somente o último clique do usuário invoca a Intent Android. Nunca há execução automática pela IA.

## Configuração necessária para usar a IA real
- Servidor próprio ou hospedagem com Python 3.11+ e acesso pago/configurado à OpenAI API.
- Chave OPENAI_API_KEY exclusivamente no ambiente do servidor; nunca no APK ou repositório.
- Token forte ATLAS_CLIENT_TOKEN com pelo menos 32 caracteres aleatórios no ambiente do servidor.
- OPENAI_MODEL com um modelo que suporte Structured Outputs com JSON Schema.
- Um domínio com HTTPS e certificado válido encaminhando a requisição ao serviço local 127.0.0.1:8787 através de um proxy reverso.

Com os três valores acima definidos no ambiente de implantação, execute desde a raiz do repositório:

    PYTHONPATH=backend python3 -m atlas_planner.server

O serviço escuta SOMENTE em 127.0.0.1. Para produção, configure TLS no proxy, limites e proteção contra abuso. Não exponha a porta 8787 diretamente.
Nenhum servidor foi implantado nesta etapa e nenhum segredo foi solicitado nesta conversa. Nunca publique tokens, chaves ou arquivos de configuração secretos no GitHub.

## Configuração Android
1. Abra o APK 0.4 e vá a Configurações > Configurar servidor de IA (HTTPS).
2. Informe a origem HTTPS de seu gateway (exemplo: https://atlas.seudominio.com). Não informe uma URL com caminho ou parâmetros.
3. Informe o token DE ACESSO AO GATEWAY, nunca uma chave da OpenAI.
4. Digite um comando natural, por exemplo: Você consegue iniciar o Chess.com pra mim?
5. Confirme o envio do texto. Revise a sugestão da IA, selecione o app instalado e confirme sua abertura.

URL e token do gateway ficam só na memória do processo Android nesta versão. Após encerrar o app, será preciso inseri-los novamente.
Não são enviados a IA: tela, quadros de vídeo, áudio, arquivos nem lista de aplicativos instalados. Somente o texto consentido é enviado.

## Contrato simples
Requisição: {"command":"Você pode abrir o Chess.com?"}
Resposta: {"action":"open_app","app_name":"Chess.com","reason":"Pedido de abertura."}
Ou: {"action":"none","app_name":"","reason":"Recurso não suportado nesta versão."}
Todo campo extra ou ação fora desta lista deve ser rejeitado pelo servidor e pelo cliente.

## Limites de implementação e validação
- A IA neste momento interpreta somente texto e propõe abertura de UM aplicativo; não é controle autônomo ou visão semântica.
- Não há conexão de modelo funcionando até que o gateway HTTPS seja implantado e configurado pelo responsável.
- Os testes automatizados do gateway usam um provedor simulado, não gastam tokens e não substituem um teste real da API.
- O Android mantém o sistema de confirmação da versão 0.3 e a captura local e separada da versão 0.2.
- Necessário teste em celular físico: token inválido, HTTPS, plano none, plano open_app, cancelamento, app ausente/ambíguo, rede indisponível e captura simultânea.

## Testes
Python: PYTHONPATH=backend python3 -m unittest discover -s backend/tests -v
Android: gradle :core:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug
Ambos são executados no GitHub Actions para entregar o APK de debug.

## Referências oficiais
- https://developers.openai.com/api/docs/guides/structured-outputs
- https://developers.openai.com/api/reference/resources/responses/methods/create
- https://developer.android.com/privacy-and-security/security-config
