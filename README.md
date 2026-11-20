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
