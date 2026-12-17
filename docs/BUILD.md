# Compilação e testes — ATLAS SKY

## Integração contínua
O fluxo `.github/workflows/android-ci.yml` é executado em pushes na branch `main`, pull requests e disparos manuais.

Ele usa JDK 17, SDK Android 35 e Gradle 8.10.2 para testar o Worker, o core e o app, e gerar o APK. Jobs separados executam `:app:connectedDebugAndroidTest` nos emuladores das APIs 33, 34 e 35. Confira cada resultado.

Quando tudo passa, o APK **de depuração** aparece no GitHub Actions como artefato `atlas-sky-debug-apk`. É uma versão de teste. Captura e voz precisam de consentimento. Não contém tokens de gateway.

## Como baixar o APK
1. Entre em **Actions** no repositório.
2. Abra a execução do fluxo **Android CI** com status verde.
3. Em **Artifacts**, clique em `atlas-sky-debug-apk`.
4. Extraia o arquivo `app-debug.apk` do ZIP e instale no dispositivo de teste.

Para instalação em dispositivos reais, verifique a origem do APK, as permissões e as atualizações do Android.

## Desenvolvimento local
Abra a raiz do projeto no Android Studio com JDK 17 e SDK 35 instalados. O repositório ainda **não tem Gradle Wrapper**; o CI instala Gradle 8.10.2 explicitamente. Em um terminal com Gradle 8.10.2 disponível:

```sh
node --test cloudflare-worker/tests/*.test.mjs
gradle :core:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug
```

A geração e versionamento seguro do wrapper ficam para uma próxima alteração. Não faça commit de binários desconhecidos.

## Limitações
A execução do CI é a fonte de verdade para saber se o APK realmente compila. A existência deste fluxo não garante uma compilação bem-sucedida.
