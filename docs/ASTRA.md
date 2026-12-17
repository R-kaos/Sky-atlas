# ASTRA · auditoria e primeira integração

## Base de revisão

A main c826222 contém a 0.5. O PR #6 em rascunho (bc2eadc, 30 commits, 21 arquivos) deriva dela. A branch feat/astra-sessions parte desse head e mantém o PR independente. O Android CI [26](https://github.com/R-kaos/Sky-atlas/actions/runs/50053656721) compilou o head original. Os 11 casos do Worker original passaram com binding de teste.

Foram lidos AGENTS, README, documentação técnica, manifesto, build, workflow e referências versionadas. Conferência das branches contra main:

| Branch feat/ | Estado encontrado |
|---|---|
| vision-stream-v0-2 | Mesmos fontes de visão. MediaProjection autorizada, FGS com Parar, um display, ImageReader RGBA, descarte e grade 16×9 a até 8 Hz. Sem OCR, parada específica no bloqueio ou rotação pré-34. Um quadro tardio pode reativar o estado. |
| app-launcher-v0-3 | Mesmo catálogo de atividades públicas MAIN/LAUNCHER, normalização local, escolha e confirmação. Falta revalidar o destino e cancelar a consulta. |
| ai-planner-v0-4 | Propostas open_app/none validadas em dois lados. Backend pago legado já removido da main. Não reutilizar. |
| free-cloudflare-ai | Mesmo Worker autenticado, só planejamento. Erro genérico para indisponibilidade ou cota. Cliente bloqueante em IO sem cancelar, lê o corpo inteiro antes de limitar. Não há credenciais para teste remoto. |
| cinematic-intro-v0-5 | Árvore idêntica à main. Cosmic Genesis preservada no PR. |
| atlas-visual-system-v0-6 | Compose mineral, marca, abertura, quatro destinos e lente translúcida. Voz, anexos e pesquisa são avisos. Histórico em memória perdido na rotação. Comandos desconhecidos vão para revisão de plano. |

Atlas_Direcao_Visual.md e Atlas_Prototipo.html indisponíveis no checkout, histórico e arquivos compartilhados. Referências aplicáveis em VISUAL_TRANSFER_0_6.md, design/ e atlas-mark.svg (100×100, −29°, ponto 85/31). Os quatro destinos da dock são navegação. Não foi encontrado contrato anterior para os três modos.

## Arquitetura proposta

Preservar Kotlin 2.0.21, Compose BOM 2025.02.00, AGP 8.8.2, Gradle 8.10.2, Java 17, SDK 26–35 e coroutines 1.9.0. Separar decisão pura no core, sessão e APIs Android no app, inferência textual no Worker. Conversar usa texto revisado, Visão trata perguntas localmente e Copiloto só propõe ações. Comando conhecido tem prioridade. Nenhuma saída textual da tela ou conversa entra no executor. O catálogo permanece local, sem QUERY_ALL_PACKAGES ou AccessibilityService. A abertura é a única ação externa. O Android confirma o despacho da intent, sem garantir o conteúdo do destino.

Sem backup ou cleartext. Manter tokens voláteis, origem e texto visíveis por solicitação, sem redirecionamento ou reenvio automático a terceiros. O aplicativo não comprova o plano de uma conta externa. Usar apenas gateways próprios já verificados no Free, sem faturamento. Sem implantação automática. Sem integração Gemini sem confirmação de cota, termos e conta compatíveis. Gemma requer pesos licenciados, runtime e medições de RAM ausentes.

## Dependências previstas antes da integração

- com.google.mlkit:text-recognition:16.0.1 (termos do Google ML Kit, modelo latino embarcado). OCR pontual em dispositivo, sem API paga ou download de modelo na sessão. [Termos](https://developers.google.com/ml-kit/terms) e [dados de diagnóstico do SDK](https://developers.google.com/ml-kit/android-data-disclosure). O SDK pode coletar métricas técnicas. Não enviar imagens ou texto reconhecido ao Worker.
- androidx.test:runner:1.6.2, androidx.test.ext:junit:1.2.1 (Apache 2.0) para testes de instrumentação Android de ciclo de vida e permissões. JUnit 4.13.2 (EPL 1.0) já usado no core.
- Reconhecimento e síntese por APIs Android, sem SDK de voz externo. Restringir a motores locais disponíveis e pedir RECORD_AUDIO somente por gesto.
- androidx.compose.ui:ui-test-junit4 (Compose BOM 2025.02.00, Apache 2.0) apenas para testar a UI nativa em instrumentação.
