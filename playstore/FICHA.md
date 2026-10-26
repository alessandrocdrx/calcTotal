# calcTotal — ficha da Play Store

Tudo o que o Play Console pede, pronto para copiar.

## Imagens (já prontas nesta pasta)

- **Ícone do app** (512×512): `playstore/icone-512.png`
- **Gráfico de recursos** (1024×500): `playstore/destaque-1024x500.png`
- **Capturas do celular** (1080×1920, envie as 8 na ordem): `playstore/capturas/1_inicio.png` … `8_inicio_escuro.png`

Para gerar de novo: `node scripts/loja/gerar.cjs` (ícone e destaque) e
`./gradlew testDebugUnitTest --tests '*StoreShotsTest*'` (capturas em `app/build/shots/loja_*.png`).

## Detalhes do app

- **Nome do app** (até 30): `calcTotal: Tabuada e Cálculo`
- **Descrição curta** (até 80):
  `Domine a tabuada com treino do dia, jogos e resposta por voz. Sem internet.`
- **Descrição completa** (até 4000):

```
Aprenda a tabuada do 1 ao 10 de verdade, sem decoreba cansativa: o calcTotal descobre o que você já sabe e treina cada conta na hora certa.

🩺 DIAGNÓSTICO
As 55 contas diferentes, uma vez cada, em uns 4 minutos. No fim você vê o que já sabe de cor e o que falta.

🌱 TREINO DO DIA
Poucos minutos por dia. A conta que você erra volta logo; a que você acerta rápido volta dias depois. Revisar pouco antes de esquecer é o que faz a conta ficar na memória. Contas novas chegam aos poucos, com um truque para lembrar.

🎮 JOGOS
Misturado, Em ordem, Pontos fracos e Contra o relógio. Escolha as tabuadas e treine do seu jeito.

🎤 RESPONDA FALANDO OU DIGITANDO
Fale "cinquenta e seis" ou digite: a resposta vai sozinha, sem apertar OK. A pergunta também pode ser lida em voz alta.

📊 SEU PROGRESSO
Mapa 10×10 com a situação de cada conta, as que você mais erra e as mais lentas, evolução por dia, nível, XP, conquistas e sequência de dias.

🔔 LEMBRETE
Um aviso por dia quando houver contas para revisar, no horário que você escolher.

☀️ CLARO OU ESCURO
Siga o tema do celular ou escolha.

📴 SEM INTERNET, SEM ANÚNCIOS, SEM CADASTRO
Tudo fica no seu celular. O progresso volta sozinho ao trocar de celular (backup do Android).

Criado por alessandrocdrx.
```

## Configurações da loja

- **Categoria:** Educação
- **Tags:** Educação, Matemática, Educativo
- **E-mail de contato:** o seu e-mail de desenvolvedor
- **Política de privacidade (URL):** https://github.com/alessandrocdrx/calcTotal/blob/main/PRIVACIDADE.md
  - Se o repositório virar privado, esse link para de abrir. Antes disso, publique a política num
    lugar público (por exemplo, uma página no repositório do geoTotal) e troque a URL aqui.

## Conteúdo do app (Painel → "Conteúdo do app")

- **Política de privacidade:** a URL acima.
- **Anúncios:** "Não, meu app não contém anúncios".
- **Acesso ao app:** "Todas as funcionalidades estão disponíveis sem restrições de acesso".
- **Classificação do conteúdo:** categoria "Referência, notícias ou educação"; responda **Não** a
  tudo. Resultado esperado: Livre.
- **Público-alvo e conteúdo:** público misto. Marque **6 a 8, 9 a 12, 13 a 15, 16 a 17 e 18+**.
  - Com crianças no público, o app segue a política Famílias do Google Play. O calcTotal já cumpre:
    sem anúncios, sem coleta de dados, sem login, sem internet, política de privacidade publicada.
  - Compra única do Premium pelo Google Play é permitida em app para crianças.
  - Se um dia entrar anúncio: só de SDK certificado para Famílias, sem anúncio personalizado.
- **Segurança dos dados:**
  - "Seu app coleta ou compartilha algum dos tipos de dados do usuário exigidos?" → **Não**.
  - O histórico fica só no aparelho e nunca é transmitido (o app não tem permissão de internet),
    então não conta como coleta. A voz é processada pelo serviço de fala do Android, fora do app.
- **App do governo / financeiro / saúde / notícias:** Não.
- **Declaração de ID de publicidade:** "Não, meu app não usa ID de publicidade".

## Permissões que aparecem na loja

- Microfone: só para a resposta por voz, que é opcional.
- Notificações: lembrete diário de revisão.
- Iniciar ao ligar o celular: para o lembrete continuar funcionando depois de reiniciar.
- Vibração: ao errar (pode desligar em Ajustes).

## Notas da versão 1.0 (campo "Notas da versão", até 500 caracteres)

```
<pt-BR>
Primeira versão do calcTotal:
• Diagnóstico das 55 contas e Treino do dia com revisão na hora certa
• Jogos: misturado, em ordem, pontos fracos e contra o relógio
• Resposta digitando ou falando
• Mapa 10×10, nível, XP e conquistas
• Tema claro ou escuro e tour rápido de boas-vindas
</pt-BR>
```

## Como lançar uma versão

1. Em `app/build.gradle.kts`, aumente `versionCode` (1, 2, 3…) e `versionName` ("1.0", "1.1"…).
2. Faça o commit na `main` com `[release]` na mensagem.
3. O GitHub gera `calctotal.aab` e `calctotal.apk` assinados na página de Releases (tag `v1.0`, …).
4. Instale o `calctotal.apk` no celular e teste; depois envie o `calctotal.aab` no Play Console.

## Chave de upload (uma vez só)

O GitHub assina com a chave guardada nos Secrets do repositório (Settings → Secrets and variables →
Actions): `CALCTOTAL_KEYSTORE_BASE64`, `CALCTOTAL_KEYSTORE_PASSWORD`, `CALCTOTAL_KEY_ALIAS` e
`CALCTOTAL_KEY_PASSWORD`. Sem eles, o lançamento para com erro. Guarde uma cópia do arquivo da chave
e das senhas fora do GitHub: sem a chave de upload não dá para enviar versões novas (o Google só
troca a chave mediante pedido no Play Console).

## Passo a passo para o primeiro envio (teste fechado)

1. **Secrets da chave de upload** no GitHub (seção abaixo). Pode ser a mesma chave do geoTotal.
2. **Commit com `[release]`** na `main`: gera `calctotal.aab` na página de Releases (tag `v1.0`).
3. **Play Console → Criar app**: nome `calcTotal: Tabuada e Cálculo`, idioma Português (Brasil),
   App, Gratuito. (Mesmo com Premium futuro, o app é "Gratuito" com compra dentro do app.)
4. **Painel → Configurar o app**: preencha cada item com as respostas de "Conteúdo do app" acima.
5. **Presença na loja → Página principal**: descrições e imagens desta ficha.
6. **Testes → Teste fechado**: crie a faixa, envie o `calctotal.aab`, cole as notas da versão.
7. Siga os passos de "Teste fechado" abaixo.

## Teste fechado (12 testadores por 14 dias)

1. Play Console → **Testes → Teste fechado** → criar faixa → enviar o AAB (`calctotal.aab`).
2. Em **Testadores**, crie uma lista com pelo menos 12 contas Google diferentes.
3. Mande o **link de participação**; cada um aceita pelo link e instala pela Play Store.
4. Mantenha os 12 inscritos por **14 dias seguidos**. Depois, peça o **acesso à produção**.
