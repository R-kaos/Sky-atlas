# ATLAS SKY

Assistente Android multimodal, desenvolvido em Kotlin e Jetpack Compose.

## Estado atual
**0.1.0 — fundação inicial.** Interface local, arquitetura de comandos e testes unitários. A versão atual **não** captura a tela, controla outros apps ou conecta um modelo de IA.

## Começar
1. Abra este repositório no Android Studio.
2. Instale Android SDK 35 e JDK 17.
3. Sincronize o Gradle e execute o módulo `app` em um dispositivo Android (API 26+).
4. Execute `./gradlew test` para os testes locais (Gradle 8.10.2 / AGP 8.8.2).

## Princípios
- Permissão explícita para observação ou ações no dispositivo.
- Indicador visível de sessão e botão de parada.
- Nenhum segredo embutido no APK ou repositório.
- Sem automação oculta, bypass de permissões ou coleta de credenciais.
- Captura contínua, visão, voz e integrações de IA são **etapas futuras**, não recursos já implementados.

## Arquitetura
`app`: interface e ciclo de vida Android.
`core`: interpretação local e roteamento seguro de comandos.
`docs`: especificações e decisões.

## Design
Referência: ATLAS SKY — Mobile UI no Figma. Visual provisório com foco em acessibilidade e responsividade.
