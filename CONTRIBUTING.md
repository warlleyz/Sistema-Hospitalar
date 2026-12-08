# Como contribuir

Use o README para executar a aplicação e navegar pela documentação da Sprint 3.
O diagrama da Sprint 2 continua disponível em `docs/diagrama-classes.md`.

Trabalhe em uma branch própria e descreva no PR o comportamento alterado e os testes
executados. Preserve a autoria e o histórico dos integrantes. Alterações de contrato
entre módulos devem ser combinadas com os responsáveis.

Execute `mvnw clean verify` em `backend/` antes da integração. Não edite migrações
já aplicadas: adicione novas. Não versione banco local, credenciais ou arquivos de
build. O Maven empacota as telas de `frontend/` sob `/app/`.
