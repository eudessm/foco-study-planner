# Publicação no GitHub (Windows)

O script `scripts/publish-to-github.ps1` foi preparado para publicar este projeto como um repositório público independente chamado `eudessm/foco-study-planner`.

## Pré-requisitos

- Git instalado e disponível no `PATH`.
- GitHub CLI (`gh`) instalado e autenticado na conta `eudessm`.
- `git config --global user.name` e `git config --global user.email` configurados.

## Passos

1. Extraia a pasta do projeto para `C:\Git\GitHub\foco-study-planner`.
2. Abra PowerShell nessa pasta.
3. Execute:

```powershell
Set-ExecutionPolicy -Scope Process Bypass -Force
.\scripts\publish-to-github.ps1
```

O publicador executa primeiro `test.ps1` e só continua se as verificações passarem. O publicador valida a conta autenticada, verifica se o nome do repositório já existe, recusa pastas que já tenham histórico Git, procura arquivos comuns de segredos, cria o repositório público, envia o commit e compara SHA e árvore de arquivos remotos.

**Proteção contra sobrescrita:** se o repositório já existir ou a pasta já contiver `.git`, o script interrompe o processo em vez de reutilizar ou alterar o histórico.
