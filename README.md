# ATLAS SKY

Assistente Android multimodal, desenvolvido em Kotlin e Jetpack Compose. Orientação: custo de serviço R$ 0, sujeito a limites de cotas grátis.

## Estado atual
**0.6.0 (branch de revisão) — direção visual Atlas 1.0 em Jetpack Compose, preservando as funções existentes e o gateway Cloudflare Free.** O app mantém captura visual local, abertura confirmada de aplicativos e interpretação de comandos naturais com prévia/consentimento. O gateway **gratuito padrão** está em `cloudflare-worker/` e usa o modelo Llama 3.3 hospedado no Workers AI. O Android não possui segredo de API embutido; é necessário publicar seu próprio Worker e configurar o token da sessão. **Sem Worker implantado, não há chamadas reais de IA; comandos locais continuam funcionando.**

**Regra do projeto:** não usar planos pagos, não ativar cobrança e, quando a cota gratuita for atingida, interromper chamadas de nuvem. O nível grátis não garante capacidade ilimitada nem permanência comercial das condições.

## Começar
1. Abra este repositório no Android Studio.
2. Instale Android SDK 35 e JDK 17.
3. Sincronize o Gradle e execute o módulo `app` em um dispositivo Android (API 26+).
4. O CI usa Gradle 8.10.2 para executar os testes e gerar o APK de depuração. O Gradle Wrapper ainda não está versionado. Consulte [docs/BUILD.md](docs/BUILD.md).

## Princípios
- Permissão explícita para observação ou ações no dispositivo.
- Indicador visível de sessão e botão de parada.
- Nenhum segredo embutido no APK ou repositório.
- Sem automação oculta, bypass de permissões ou coleta de credenciais.
- Análise **semântica** por IA, voz, interação dentro de outros apps e transmissão de vídeo são **etapas futuras**. A captura de quadros e a análise local de mudanças estão implementadas.

## Arquitetura
`app`: interface e ciclo de vida Android.
`core`: interpretação local e roteamento seguro de comandos.
`docs`: especificações e decisões.

## Design
Direção mestre recebida: Atlas_Direcao_Visual.md e Atlas_Prototipo.html (17/12/2026). Novo design nativo em app/design: temas mineral claro/escuro/auto, marca vetorial exata, splash narrativa, compositor, navegação adaptativa e dock com lente móvel. Refração física permanece pendente de validação GPU. Veja docs/VISUAL_TRANSFER_0_6.md.

## Compilação automática
O [GitHub Actions](https://github.com/R-kaos/Sky-atlas/actions) executa testes e tenta gerar `atlas-sky-debug-apk` a cada atualização da branch `main`. O resultado de uma execução deve ser conferido antes de considerar o APK compilado.

## Como testar a visão contínua
1. Instale o APK de depuração da compilação atual.
2. Abra **Início → Iniciar visão contínua** (ou digite `analisar tela`).
3. Se solicitado, autorize notificações; em seguida, confirme o compartilhamento pelo diálogo do Android.
4. Confira os contadores de quadros e alterações, alternando entre telas ou apps autorizados.
5. Toque **PARAR CAPTURA** ou **Parar visão** na notificação.

Veja [docs/VISION_V0_2.md](docs/VISION_V0_2.md) para limitações, privacidade e testes em aparelho real.

## Como abrir aplicativos
1. Na tela **Início**, digite `abrir Chess.com` ou toque em **Abrir aplicativo** e complete o comando.
2. Se houver vários resultados, escolha o aplicativo correto.
3. Confira o nome e o pacote exibidos e toque **Abrir aplicativo** para confirmar.
4. Se não quiser abrir, toque em **Cancelar**. Nenhum app será aberto automaticamente.

O catálogo usa `PackageManager` com visibilidade limitada a apps que anunciam uma atividade LAUNCHER. Não requer `QUERY_ALL_PACKAGES`.

Leia [docs/APP_LAUNCHER_V0_3.md](docs/APP_LAUNCHER_V0_3.md) para especificações, limitações e testes em aparelho real.

## IA gratuita (padrão do projeto)
O servidor de IA **sem custo obrigatório** é o [Cloudflare Workers AI](https://developers.cloudflare.com/workers-ai/). Consulte [cloudflare-worker/README.md](cloudflare-worker/README.md) para configurar o plano Free e publicar o gateway sob um endereço `.workers.dev` sem comprar domínio.

A versão atual do Android já fala o mesmo protocolo `/v1/plan`: em **Configurações**, forneça o endereço HTTPS gerado e o token privado do Worker. Não envie telas, lista de apps ou arquivos. O usuário revisa o envio de texto, a proposta da IA e confirma a abertura no dispositivo.

Este projeto não depende mais de uma conta paga da OpenAI ou servidor Python próprio para a rota padrão de IA. Nenhuma conta ou infraestrutura Cloudflare foi configurada automaticamente.


## Abertura Cosmic Genesis (v0.5)
Na inicialização fria, o ATLAS SKY começa em preto, mostra estrelas que formam um globo no horizonte inferior, dispersa-as e deixa uma estrela desenhar progressivamente a letra **A**. A identidade orbital aparece sobre uma galáxia azul e preta antes da home. É uma animação Canvas local, sem internet ou custos de API.

Use **Pular abertura** para ir direto à home. O dispositivo pode omitir a animação se o usuário desabilitar as animações do Android. A logo orbital também é o ícone adaptativo do aplicativo. Veja [docs/CINEMATIC_INTRO_V0_5.md](docs/CINEMATIC_INTRO_V0_5.md).

Esta mudança **não implanta** o gateway Cloudflare nem altera a necessidade de consentimento para visão e ações do Android.

## Visual Atlas 1.0 — fase de implementação
- Nova abertura narrativa (aprox. 3,35s) seguindo o documento visual; a anterior Cosmic Genesis permanece acessível em Ajustes.
- Mobile: quatro seções Atlas, Conversas, Biblioteca, Ajustes e dock transparente de lente deslizante; desktop/large-window: sidebar com as mesmas rotas.
- Comandos reais continuam usando CommandRouter, AppLaunchDialogs, MediaProjection e AiPlannerFeature.
- Histórico, biblioteca e respostas do painel são **temporários em memória**, não um backend de chat. Não afirmamos persistência nem IA multimodelo.
- Testes de compilar/código não substituem inspeção do app em dispositivo Android e desktop. O Pull Request não será integrado à main antes de revisão de qualidade.
