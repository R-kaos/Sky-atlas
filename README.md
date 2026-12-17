# ATLAS SKY

Assistente Android multimodal, desenvolvido em Kotlin e Jetpack Compose.

## Estado atual
**0.2.0 — visão contínua local.** O usuário autoriza a captura de tela no Android; um serviço de primeiro plano recebe quadros continuamente e calcula alterações de luminância até 8 vezes por segundo. A versão atual **não** reconhece objetos nem conecta modelos de IA, controla outros aplicativos ou envia vídeos à rede.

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
- Análise **semântica** por IA, voz, controle de outros apps e transmissão de vídeo são **etapas futuras**. A captura de quadros e a análise local de mudanças estão implementadas.

## Arquitetura
`app`: interface e ciclo de vida Android.
`core`: interpretação local e roteamento seguro de comandos.
`docs`: especificações e decisões.

## Design
Referência: ATLAS SKY — Mobile UI no Figma. Visual provisório com foco em acessibilidade e responsividade.

## Compilação automática
O [GitHub Actions](https://github.com/R-kaos/Sky-atlas/actions) executa testes e tenta gerar `atlas-sky-debug-apk` a cada atualização da branch `main`. O resultado de uma execução deve ser conferido antes de considerar o APK compilado.

## Como testar a visão contínua
1. Instale o APK de depuração da compilação atual.
2. Abra **Início → Iniciar visão contínua** (ou digite `analisar tela`).
3. Se solicitado, autorize notificações; em seguida, confirme o compartilhamento pelo diálogo do Android.
4. Confira os contadores de quadros e alterações, alternando entre telas ou apps autorizados.
5. Toque **PARAR CAPTURA** ou **Parar visão** na notificação.

Veja [docs/VISION_V0_2.md](docs/VISION_V0_2.md) para limitações, privacidade e testes em aparelho real.
