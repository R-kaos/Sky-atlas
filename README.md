# ATLAS SKY

Assistente Android multimodal, desenvolvido em Kotlin e Jetpack Compose.

## Estado atual
**0.4.0 — planejador de IA supervisionado.** O app mantém a visão contínua local e a abertura confirmada de aplicativos. Agora permite enviar, mediante prévia e autorização, comandos textuais a um **gateway HTTPS privado** que usa Structured Outputs da OpenAI Responses API para sugerir somente a abertura de um aplicativo. Nenhum app é aberto por decisão exclusiva da IA. Para ter respostas reais, ainda é necessário implantar e configurar o gateway no servidor; o APK não inclui chave de API nem um servidor funcionando.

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

## Como abrir aplicativos
1. Na tela **Início**, digite `abrir Chess.com` ou toque em **Abrir aplicativo** e complete o comando.
2. Se houver vários resultados, escolha o aplicativo correto.
3. Confira o nome e o pacote exibidos e toque **Abrir aplicativo** para confirmar.
4. Se não quiser abrir, toque em **Cancelar**. Nenhum app será aberto automaticamente.

O catálogo usa `PackageManager` com visibilidade limitada a apps que anunciam uma atividade LAUNCHER. Não requer `QUERY_ALL_PACKAGES`.

Leia [docs/APP_LAUNCHER_V0_3.md](docs/APP_LAUNCHER_V0_3.md) para especificações, limitações e testes em aparelho real.

## Conexão de IA opcional
Os comandos conhecidos continuam locais. Para frases naturais, configure **Configurações → Configurar servidor de IA (HTTPS)**, digite um texto e revise o pedido de envio. A IA propõe um aplicativo, mas você escolhe e confirma a abertura no Android. O app não envia tela, lista de apps nem arquivos.

O backend de referência (Python padrão, com autenticação) está em `backend/`. **Não está implantado.** Siga [docs/AI_GATEWAY_V0_4.md](docs/AI_GATEWAY_V0_4.md) para ativar o modelo e entender as limitações de segurança.
