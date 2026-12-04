# Contribuindo

1. Use JDK 21.
2. Crie uma branch com nome descritivo.
3. Mantenha regras de negócio no serviço/domínio, não na interface de terminal.
4. Adicione testes para cada regra nova ou alterada.
5. Execute `mvn clean verify` e `scripts/test.ps1` (Windows) ou `scripts/test.sh` (Linux/macOS).
6. Não envie arquivos pessoais de `data/`, credenciais ou resultados de build.

Pull requests devem explicar o problema, a solução e como foi validada.
