# calcTotal

Repositório: `alessandrocdrx/calcTotal` (antigo `tabuada`).

App Android nativo (pt-BR) para dominar a tabuada de 1 a 10 com método baseado em memória:
diagnóstico, treino do dia com repetição espaçada (caixas de Leitner), truques por conta, XP e conquistas.

## Onde está cada coisa
- Regras do método: `domain/Learning.kt` (memória recalculada do histórico, sem migração de banco)
- Pontos e conquistas: `domain/Gamification.kt`; lembrete diário: `reminder/Reminder.kt`
- Telas em Compose: `ui/screens/`; tema e cores da marca: `ui/theme/Theme.kt`
- Protótipo jogável (artefato): HTML separado que espelha o app; manter os dois iguais.

## Comandos
- Testes (unidade + telas): `./gradlew testDebugUnitTest`
  - Fora do CI, exporte `ROBOLECTRIC_REPO` apontando para um espelho do Maven Central.
  - Fotos das telas saem em `app/build/shots/` (celular, pequeno 320dp, fonte grande 1.3x, escuro).
- APK: `./gradlew assembleDebug` (o CI publica o APK de teste no Release a cada push no `main`).
- Lançar na Play Store: aumentar `versionCode`/`versionName` em `app/build.gradle.kts` e pôr `[release]`
  na mensagem do commit na `main` (gera AAB e APK assinados; detalhes em `playstore/FICHA.md`).
- Não pedir permissão de internet nem coletar dados: a política de privacidade e a ficha prometem isso
  (`ManifestTest` confere).

## Regras do processo
1. Toda mudança vem com teste. Bug real vira teste de regressão.
2. `LayoutChecks` precisa passar nos 4 aparelhos: sem palavra quebrada, texto cortado, nada fora da tela,
   toques de pelo menos 32 dp (24 dp só nas casas do mapa 10×10).
3. Só depois dos testes verdes a mudança vai para o artefato. O Alessandro olha o artefato e aprova;
   só então vai para o `main`.
4. Sempre melhorar intuição, navegação e diversão: uma ação principal por tela, português simples,
   "Voltar" e "Início" sempre levam aonde a pessoa espera.
5. Commits pequenos, mensagens em português.
