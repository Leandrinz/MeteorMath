# MeteorMath

## Como executar o projeto

Para executar o MeteorMath, é necessário iniciar primeiro o banco de dados PostgreSQL utilizando Docker e, em seguida, executar a aplicação Java com Gradle.

### 1. Iniciar o banco de dados

Primeiramente, abra o **Docker Desktop no Windows** e aguarde até que o Docker esteja em execução.

> **Importante:** Caso o Docker Desktop não esteja aberto, o comando de inicialização do banco poderá apresentar erros, pois o Docker Engine precisa estar ativo.

Abra o terminal na raiz do projeto `MeteorMath` e execute:

```bash
docker compose up -d
```

Esse comando irá iniciar o container PostgreSQL em segundo plano.

Para verificar se o banco está funcionando, execute:

```bash
docker compose ps
```

O container deverá apresentar o estado `Up` e, após a inicialização, `healthy`.

### 2. Executar a aplicação

Depois que o banco de dados estiver iniciado, entre na pasta `jogo`:

```bash
cd jogo
```

Execute a aplicação utilizando o Gradle Wrapper:

```bash
./gradlew run
```

No Windows PowerShell, também é possível utilizar:

```powershell
.\gradlew run
```

### 3. Configuração do banco de dados

O projeto utiliza PostgreSQL 18 através do Docker Compose.

Antes de iniciar o banco, verifique se o arquivo `.env` está configurado corretamente na raiz do projeto.

Caso o arquivo ainda não exista, utilize o `.env.example` como modelo e crie seu próprio `.env`.

Exemplo de configuração:

```env
POSTGRES_DB=meteormath
POSTGRES_USER=meteormath
POSTGRES_PASSWORD=coloque_sua_senha
POSTGRES_PORT=5436
```

**Atenção:** O arquivo `.env` contém credenciais locais e não deve ser enviado ao repositório.

### Resumo da inicialização

A sequência para executar o projeto é:

1. Abrir o Docker Desktop no Windows.
2. Abrir o terminal na raiz do projeto `MeteorMath`.
3. Executar `docker compose up -d`.
4. Entrar na pasta `jogo` com `cd jogo`.
5. Executar `./gradlew run` ou `.\gradlew run` no Windows.

