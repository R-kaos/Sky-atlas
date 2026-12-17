# ATLAS SKY 0.6 — Implementação da direção Atlas 1.0

Referências recebidas em 17/12/2026:
- Atlas_Direcao_Visual.md (documento mestre)
- Atlas_Prototipo.html (fonte visual/interativa)
- Atlas_Pacote_Visual.zip, contendo os arquivos anteriores e atlas-mark.svg
- docs/visual-reference/atlas-mark.svg: cópia da geometria da marca, sem fonte de terceiros

## Auditoria de arquitetura

Projeto original: Android Kotlin 2.0.21 + Jetpack Compose, minSdk 26, compile/target 35, Material3, Gradle 8.10.2. O design original HTML/CSS não é backend ou interface Android; para preservar permissão e ciclo de vida, a implementação usa componentes Compose.

Integrações preservadas: CommandRouter, AppLaunchDialogs com confirmação real para abrir apps, MediaProjection foreground service com parada, AiPlannerFeature com consentimento por comando, Cloudflare Free sob configuração opcional e sem credenciais em APK. Não existem APIs pagas nem voz/transcrição reais.

Bibliotecas: Compose, Android SDK e Material3 já presentes; nenhuma dependência nova foi adicionada. Após a auditoria foi localizado o repositório público `R-kaos/Codex-draw` (RKAOS Design Engine 0.7.0). Verificamos `design/atlas/nativo/Atlas.kt` e `design/geometria/README.md`: os exemplos são Compose, compatíveis com o stack; o padrão `AtlasToggle` foi adaptado para `design/AtlasControls.kt` com paleta própria e sem nova dependência. A fórmula de raios concêntricos foi incorporada ao core/testes. A galeria HTML/JS, os shaders da web e o motor FluidGlass não foram importados, porque não são diretamente executáveis no Compose nem foram auditados em hardware Android.

## Tradução para Android nativo

| Especificação | Arquivo / componente | Situação |
|---|---|---|
| Tokens semânticos mineral (escuro/claro/auto) | design/AtlasTheme.kt | implementado; configurações locais somente para tema/motion |
| A monolinear, órbita −29°, ponto (85,31) | design/AtlasBrandMark.kt, SVG e ícone adaptativo | implementado; conferir render por fabricante |
| Splash narrativa com traço e halos | design/AtlasSignatureIntro.kt | implementada; transição vetorial FLIP-like (não shared-element do sistema) |
| Manter Cosmic Genesis anterior | intro/AtlasIntro.kt e Ajustes | preservado como opção explícita |
| Cabeçalho desktop/mobile | design/AtlasChrome.kt | implementado |
| Sidebar de 264 dp, breakpoint 760 dp | design/AtlasChrome.kt | implementado em janelas Android largas |
| Dock Liquid Glass 67 dp, raio 36, inset 5, lente 29 | design/AtlasChrome.kt | fallback de transparência + lente móvel + seleção por gesto horizontal |
| Tempo da lente 360 ms, easing .22/.8/.2/1, escala 1.10 | design/AtlasChrome.kt | implementado |
| Hero editorial e sugestões (2 mobile/3 amplo) | design/AtlasPages.kt | implementado; preenche compositor, não envia |
| Compositor sólido, envio condicionado ao texto | design/AtlasComposer.kt | implementado |
| Conversas, Biblioteca, Ajustes | design/AtlasPages.kt | implementado na sessão; Switch de movimento adaptado de Codex-draw |
| Comandos locais e propostas de IA com revisão | design/AtlasAppScreen.kt → integrações existentes | preservado |
| Captura com consentimento/Parar em qualquer seção | design/AtlasAppScreen.kt → VisionSession | preservado |
| Voz, upload, pesquisa online | UI informa indisponibilidade | não fingir integração |
| Refração real por shader/FluidGlass | alternativa compatível a validar em GPU | **não implementado** |
| Compartilhamento nativo real entre intro/header | movimento de posição/escala FLIP-like | aproximação; teste visual pendente |

## Limites importantes

- O ATLAS SKY é atualmente um aplicativo Android. Janela larga e layout desktop são suportados em Compose, mas não foi criado um executável Windows/macOS/web nativo. Não alegar aplicação desktop instalada.
- O HTML original é um protótipo que simula respostas, pesquisa, voz e persistência local. Não copiamos esses mocks para produção. O histórico e a biblioteca desta atualização são efêmeros e o app identifica isso claramente.
- Nenhum pixel/vídeo capturado via MediaProjection sai da sessão; sem upload de telas.
- Sem chave de IA embutida; as funções de nuvem permanecem configuráveis mediante autorização.
- Sem fonte Inter obrigatória ou arquivos de fonte redistribuídos; Android usa fonte nativa.
- Refração física, blur real da cena sob a lente, arrasto contínuo e haptics exigem teste/implementação em GPU. O fallback é intencional, não equivalência ao motor original.
- O comportamento visual do HTML foi fotografado em 320, 390, 768 e 1440 px em ambas as paletas usando Chromium. Essas são verificações de **referência web**, não evidência do binário Android rodando.
- Este PR não pode ser considerado implementação concluída sem renderização nativa e testes reais (FPS, acessibilidade, teclado aberto, rotação, redução de movimento e segurança).

## Checklist de aceitação pendente

- [ ] Render Android 320dp/390dp e janelas de 768dp/1440dp ou emuladores equivalentes.
- [ ] Tema claro, escuro e auto sem flashes; contrate WCAG AA.
- [ ] Dock com teclado aberto, teclado físico, leitor de tela, fonte ampliada.
- [ ] Animação em dispositivo físico: 60fps quando suportado; entrada em ~3,35s; pular e rever.
- [ ] Medir sombras/gradientes, GPU e queda de FPS em aparelho modesto.
- [ ] Reconfirmar MediaProjection, botão Parar, abrir apps com confirmação e gateway HTTPS.
- [ ] Testar ruído/refração de shader apenas se houver motor auditado; manter fallback por padrão.
- [ ] Comparação final screenshots Android vs imagens HTML; documentar diferenças antes de mesclar na main.
