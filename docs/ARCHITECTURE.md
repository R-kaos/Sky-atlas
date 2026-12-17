# ATLAS SKY — Arquitetura v0.1

## Fluxo planejado
Entrada (voz/texto) → roteador → planejador → política de permissões → ferramenta Android → observação/verificação → resposta.

## Estado implementado
- UI Compose com navegação local entre três telas.
- Parser determinístico de comandos e testes.
- Nenhuma permissão especial, serviço em segundo plano ou acesso à internet nesta versão.

## Próximos componentes
1. `AppLauncher`: intents Android com lista de apps e validação de destino.
2. `ScreenCaptureSession`: MediaProjection mediante consentimento, foreground service e botão Parar.
3. `VisionPipeline`: frames com backpressure, redimensionamento, detecção de mudanças e métricas de latência.
4. `AiGateway`: backend autenticado; nunca embutir segredos no cliente.
5. `ActionPolicy`: confirmação para ações de risco, logs mínimos e trilha de auditoria local.

## Restrições
O Android não permite acesso universal a dados ou controles de outros apps. A automação depende de APIs públicas, consentimento e políticas aplicáveis. O processamento contínuo de vídeo é objetivo futuro sujeito a bateria, latência e limites do dispositivo.
