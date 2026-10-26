# calcTotal

(antigo Tabuada) Na Play Store: `io.github.alessandrocdrx.calctotal`. Ficha da loja em
[`playstore/FICHA.md`](playstore/FICHA.md) e política em [`PRIVACIDADE.md`](PRIVACIDADE.md).


App Android nativo (Kotlin + Jetpack Compose + Room) para treinar a tabuada do 1 ao 10,
respondendo **digitando ou falando**, com estatísticas detalhadas de acerto e tempo.

## Níveis

| Nível | Modo | Como funciona |
|---|---|---|
| 1 | Em ordem 1 → 10 | Tabuada do 1 até a do 10, multiplicando de 1 a 10 |
| 2 | Em ordem 10 → 1 | Tabuada do 10 até a do 1, multiplicando de 10 a 1 |
| 3 | Uma tabuada por vez, aleatória | Uma tabuada inteira de cada vez, com perguntas (e ordem das tabuadas) embaralhadas |
| 4 | Tudo aleatório | Todas as tabuadas escolhidas misturadas |
| 5 | Só os que errei, em ordem | Contas já erradas que ainda não foram acertadas 3× seguidas, a partir da tabuada do 1 |
| 6 | Os que mais errei, aleatório | Contas com mais erros no histórico, embaralhadas |

Extras: **Os mais lentos**, **Treino inteligente** (sorteio ponderado por erro, lentidão, falta de treino e
tempo sem praticar), **Contra o relógio** (30s a 5 min) e **Treinar só os erros da sessão**.

Na tela "Escolha seu treino" dá para escolher quais tabuadas (ex.: só a do 9), a faixa de multiplicadores,
quantidade de perguntas, tempo limite por pergunta, teclado ou voz, leitura da pergunta em voz alta,
confirmação automática e repetição dos erros no fim da sessão. A última configuração fica salva.

## Resposta por voz

- O microfone abre sozinho a cada pergunta (reconhecedor de voz do Android, pt-BR, offline quando o pacote estiver baixado).
- O cronômetro começa quando a conta aparece (ou quando termina a leitura em voz alta).
- Se o número certo aparece já no reconhecimento parcial, a resposta é aceita na hora, sem esperar o silêncio.
- Também é gravado o tempo até começar a falar (tempo de reação).
- "Não sei" / "pular" pula a pergunta. Se o app entender errado, o botão "Não falei isso" tira a resposta das estatísticas e repete a pergunta.
- O teclado continua disponível no modo voz.

## Dados coletados (por resposta)

conta, resposta dada, acerto, tempo (ms), tempo até começar a falar, entrada (teclado/voz), transcrição,
reaberturas do microfone, dígitos apagados (hesitação), tempo esgotado, pulou, modo, posição na sessão,
se era revisão de erro, data e hora. Sessões guardam duração efetiva (sem pausas), melhor sequência etc.
Tudo pode ser exportado em CSV (Ajustes).

## Estatísticas

- **Resumo**: acerto, tempo médio/mediana, contas dominadas, dias seguidos, insights automáticos
  (tabuada mais forte/fraca, multiplicador problemático, erro mais comum, 7×8 vs 8×7, voz vs teclado,
  cansaço no fim da sessão, melhor horário, evolução), pontos fortes e fracos, erros mais comuns.
- **Mapa 10×10**: acerto, tempo, domínio ou volume de cada conta; toque para detalhes e histórico.
- **Tabuadas**: ranking das tabuadas e desempenho por multiplicador.
- **Evolução**: acerto, tempo e volume por dia (7/30/90 dias ou tudo).
- **Histórico**: todas as sessões, com o resultado detalhado de cada uma.

## Build

```bash
./gradlew assembleDebug        # APK em app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # testes de unidade
```

Requer JDK 17+ e Android SDK 35. Mínimo Android 8.0 (API 26).

## Licença

Software proprietário. Todos os direitos reservados. Veja [LICENSE](LICENSE).
Não é permitido copiar, modificar, distribuir ou vender este código sem autorização por escrito.
