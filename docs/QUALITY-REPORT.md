# Relatório de qualidade — FOCO 1.0.0

## Ambiente utilizado

- OpenJDK 21.0.12.
- Sistema Linux x86_64 no ambiente de validação desta entrega.
- Maven não disponível no ambiente; a suíte JUnit 5 não foi executada aqui.

## Verificações executadas

Comando:

```bash
./scripts/test.sh
```

Resultado: **13 verificações aprovadas, 0 falhas**.

| Área | Verificação |
|---|---|
| Cadastro | Criação de meta |
| Progresso | Soma dos minutos registrados |
| Progresso | Percentual limitado a 100% |
| Progresso | Tempo restante nunca negativo |
| Relatório | Quantidade de sessões na semana |
| Relatório | Soma de minutos na semana |
| Persistência | Recuperação dos dados após recriar o serviço |
| CSV | Preservação de vírgulas e aspas |
| Validação | Rejeição de meta ativa duplicada |
| Validação | Rejeição de sessão futura |
| Validação | Rejeição de sessão acima de 1.440 minutos |
| Arquivamento | Metas arquivadas ocultas na listagem padrão |
| Arquivamento | Bloqueio de novas sessões em meta arquivada |

## Verificação manual da interface

O modo demonstração foi executado com três metas fictícias (Java, Spring Boot e SAP Fiori). A aplicação apresentou a listagem de metas, percentuais, prazos, resumo semanal e distribuição por categoria. Os arquivos `goals.csv` e `sessions.csv` foram criados no diretório de demonstração.

## Não executado

- `mvn test` / JUnit 5: Maven não estava instalado neste ambiente.
- GitHub Actions: depende da publicação do repositório.
- Validação no Windows PowerShell e GitHub Desktop: os scripts foram incluídos, mas não foram executados neste ambiente Linux.

Os itens não executados não são apresentados como aprovados.
