# ATLAS SKY — Gateway 100% gratuito (Cloudflare Workers AI)

Este é o backend padrão do ATLAS SKY a partir da v0.4.1. Ele substitui a integração paga com a OpenAI por um Worker com modelo Llama 3.3, sem mensalidade obrigatória, dentro dos limites de uso do **Workers Free** e **Workers AI Free**.

## Limites e compromisso financeiro
- **Workers Free:** 100.000 requisições/dia, 10 ms de CPU por invocação, sujeito às condições do plano.
- **Workers AI Free:** 10.000 neurons/dia na conta. Neurons são unidades de consumo computacional, não quantidade de mensagens.
- Quando a franquia de IA acabar, o serviço deve responder erro e o cliente Android mantém comandos locais. **Não habilite Workers Paid nem faturamento automático.**
- Os termos, limites e modelos disponíveis podem mudar; portanto zero custo permanente e uso ilimitado não são garantidos.
- O modelo selecionado é `@cf/meta/llama-3.3-70b-instruct-fp8-fast` que suporta respostas em JSON e declara zero retenção de dados na documentação da Cloudflare.
- Somente texto autorizado é enviado à IA. Nenhuma captura de tela, arquivo, lista de aplicativos ou áudio é transmitido.

## Implantação no plano Free
1. Abra https://dash.cloudflare.com/ e configure uma conta **Workers Free**. Siga os requisitos e termos de idade aplicáveis; se a plataforma solicitar um responsável, não contorne a exigência.
2. Num computador com Node.js instalado, use o terminal na pasta `cloudflare-worker/` deste repositório.
3. Faça login na Cloudflare com `npx wrangler login`.
4. Gere de forma privada um token aleatório de 32 caracteres ou mais. Não coloque esse token em mensagens, commits, arquivos de texto ou screenshots.
5. Use `npx wrangler secret put ATLAS_CLIENT_TOKEN` e digite o token diretamente no prompt seguro.
6. Publique com `npx wrangler deploy`. Se a CLI solicitar a habilitação de um subdomínio gratuito `.workers.dev`, escolha esse recurso gratuito. **Não compre domínio nem habilite plano pago.**
7. Copie somente a URL HTTPS pública do Worker (sem caminho `/v1/plan`) para o ATLAS SKY em Configurações. Digite no aplicativo o mesmo token privado.

**Observação:** o Worker não depende de `OPENAI_API_KEY`, nem precisa hospedar um servidor Python ou manter o PC ligado. O bind `AI` está definido em `wrangler.toml`.

## Testar sem gastar cota
Execute `node --test tests/*.test.mjs` no diretório `cloudflare-worker/`. Os testes usam uma IA simulada e não fazem requisições à nuvem.

## Segurança e operação
- É obrigatório o cabeçalho `Authorization: Bearer <token>`; o token deve ser armazenado somente como Secret na Cloudflare e em memória do Android.
- As duas rotas aceitam apenas POST com JSON exato `{ "command": "texto" }`. A rota `/v1/plan` aceita até 240 caracteres em uma linha. A rota `/v1/chat` aceita até 1.800 caracteres e devolve `{ "answer": "texto" }`, sem executar ações ou guardar histórico. Um Worker publicado antes da 0.7 precisa ser atualizado para conversar.
- HTTP 429 sinaliza limitação quando identificável. HTTP 503 cobre indisponibilidade ou cota sem sinal explícito. O código não habilita faturamento nem identifica o plano da conta.
- Saídas de planejamento são filtradas para as únicas ações `open_app` ou `none` e limitadas aos campos `action`, `app_name`, `reason`.
- A IA NÃO abre aplicativos. O Android exige confirmação da proposta, escolha e confirmação final para abrir.
- Resposta inesperada, falha de rede ou franquia excedida resultam em erro; nenhuma ação é executada.
- Rate limiting simples por instância é apenas proteção adicional. A cota da Cloudflare é o bloqueio definitivo de consumo do plano gratuito.
- Como em qualquer serviço de nuvem, revise os termos e o tratamento de dados. Não envie informações sensíveis por comandos textuais.
- O projeto não está implantado na sua conta. A conexão com GitHub não autoriza automaticamente administrar recursos Cloudflare.

## Referências oficiais (consultadas em 17/12/2026)
- Workers AI Pricing: https://developers.cloudflare.com/workers-ai/platform/pricing/
- Workers Free Pricing: https://developers.cloudflare.com/workers/platform/pricing/
- Workers AI Bindings: https://developers.cloudflare.com/workers-ai/get-started/workers-wrangler/
- JSON mode (sem garantia de conformidade estrita, por isso validamos no código): https://developers.cloudflare.com/workers-ai/features/json-mode/
- Modelo Llama 3.3: https://developers.cloudflare.com/workers-ai/models/llama-3.3-70b-instruct-fp8-fast/
