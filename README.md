# EventIF — Sistema de Gestão de Eventos Acadêmicos (IFCE)

Aplicação web monolítica desenvolvida em **Java 21 + Spring Boot 3 + Thymeleaf + Spring Security 6 + Spring Data JPA + PostgreSQL** para o gerenciamento completo de eventos acadêmicos do Instituto Federal de Educação, Ciência e Tecnologia do Ceará (IFCE): divulgação pública, inscrição em atividades, controle de presença, emissão de certificados imprimíveis e administração de categorias e perfis.

---

## Equipe e Demonstração

- **Integrantes:**
  - _[Inserir Nome Completo — Matrícula]_
  - _[Inserir Nome Completo — Matrícula]_
- **Vídeo de Demonstração:** _[Inserir link do vídeo (YouTube / Google Drive)]_

---

## Stack Tecnológica

- **Linguagem:** Java 21
- **Framework:** Spring Boot 3.5.x (Maven)
- **Web & Views:** Spring Web MVC, Thymeleaf, `thymeleaf-extras-springsecurity6`, Bootstrap 5
- **Persistência:** Spring Data JPA (Hibernate) + PostgreSQL 16 (runtime) + H2 (escopo `test`)
- **Segurança:** Spring Security 6 + BCrypt (`BCryptPasswordEncoder`)
- **Validação & Produtividade:** Bean Validation (`spring-boot-starter-validation`) e Lombok
- **Containerização:** Docker (multi-stage build) + Docker Compose

---

## Pré-requisitos

### Modo Docker (Recomendado)
- Docker 24+ e Docker Compose v2+

### Modo Manual (Local)
- JDK 21 (Eclipse Temurin / OpenJDK 21)
- Apache Maven 3.8+ (ou uso do wrapper `./mvnw`)
- PostgreSQL 16 em execução local

---

## Como Executar

### 1. Com Docker Compose (Recomendado)

Na raiz do repositório, execute:

```bash
docker compose up --build
```

O `docker-compose.yml` iniciará:
- **`db`**: PostgreSQL 16 exposto na porta externa `5433` (mapeada para `5432` interna), com volume persistente e `healthcheck` (`pg_isready`).
- **`app`**: build multi-stage da aplicação Spring Boot aguardando o banco ficar saudável, exposta na porta `8080`.

Após a inicialização, acesse:
**http://localhost:8080**

Para encerrar os containers:
```bash
docker compose down
```

### 2. Modo Manual (Sem Docker)

1. Crie o banco de dados PostgreSQL `eventif` (ou configure as variáveis de ambiente abaixo).
2. Execute a aplicação via Maven:

```bash
./mvnw spring-boot:run
```
_(ou `mvn spring-boot:run` se tiver o Maven instalado globalmente)_

3. Acesse **http://localhost:8080**.

### 3. Executando os Testes Automatizados (H2 em memória)

```bash
mvn test
```

---

## Variáveis de Ambiente

| Variável | Descrição | Valor Padrão (Fallback) |
|---|---|---|
| `SPRING_DATASOURCE_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5433/eventif` |
| `SPRING_DATASOURCE_USERNAME` | Usuário do banco PostgreSQL | `eventif` |
| `SPRING_DATASOURCE_PASSWORD` | Senha do banco PostgreSQL | `eventif` |
| `POSTGRES_DB` | Nome do banco criado no container `db` | `eventif` |
| `POSTGRES_USER` | Usuário criado no container `db` | `eventif` |
| `POSTGRES_PASSWORD` | Senha criada no container `db` | `eventif` |

---

## Usuários de Teste (Carga Inicial)

Na primeira execução com banco vazio (`DataInitializer`), são criados automaticamente os perfis, 2 categorias, 2 eventos publicados com atividades e os seguintes usuários:

| Perfil | E-mail | Senha | Acesso Principal |
|---|---|---|---|
| **Administrador** (`ROLE_ADMIN`) | `admin@eventif.edu.br` | `123456` | `/admin/categorias`, `/admin/usuarios` |
| **Organizador** (`ROLE_ORGANIZADOR`) | `org@eventif.edu.br` | `123456` | `/organizador/eventos` (eventos, atividades e chamada) |
| **Participante** (`ROLE_PARTICIPANTE`) | `aluno@eventif.edu.br` | `123456` | `/participante/inscricoes` (inscrições e certificados) |

> Novos usuários cadastrados via `/cadastro` recebem automaticamente o perfil `ROLE_PARTICIPANTE`.

---

## Estrutura de Pacotes (`br.edu.ifce.eventif`)

```text
src/main/java/br/edu/ifce/eventif/
├── EventifApplication.java       # Classe principal Spring Boot
├── config/                       # SecurityConfig e DataInitializer
├── controller/                   # PublicoController, ParticipanteController, OrganizadorController, AdminController
├── exception/                    # RegraNegocioException
├── model/
│   ├── entity/                   # Perfil, Usuario, Categoria, Evento, Atividade, Inscricao
│   └── enums/                    # StatusEvento, TipoAtividade
├── repository/                   # Repositories Spring Data JPA com consultas derivadas e paginação
├── security/                     # CustomUserDetailsService (autenticação por e-mail)
└── service/                      # UsuarioService, EventoService, AtividadeService, InscricaoService, CategoriaService, DadosCertificado

src/main/resources/
├── application.properties        # Configuração PostgreSQL e Hibernate
├── static/css/style.css          # Estilos institucionais IFCE e @media print do certificado
└── templates/
    ├── fragments/layout.html     # Cabeçalho Bootstrap 5, menu dinâmico sec:authorize, alertas flash e rodapé
    ├── error/403.html            # Página de Acesso Negado (HTTP 403)
    ├── index.html                # Tela 1 — Listagem pública paginada com filtro por categoria
    ├── evento-detalhes.html      # Tela 2 — Detalhes do evento e programação com vagas restantes
    ├── login.html / cadastro.html# Tela 3 — Autenticação e auto-cadastro de participante
    ├── participante/             # Telas 4 e 5 — Minhas Inscrições e Certificado imprimível
    ├── organizador/              # Telas 6 a 9 — Meus Eventos, Formulário, Atividades e Chamada de Presença
    └── admin/                    # Tela 10 — Gestão de Categorias e Perfis de Usuários
```

---

## Regras de Negócio e Extras Implementados

- **RN01 a RN07:** Validação de e-mail único, consistência de datas de evento e atividade, inscrição apenas em eventos `PUBLICADO`, bloqueio de duplicidade e vagas esgotadas, cancelamento apenas antes do início da atividade e emissão de certificado somente para eventos `ENCERRADO` com presença confirmada.
- **Segurança (RS01–RS07):** Login por e-mail com BCrypt, controle de acesso por perfil, validação de titularidade (`RS05` e `RS06`) lançando `AccessDeniedException` (HTTP 403) com página dedicada `error/403.html`, e menu dinâmico via `sec:authorize`.
- **EX02 (Choque de Horário):** Impede a inscrição de um participante em duas atividades cujos intervalos `[inicio, fim)` se sobreponham (permitindo atividades adjacentes).
- **EX04 (Testes Automatizados JUnit):** Suíte de testes de integração em `src/test/java/br/edu/ifce/eventif/service/RegrasNegocioIntegrationTest.java` utilizando H2 em memória, cobrindo `RN01`, `RN02`, `RN03`, `RN04`, `RN05`, `RN06`, `RN07`, `RS05`, `RS06` e `EX02`.
