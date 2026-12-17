# ATLAS SKY — Arquitetura v0.3

## Fluxo planejado
Entrada (voz/texto) → roteador → planejador → política de permissões → ferramenta Android → observação/verificação → resposta.

## Estado implementado
- UI Compose com navegação local entre três telas.
- Parser determinístico de comandos e testes.
- Catálogo local de atividades LAUNCHER com visibilidade limitada, `AppMatcher` e confirmação explícita antes de abrir apps.
- MediaProjection mediante consentimento e foreground service, com fluxo contínuo de quadros em memória.
- ImageReader / HandlerThread, análise de alterações de luminância via FrameChangeDetector e estado em StateFlow.
- Botão de parada, ação na notificação e tratamento da revogação pelo Android.
- Nenhuma captura é persistida ou enviada pela rede; ainda não há interpretação visual semântica.
- Planejador opcional: usuário consente por comando → gateway HTTPS autenticado → OpenAI Responses JSON Schema → validação local → confirmação da proposta → busca local e confirmação final da abertura. O servidor não está implantado; SDK de IA não fica no APK.

## Próximos componentes
1. `AndroidAppCatalog` + `AppLaunchDialogs`: consulta a atividades públicas, escolha de resultados e confirmação antes da intent explícita; integração funcional, testes físicos pendentes.
2. `ScreenCaptureService`: concluído para sessões de captura com consentimento, serviço em primeiro plano e parada.
3. `VisionPipeline`: recepção de quadros e detecção de mudanças em memória concluídas; métricas de latência, reconhecimento de interface e teste em dispositivo real pendentes.
4. `AiGateway`: cliente HTTPS e backend de referência implementados. Falta infraestrutura, credenciais reais e verificação end-to-end.
5. `ActionPolicy`: confirmação para ações de risco, logs mínimos e trilha de auditoria local.

## Restrições
O Android não permite acesso universal a dados ou controles de outros apps. A automação depende de APIs públicas, consentimento e políticas aplicáveis. O processamento contínuo de vídeo é objetivo futuro sujeito a bateria, latência e limites do dispositivo.
