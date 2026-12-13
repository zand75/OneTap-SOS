# OneTap SOS (Android)

Um toque no atalho (ou widget) **SOS** → obtém a posição GPS → envia SMS automaticamente + abre o WhatsApp com a mensagem e o link do Google Maps.

## Compilar o .apk (GitHub, ~5 min)
1. Em github.com → **New repository** (pode ser privado) → `sos-localizacao`.
2. **Add file › Upload files** → arrastar o *conteúdo* desta pasta (incluindo a pasta `.github`) → Commit.
   - Se o upload ignorar a pasta `.github`: **Add file › Create new file**, nome `.github/workflows/build.yml`, e colar o conteúdo desse ficheiro.
3. Separador **Actions** → "Compilar APK" corre sozinho → quando ficar verde, abrir a execução → **Artifacts › OneTap-SOS-apk** (zip com `app-debug.apk`).

## Instalar e configurar
1. Passar o `.apk` para o telemóvel e abrir (permitir "instalar apps desconhecidas").
   - Android 13+: se as permissões de SMS/Acessibilidade aparecerem bloqueadas ("definição restrita"): Definições › Apps › OneTap SOS › ⋮ › **Permitir definições restritas**.
2. Abrir a app e seguir os botões 1 → 4:
   - Números com indicativo (`+351…`). Vários SMS separados por vírgula.
   - **3. Adicionar atalho SOS ao ecrã** (ou usar o widget "Botão SOS").
   - **4. (Opcional)** Acessibilidade › OneTap SOS – envio automático WhatsApp → Ativar. Sem isto o WhatsApp abre a conversa pronta mas é preciso tocar em Enviar.
3. Fazer um teste com um contacto de confiança.

## Como funciona o toque
- Ecrã vermelho com **CANCELAR** durante 3 s (contra toques acidentais).
- Envia logo que o GPS tenha precisão ≤ 30 m, ou ao fim de 20 s com a melhor posição disponível (ou a última conhecida). Sem posição, envia na mesma a avisar.
- SMS: envio direto, funciona sem internet (só rede móvel).
- WhatsApp: precisa de internet.

## Limitações
- O WhatsApp não permite envio 100 % automático por apps externas; o envio automático usa a Acessibilidade e pode deixar de funcionar se o WhatsApp mudar o botão.
- Localização ligada no telemóvel é necessária para GPS.
- Não substitui o 112.
