# Migrações Flyway do Mantensy

O Mantensy usa PostgreSQL e mantém o esquema versionado em `src/main/resources/db/migration`.
O Hibernate está configurado com `ddl-auto=validate`: ele valida o modelo, mas não cria nem altera tabelas.

## Instalação nova

Em um banco vazio, mantenha:

```text
MANTENSY_FLYWAY_BASELINE_ON_MIGRATE=false
```

O Flyway executará, em ordem:

1. `V1__estrutura_inicial.sql`;
2. `V1_1__corrigir_status_notificacao.sql`;
3. `V2__consolidar_telegram_e_tokens.sql`;
4. `V3__remover_tabelas_legadas.sql`.

A V1.1 garante que `notificacao.status` aceite `CANCELADA`. A V2 cria a estrutura consolidada. As
tabelas legadas são usadas apenas como origem da consolidação e removidas pela V3. A V3 não altera
`usuario`, `token_usuario`, `estado_polling_telegram`, `notificacao` ou `autorizacao_oficina`.

## Banco existente sem `flyway_schema_history`

Não habilite o baseline antes de confirmar que o banco selecionado é realmente um banco Mantensy na
estrutura anterior à consolidação.

1. Faça backup do banco.
2. Pare todas as instâncias da aplicação.
3. Confirme que existem `usuario`, `integracao_telegram`, `token_confirmacao_email` e
   `token_vinculo_telegram`.
4. Habilite, somente para a primeira inicialização:

   ```text
   MANTENSY_FLYWAY_BASELINE_ON_MIGRATE=true
   ```

5. Inicie a aplicação. O Flyway marcará o esquema existente como versão 1 e executará a V1.1, a V2 e a V3.
6. Confirme a versão 3 em `flyway_schema_history` e valide os dados consolidados.
7. Remova a variável ou volte seu valor para `false` antes das próximas inicializações.

A V2 verifica estados incompatíveis, finalidades inválidas, destinos ausentes em tokens de e-mail ainda
ativos, hashes inválidos e colisões entre as tabelas de tokens. Qualquer incompatibilidade gera erro
explícito e o PostgreSQL reverte toda a migração.

Quatro tokens históricos de confirmação de cadastro podem possuir `email_destino` nulo. Eles são
preservados sem preencher o destino com o e-mail atual: dois já foram consumidos e dois já foram revogados.
A estrutura consolidada permite destino nulo apenas para tokens de e-mail consumidos ou revogados. Novos
tokens de e-mail ativos continuam obrigados a possuir destino.

Depois da primeira migração bem-sucedida, remova
`MANTENSY_FLYWAY_BASELINE_ON_MIGRATE` do ambiente ou defina seu valor como `false`. Não reutilize uma
configuração com baseline habilitado em outros bancos.

## Validação posterior

Valide pelo menos:

- quantidade de registros em `token_usuario` igual ao inventário levantado antes da migração;
- sucesso das validações internas da V2 para hashes, relacionamentos, finalidades e datas;
- integrações ativas copiadas para `usuario.telegram_chat_id`;
- usuários desconectados com chat nulo e data de desvínculo preservada;
- `estado_polling_telegram`, `notificacao` e `autorizacao_oficina` preservadas;
- `integracao_telegram`, `token_confirmacao_email` e `token_vinculo_telegram` removidas pela V3.
