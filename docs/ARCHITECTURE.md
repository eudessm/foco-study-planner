# Arquitetura

## Visão geral

FOCO usa uma arquitetura em camadas pequena, adequada ao tamanho do produto e sem framework desnecessário.

```text
┌──────────────────────────┐
│ app / Console (CLI)      │  Entrada, menu, formatação e mensagens
└────────────┬─────────────┘
             │ chama casos de uso
┌────────────▼─────────────┐
│ application              │  StudyPlannerService + StudyRepository
└────────────┬─────────────┘
             │ manipula modelos
┌────────────▼─────────────┐
│ domain                   │  StudyGoal, StudySession, GoalProgress
└──────────────────────────┘
             ▲
             │ implementa o contrato
┌────────────┴─────────────┐
│ infrastructure           │  CsvStudyRepository
└──────────────────────────┘
```

## Decisões

- **Domínio sem dependência de armazenamento:** entidades validam seus próprios invariantes.
- **Serviço de aplicação:** centraliza regras de uso, como duplicidade, meta arquivada e data de sessão.
- **Repositório por contrato:** a aplicação depende de `StudyRepository`, não da implementação CSV.
- **Progresso derivado:** minutos estudados são calculados do histórico de sessões para evitar inconsistência entre total e lançamentos.
- **Tempo injetável:** `Clock` permite testar datas sem depender do relógio real.
- **Persistência legível:** dois arquivos CSV UTF-8 (`goals.csv` e `sessions.csv`) facilitam inspeção manual e cópia de segurança.
- **Substituição segura:** cada arquivo é gravado em temporário e movido para o destino; o sistema tenta `ATOMIC_MOVE` e usa substituição normal como fallback.

## Consistência e limites

O armazenamento é local e individual. A troca atômica protege cada arquivo de gravação parcial, mas duas gravações de arquivos distintos não constituem uma transação de banco de dados. Não há bloqueio para múltiplos processos concorrentes.
