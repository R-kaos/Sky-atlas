# ATLAS SKY · Visão contínua v0.2

## O que funciona
1. Na tela **Início**, o usuário toca **Iniciar visão contínua** ou envia `analisar tela`.
2. Android solicita, quando necessário, permissão opcional para notificações e, obrigatoriamente, consentimento de compartilhamento de tela.
3. Somente após consentimento, o app inicia um foreground service de tipo `mediaProjection`.
4. O serviço cria **uma única** `MediaProjection` e `VirtualDisplay` por sessão; recebe um fluxo de quadros `RGBA_8888` por `ImageReader`.
5. A cada pelo menos 125 ms, usa a imagem mais recente, amostra uma grade 16 × 9 de luminância e calcula percentual de células alteradas. Outros quadros são descartados sem atraso acumulado.
6. A UI exibe contadores de quadros e porcentagem de alteração, sem guardar imagens.
7. **PARAR CAPTURA**, ação da notificação ou revogação do sistema liberam a projeção. Para iniciar novamente é obrigatório novo consentimento.

## Limitações explícitas
- Visão *contínua* significa recepção e processamento periódico de um fluxo de vídeo. Não significa reconhecimento visual semântico, OCR ou IA multimodal nesta versão.
- Não há transmissão de vídeo, captura de áudio, gravação de tela em arquivo ou acesso a outros aplicativos.
- Apps com `FLAG_SECURE` e conteúdo protegido não podem ser capturados; não tentamos contornar.
- Em Android 14+, o sistema pode permitir seleção de **um aplicativo** em vez da tela toda.
- O percentual reflete uma grade de luminância, não todos os pixels; movimentos pequenos podem não ser detectados.
- O serviço não inicia sozinho no boot e não tenta funcionar sem permissão.

## Arquitetura
```
MainActivity → ActivityResultContracts → consentimento MediaProjection
      ↓
ScreenCaptureService (FGS / notificação / Parar)
      ↓
MediaProjection → VirtualDisplay → ImageReader (RGBA_8888)
      ↓ acquireLatestImage / HandlerThread
LuminanceSampler (16×9) → FrameChangeDetector (core)
      ↓
VisionSession StateFlow → Compose (contadores)
```

## Testes automatizados
Os testes em `core/src/test` cobrem: baseline, quadro igual, alteração percentual, tolerância a variações pequenas, reset, entradas inválidas. O GitHub Actions executa os testes e compila o APK de debug.

## Testes manuais obrigatórios antes de uso contínuo
- Android 8 a 13: conceder / negar compartilhamento, Parar na UI e notificação.
- Android 14+: compartilhar app único versus tela inteira; encerrar pelo indicador do sistema; girar a tela durante a sessão.
- Android 15+: minimizar, bloquear dispositivo, alterar resolução e testar notificações não autorizadas.
- Repetir início/parada (novo consentimento), medir consumo de bateria/memória por 10–20 minutos e confirmar ausência de gravação/rede.
- Testar que o app não fica travado após rejeitar permissão ou após a projeção ser encerrada externamente.

Referências técnicas:
- https://developer.android.com/media/grow/media-projection
- https://developer.android.com/reference/android/media/ImageReader
