# ATLAS SKY 0.3 — Abertura supervisionada de aplicativos

## Fluxo real
1. Na tela Início, escolha **Abrir aplicativo** e digite `abrir Chess.com`, ou envie diretamente esse comando.
2. O `CommandRouter` interpreta comandos como `abrir Chess.com`, `abra o YouTube` e `iniciar Câmera`.
3. `AndroidAppCatalog` consulta somente atividades com `ACTION_MAIN` e `CATEGORY_LAUNCHER` usando `PackageManager.queryIntentActivities`.
4. `AppMatcher` pesquisa **nomes visíveis** com normalização de acentos, pontuação e letras maiúsculas/minúsculas.
5. Quando há mais de uma correspondência igualmente boa, o usuário escolhe o aplicativo desejado.
6. **Sempre** é apresentado um diálogo com nome e pacote para confirmação explícita.
7. Somente após tocar **Abrir aplicativo**, o ATLAS cria uma intent explícita para a atividade encontrada.
8. Caso o app tenha sido removido, bloqueado ou não esteja disponível, a falha é mostrada sem buscar permissões adicionais.

## Permissões e privacidade
O Android 11+ filtra a visibilidade de outros apps. A declaração `<queries><intent>...</intent></queries>` limita a consulta a aplicativos com ícone/atividade de launcher. Não usamos `QUERY_ALL_PACKAGES`, acesso a notificações, root ou AccessibilityService para essa função. A lista é processada localmente e não é transmitida.

O módulo não realiza ações dentro de outros aplicativos. Abrir um app é diferente de controlar sua interface.

## Dependências
- Coroutines Android 1.9.0 (Apache 2.0): execução da consulta a pacotes fora da thread principal; Kotlin já integra coroutines em demais dependências Compose.
- APIs do SDK Android: PackageManager, Intent e ComponentName. Sem SDK de terceiros para lançar apps.

## Testes automatizados
- Busca exata, prefixos, início de palavras e normalização de acentos.
- Empate entre aplicativos com nomes parecidos (solicita escolha).
- Consulta sem resultados, consulta vazia e entradas inválidas.
- Desduplicação de atividades e proibição de correspondência apenas com nomes internos de pacote.
- Roteamento de comandos naturais e rejeição de comandos incompletos.

## Testes manuais pendentes
- Em um celular Android, testar `abrir Chess.com`, `abre o YouTube`, `iniciar Câmera` com os respectivos apps instalados.
- Tentar abrir app não instalado; não deverá abrir nada.
- Testar dois apps com nomes semelhantes: primeiro selecionar, depois confirmar.
- Cancelar a confirmação, garantir que nenhum app seja aberto.
- Revogar ou remover app entre busca e abertura: mensagem de falha sem travamento.
- Testar Android 11, 13, 14 e 15, inclusive apps do fabricante que não possuem entrada pública no launcher.
- Durante a sessão de visão autorizada, abrir um app e verificar que a notificação/botão de parada da captura continuam disponíveis.

## Restrições conhecidas
- Aplicativos ocultos, de perfil de trabalho, sem atividade exportada ou sem entrada LAUNCHER podem não aparecer.
- Apps com nomes iguais exigirão escolha; o ATLAS nunca deve escolher um destino ambíguo silenciosamente.
- A confirmação é obrigatória mesmo para um resultado único.
- A presença de intents públicas não garante que todo app esteja disponível no aparelho.

Referências oficiais: https://developer.android.com/training/package-visibility/declaring e https://developer.android.com/reference/android/content/pm/PackageManager
