# AGENTS.md — ATLAS SKY

## Objetivo
Construir um assistente multimodal Android com processamento visual contínuo e ações supervisionadas.

## Regras obrigatórias
- Kotlin idiomático; Compose para UI; funções pequenas e testáveis.
- Não afirmar que uma integração funciona sem testes reais.
- Solicitar consentimento antes de MediaProjection, microfone, acesso a arquivos ou serviços de acessibilidade.
- Exibir estado de gravação/captura e oferecer interrupção imediata.
- Nunca registrar telas sensíveis, senhas, tokens ou conteúdos privados em logs.
- Nunca armazenar chaves de API no app. Usar backend com autenticação e tokens efêmeros quando necessário.
- Proibir execução de ações ocultas, acesso a dados de outros apps sem autorização ou evasão de proteções.
- Testes unitários para o roteador e testes instrumentados para permissões e lifecycle.
- Antes de adicionar dependências, documentar versão, licença e motivo.
- Preservar o fluxo de vídeo com controle de latência e consumo de bateria, quando implementado.
- Não automatizar partidas competitivas de xadrez em desacordo com regras de fair play.

## Próximas fases
1. UI e roteador de comandos.
2. Abertura de apps por intents com confirmação contextual.
3. MediaProjection em foreground service com consentimento.
4. Pipeline de vídeo e visão local.
5. Backend de IA e áudio em streaming.
6. Planejamento de ações, verificação e memória.

## Preferência de colaboração do responsável pelo projeto
- Em mensagens de progresso que dependem de uma resposta do responsável para escolher o próximo passo, oferecer exatamente três opções de continuação, de forma clara e fácil de selecionar.
- No ChatGPT, apresentar essas opções como botões interativos quando o ambiente suportar. Esta é uma preferência de interação, não uma exigência de incluir botões dentro do aplicativo Android.
- Não interromper o desenvolvimento por decisões não essenciais; continuar com as escolhas técnicas seguras e documentar o que foi feito.

## Visão contínua v0.2
- MediaProjection deve iniciar apenas mediante consentimento do sistema Android.
- O serviço de primeiro plano deve exibir notificação com ação **Parar**.
- Qualquer revogação pelo usuário/sistema deve liberar ImageReader, VirtualDisplay e MediaProjection.
- O pipeline local deve usar acquireLatestImage com descarte de quadros antigos e limite de processamento.
- Nenhum pixel de tela deve sair do processo, ser gravado em disco ou enviado por rede nesta fase.
- Análise visual = porcentagem de alteração de luminância; não alegar reconhecimento sem motor semântico.
- Validar rotação, seleção de um único app, bloqueio, suspensão, notificações negadas e consumo de bateria em aparelho real.

## Abertura de aplicativos v0.3
- Consultar apenas atividades de launcher publicamente disponíveis e manter o princípio de visibilidade mínima no manifesto.
- Interpretar nomes de aplicativos localmente; não enviar a lista instalada a modelos de IA sem consentimento específico.
- Exigir confirmação explícita antes de qualquer `startActivity` em outro pacote.
- Se houver mais de um nome correspondente, apresentar os candidatos e seus pacotes para escolha.
- Se não houver resultados, se o usuário cancelar ou se o sistema bloquear, nenhuma abertura deve ser forçada.
- Não usar `QUERY_ALL_PACKAGES`, serviços de acessibilidade ou root para localizar e abrir apps nesta fase.

## Planejador de IA v0.4
- Nunca colocar OPENAI_API_KEY no APK, gradle.properties, repositório ou corpo de respostas do ChatGPT.
- Toda consulta de modelo deve ocorrer via HTTPS, servidor autenticado e com token fornecido pelo usuário e armazenado apenas em memória na v0.4.
- O pedido remoto envia somente texto após consentimento específico por solicitação; nenhum frame de vídeo, lista de apps, áudio ou arquivo é enviado.
- A saída da IA é apenas proposta (open_app ou none), com validação estrutural tanto no backend quanto no cliente.
- Exigir revisão da proposta, busca local do app e confirmação final separada antes de startActivity.
- Em erros, servidor desligado ou ausência de credenciais, manter comandos offline e nunca simular resposta de IA real.
- Não considerar gateway implantado sem infraestrutura e credenciais fornecidas, nem afirmar teste end-to-end sem chamada real autenticada.

## Regra financeira de produto (prioritária)
- O ATLAS SKY deve operar com R$ 0 de mensalidades e sem APIs pagas; preferir código aberto e serviços com plano Free sem ativar cobrança.
- Não registrar cartão, migrar para plano Paid, comprar domínio, habilitar faturamento automático nem criar recursos que gerem despesas sem autorização específica do usuário.
- O gateway padrão é Cloudflare Workers Free + Workers AI Free, com modelo Llama 3.3 compatível, por meio de env.AI.run e token de acesso secreto armazenado apenas na conta Cloudflare.
- Ao esgotar a franquia diária, a IA de nuvem falha fechada; roteamento local permanece disponível. Nunca prometermos IA ilimitada com custo zero.
- O provedor pago Python/OpenAI da v0.4 está descontinuado e não deve ser reintroduzido como dependência obrigatória.
- Manter validação da resposta de IA, consentimento para cada texto e confirmação antes de abrir aplicativos.

## Identidade e abertura v0.5
- Manter o símbolo orbital A, pontos estelares formando um globo inferior e uma estrela que desenha o A antes da transição azul/negro.
- Gerar animação no aparelho via Compose Canvas; não exigir arquivos de fontes externos, internet, vídeos ou serviços pagos.
- Oferecer botão Pular e respeitar preferência do sistema por animação reduzida/desligada.
- Não reiniciar a intro ao recriar a Activity, não interferir no MediaProjection nem no gateway de IA.
- Qualquer conclusão de animação deve entregar uma interface funcional, não apenas uma simulação de tela.
- Exigir teste de UI em Android real antes de afirmar qualidade visual/performance verificada.

## Direção visual Atlas 1.0 (17/12/2026)
- O documento `Atlas_Direcao_Visual.md` enviado pelo proprietário define a nova direção do produto. Os tokens e componentes da pasta app/design mapeiam sua especificação; o SVG fonte está em docs/visual-reference/atlas-mark.svg.
- Nova marca principal: A monolinear com órbita elíptica -29° e ponto de descoberta (malha 100×100); nome editorial Atlas, slogan “O conhecimento em movimento.” só na abertura/Sobre.
- Tema mineral escuro/claro/auto, geometria óptica e dock móvel de quatro itens devem manter proporções, toque mínimo e redução de movimento.
- A abertura narrativa do documento passa a ser padrão. A anterior Cosmic Genesis permanece disponível em Ajustes > Rever Cosmic Genesis, sem ser apagada.
- Não inventar chat real, streaming, arquivos, voz, multimodelo ou persistência: a UI só deve habilitar recursos integrados de fato. Comandos Android, visão autorizada e gateway Cloudflare seguem protegidos.
- Dock Liquid Glass: enquanto shader de refração não for auditado no hardware, usar fallback transparente com lente móvel, sem alegar refração física.
- Não usar design escolar, fontes proprietárias ou chaves no cliente, nem importar frameworks web para uma tela Compose.
- Não considerar concluído antes de CI + inspeção renderizada nativa nos tamanhos e temas pedidos, testes reais Android (incluindo IME, A11y, dispositivos lentos) e revisão de desktop no ambiente de suporte. Documentar pendências honestamente.
