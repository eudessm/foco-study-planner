# FOCO — Study Planner

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Build](https://img.shields.io/badge/build-Maven-6D3A8A?logo=apachemaven&logoColor=white)
![Tests](https://img.shields.io/badge/verification-13%20checks%20passed-248A5A)
![License](https://img.shields.io/badge/license-MIT-blue)

**Um planejador de estudos em Java 21, executado no terminal, com metas, registro de sessões, persistência CSV e acompanhamento de progresso.**

> Projeto de portfólio independente, desenvolvido para demonstrar fundamentos de Java, orientação a objetos, separação de responsabilidades, validação de regras de negócio, persistência de dados e testes automatizados.

[English version](#english)

## O problema

Planos de estudo costumam ficar espalhados entre anotações e planilhas. O FOCO oferece um fluxo pequeno e rastreável: definir uma meta, registrar o tempo realmente estudado e acompanhar a evolução por semana.

## Funcionalidades

- Cadastro de metas por assunto/categoria, carga horária e prazo.
- Registro de sessões vinculadas a uma meta.
- Progresso calculado a partir das sessões registradas, sem duplicar totais persistidos.
- Resumo semanal com tempo total, quantidade de sessões e distribuição por categoria.
- Histórico das sessões mais recentes.
- Arquivamento de metas sem apagar o histórico.
- Persistência local em CSV UTF-8, com escrita por arquivo temporário e substituição atômica quando suportada.
- Validação de entradas, rejeição de sessões futuras, duplicidade de metas ativas e sessões em metas arquivadas.

## Tecnologias e conceitos

- Java 21 (records, `java.time`, `java.nio.file`, Streams e coleções).
- Maven para build e testes JUnit 5.
- CSV sem biblioteca externa, com escape de vírgulas e aspas.
- Arquitetura em camadas: domínio, aplicação, infraestrutura e interface CLI.
- `Clock` injetável para regras de data determinísticas nos testes.

A aplicação não exige bibliotecas externas em tempo de execução. Maven e JUnit 5 são usados no ciclo de build/testes.

## Requisitos

- JDK 21 ou superior.
- Maven 3.9 ou superior para `mvn test` e `mvn package`.
- O verificador independente também pode ser executado somente com o JDK.

## Executar

### Windows PowerShell

```powershell
Set-ExecutionPolicy -Scope Process Bypass -Force
.\scripts\run.ps1
```

### Linux / macOS

```bash
./scripts/run.sh
```

A aplicação cria a pasta `data/` no diretório atual. Para explorar o projeto com registros fictícios, execute `./scripts/run.sh --demo` (Windows: `./scripts/run.ps1 -Demo`). O modo demonstração usa `data-demo/`, separado dos seus dados normais. Para usar outro caminho de dados no modo demonstração, passe-o depois de `--demo`.

## Testes

### Suíte JUnit 5

```bash
mvn test
```

### Verificador independente do Maven

Windows PowerShell:

```powershell
.\scripts\test.ps1
```

Linux / macOS:

```bash
./scripts/test.sh
```

**Resultado verificado neste ambiente:** compilação Java 21 concluída e 13 verificações independentes aprovadas, com 0 falhas. A suíte JUnit 5 está incluída no projeto; não foi executada localmente neste ambiente porque Maven não está instalado.

## Estrutura

```text
src/
├── main/java/com/foco/planner/
│   ├── app/              # Interface de terminal e ponto de entrada
│   ├── application/      # Casos de uso e contrato do repositório
│   ├── domain/           # Entidades e modelos de progresso
│   └── infrastructure/  # Persistência CSV
├── test/java/            # Testes JUnit 5
└── test-support/         # Verificador sem dependências externas
scripts/                  # Execução e validação no Windows e Unix
.github/workflows/        # Pipeline de CI
```

## Regras de negócio demonstradas

1. Uma meta ativa não pode duplicar o título de outra meta ativa (comparação sem diferenciar maiúsculas/minúsculas).
2. Uma sessão deve apontar para uma meta existente e não arquivada.
3. A data de uma sessão não pode estar no futuro.
4. A duração de uma sessão deve estar entre 1 e 1.440 minutos.
5. O progresso é calculado a partir das sessões e limitado a 100%; o tempo restante nunca fica negativo.
6. Arquivar uma meta mantém suas sessões e impede novos registros nela.

## Escopo e limitações

- Aplicação local de terminal; não há interface web, autenticação, sincronização em nuvem ou integração SAP.
- Os arquivos CSV são destinados a uso local individual, não a escrita concorrente por múltiplos processos.
- O formato de persistência é simples e legível para facilitar inspeção e portabilidade.

## Próximas evoluções possíveis

- API REST com Spring Boot e banco relacional.
- Interface web com JavaScript.
- Importação/exportação de relatórios.
- Metas recorrentes e alertas de prazo.

Essas evoluções não fazem parte da versão atual.

## Licença

Distribuído sob a licença MIT. Consulte [LICENSE](LICENSE).

---

<a id="english"></a>

# FOCO — Study Planner (English)

**A Java 21 terminal application to plan study goals, record sessions, persist data in CSV files, and review weekly progress.**

## Highlights

- Create study goals with a category, target duration, and deadline.
- Record dated sessions against existing goals.
- Calculate progress from session history instead of storing duplicated totals.
- Review weekly study time, session count, and time by category.
- Browse recent sessions and archive goals without deleting history.
- Persist UTF-8 CSV files with quoted-field escaping and safe file replacement.
- Enforce business rules for duplicate active goals, future sessions, archived goals, and session duration.

## Stack

Java 21, Maven, JUnit 5, Java Time API, NIO file operations, Streams, and a small layered architecture. The application has no third-party runtime dependencies.

## Quick start

```bash
./scripts/run.sh
```

On Windows PowerShell:

```powershell
.\scripts\run.ps1
```

To start with fictional sample records, append `--demo` to the shell command or use `-Demo` in PowerShell. Run the JUnit suite with `mvn test`, or use `./scripts/test.sh` (PowerShell: `./scripts/test.ps1`) for the dependency-free verification runner.

## Verification

The Java 21 application compiled successfully in the available environment. The dependency-free verification runner completed **13 checks with 0 failures**. The JUnit 5 suite is included but was not run in this environment because Maven is not installed.

## License

MIT. See [LICENSE](LICENSE).
