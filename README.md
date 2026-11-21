# Mantensy

## E-mail em desenvolvimento

O envio SMTP fica desabilitado por padrão (`MANTENSY_MAIL_ENABLED=false`). Nesse modo, nenhuma mensagem real é enviada e uma notificação eventualmente processada é marcada como falha, nunca como enviada.

Para testar manualmente sem entregar e-mails reais, pode-se executar Mailpit ou MailHog localmente e configurar:

```text
MANTENSY_MAIL_ENABLED=true
MANTENSY_MAIL_HOST=localhost
MANTENSY_MAIL_PORT=1025
MANTENSY_MAIL_AUTH_ENABLED=false
MANTENSY_MAIL_STARTTLS_ENABLED=false
MANTENSY_MAIL_FROM=no-reply@mantensy.local
MANTENSY_FRONTEND_URL=http://localhost:5173
MANTENSY_EMAIL_CONFIRMATION_RESEND_SECONDS=60
```

Os testes automatizados desabilitam o worker agendado e utilizam processadores simulados; eles não dependem de SMTP externo nem de acesso à internet.

## Telegram opcional

A integração utiliza a Telegram Bot API por `getUpdates` (long polling) e fica desabilitada por padrão. O token do bot existe somente no ambiente: não é persistido, retornado pela API nem registrado em logs.

```text
MANTENSY_TELEGRAM_ENABLED=false
MANTENSY_TELEGRAM_BOT_TOKEN=
MANTENSY_TELEGRAM_BOT_USERNAME=MantensyBot
MANTENSY_TELEGRAM_API_BASE_URL=https://api.telegram.org
MANTENSY_TELEGRAM_LINK_EXPIRATION_MINUTES=10
MANTENSY_TELEGRAM_MAX_ALERTAS_POR_LOTE=8
MANTENSY_TELEGRAM_MAX_MESSAGE_CHARACTERS=3800
MANTENSY_TELEGRAM_POLLING_INTERVAL_MS=1000
MANTENSY_TELEGRAM_POLLING_TIMEOUT_SECONDS=25
MANTENSY_TELEGRAM_POLLING_LIMIT=50
```

`MANTENSY_TELEGRAM_API_BASE_URL` permite apontar testes manuais para um servidor fake. Os testes automatizados usam um cliente simulado e nunca acessam `api.telegram.org`.

O Telegram não permite usar `getUpdates` e webhook simultaneamente no mesmo bot. Esta implementação não configura nem remove webhook automaticamente. Se o bot já tiver um webhook ativo, ele deve ser removido conscientemente pelo administrador antes de habilitar o polling; o Mantensy não executa `deleteWebhook`.

Ao gerar um novo link, a conversa já vinculada permanece ativa. A substituição ocorre somente depois de um `/start TOKEN` válido em uma nova conversa privada. Alertas anteriores ao vínculo não geram notificações retroativas.
