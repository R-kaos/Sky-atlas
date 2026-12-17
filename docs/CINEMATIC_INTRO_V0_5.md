# ATLAS SKY 0.5 — Cosmic Genesis / abertura cinematográfica

## Direção aprovada
Abertura inspirada num céu noturno, sem personagens ou assets externos:
1. **0–0,35 s:** fundo totalmente preto.
2. **0,35–1,4 s:** pequenas estrelas aparecem.
3. **1,4–3,05 s:** estrelas migram até formar um globo pontilhado no horizonte inferior.
4. **3,05–4 s:** o globo se dispersa; uma estrela em destaque viaja até o símbolo.
5. **4–5,7 s:** essa estrela desenha o **A** geométrico. Primeiro a perna esquerda, depois a direita; em seguida, muda de posição sem traço indevido e desenha a barra.
6. **5,7–6,3 s:** aparece um anel orbital e o brilho azul/violeta da galáxia.
7. **6,3–7,2 s:** assinatura ATLAS SKY / “INTELIGÊNCIA ALÉM DO HORIZONTE”, antes da interface principal.

A cena é feita em **Jetpack Compose Canvas**. Não requer internet, imagem remota, player de vídeo, bibliotecas de animação de terceiros nem serviços pagos. O símbolo é representado também por um recurso `VectorDrawable` e um ícone adaptativo Android.

## Comportamento funcional
- A abertura ocorre no início frio do aplicativo.
- O botão **Pular abertura** a encerra imediatamente e entrega a tela principal.
- O botão Voltar durante a entrada também finaliza a entrada, sem fechar o aplicativo.
- Se a escala de duração de animação do sistema estiver em 0, a abertura é pulada automaticamente em respeito à preferência de movimento reduzido do dispositivo.
- Rotação/recriação da Activity não reinicia a entrada; o novo `MainActivity` entra na tela principal.
- A assinatura visual aparece na home após a animação.
- Captura MediaProjection, abertura confirmada de apps e gateway gratuito permanecem inalterados.

## Detalhes técnicos
- `core/IntroTimeline.kt`: estágios, interpolação, caminho da estrela, regras testáveis.
- `app/intro/AtlasIntro.kt`: renderização por Canvas com 175 estrelas determinísticas, grade esférica pontilhada e caminho progressivo do logo.
- `drawable/ic_atlas_foreground.xml`: símbolo orbital vetorial reutilizado no app.
- `mipmap-anydpi-v26/ic_launcher.xml`: ícone adaptativo Android.
- `values-v31/styles.xml`: splash do sistema Android 12+ em preto, evitando flash branco antes do Canvas.

## Limites e testes
- Visualização e temporização são algoritmos executados no aplicativo; a animação requer verificação real em celular para confirmar desempenho e proporções.
- Testes unitários cobrem estágio, progressão, término, desenho da letra e redução de movimento.
- CI compila APK e executa testes. Não há teste automatizado em emulador, avaliação de FPS ou verificação visual por captura nesta versão.
- Em Android 12+, o sistema pode mostrar sua Splash Screen nativa por um instante antes da renderização personalizada; o tema preto a mantém visualmente consistente.
- Testes manuais: lançamento frio, toque Pular, Voltar, rotação, configuração Desativar animações, celulares estreitos, tema do sistema e repetição após fechar/reabrir.
- Não há alteração de dados, credenciais, permissões de tela ou chamadas de API durante a introdução.
