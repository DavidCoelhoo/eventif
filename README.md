# EventIF — Sistema de Gestão de Eventos Acadêmicos (IFCE)

Aplicação web monolítica desenvolvida em **Java 21 + Spring Boot 3 + Thymeleaf + Spring Security 6 + Spring Data JPA + PostgreSQL** para o gerenciamento completo de eventos acadêmicos do Instituto Federal de Educação, Ciência e Tecnologia do Ceará (IFCE): divulgação pública, inscrição em atividades, controle de presença, emissão de certificados imprimíveis e administração de categorias e perfis.

---

## Equipe e Demonstração

- **Disciplina:** Tópicos em Java para a Web — IFCE Campus Fortaleza (Prof. Corneli Gomes Furtado Júnior)
- **Integrantes:**
  - _[Inserir Nome Completo — Matrícula]_
  - _[Inserir Nome Completo — Matrícula]_
- **Vídeo de Demonstração:** _[Inserir link do vídeo (YouTube não listado / Google Drive)]_

---

## Stack Tecnológica

- **Linguagem:** Java 21
- **Framework:** Spring Boot 3.5.7 (Maven)
- **Web & Views:** Spring Web MVC, Thymeleaf, `thymeleaf-extras-springsecurity6`, Bootstrap 5
- **Persistência:** Spring Data JPA (Hibernate) + PostgreSQL 16 (runtime) + H2 (escopo `test`)
- **Segurança:** Spring Security 6 + BCrypt (`BCryptPasswordEncoder`)
- **Validação & Produtividade:** Bean Validation (`spring-boot-starter-validation`) e Lombok
- **Containerização:** Docker (multi-stage build com Maven + Temurin 21 JRE) + Docker Compose

---

## Pré-requisitos

### Modo Docker (Recomendado)
- **Docker** 24+ e **Docker Compose** v2+

### Modo Manual (Local)
- **JDK 21** (Eclipse Temurin / OpenJDK 21)
- **Apache Maven** 3.8+ (ou uso do wrapper `./mvnw` incluído no repositório)
- **PostgreSQL 16** em execução local (ou container `db` do Docker Compose)

---

## Como Executar

### 1. Com Docker Compose (Recomendado — Sobe App + Banco)

Clone o repositório e, na raiz do projeto, execute:

```bash
docker compose up --build
```

O `docker-compose.yml` iniciará:
- **`db` (`eventif-db`)**: PostgreSQL 16 exposto na porta externa `5433` (mapeada para `5432` interna), com volume persistente e `healthcheck` (`pg_isready`).
- **`app` (`eventif-app`)**: build multi-stage da aplicação Spring Boot aguardando o banco ficar saudável, exposta na porta `8080`.

Após a inicialização, acesse no navegador:
**http://localhost:8080**

Para encerrar os containers:
```bash
docker compose down
```

### 2. Modo Manual (Sem Docker na Aplicação)

#### Opção A — Usando apenas o PostgreSQL do Docker Compose (porta `5433`)
```bash
docker compose up -d db
./mvnw spring-boot:run
```

#### Opção B — Usando PostgreSQL instalado localmente (ex.: porta `5432`)
1. Crie o usuário e o banco de dados no PostgreSQL:
```sql
CREATE USER eventif WITH PASSWORD 'eventif';
CREATE DATABASE eventif OWNER eventif;
```
2. Execute a aplicação apontando `SPRING_DATASOURCE_URL` para a porta local do seu PostgreSQL:
```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/eventif \
SPRING_DATASOURCE_USERNAME=eventif \
SPRING_DATASOURCE_PASSWORD=eventif \
./mvnw spring-boot:run
```
_(ou use `mvn spring-boot:run` caso possua Maven instalado globalmente; se o seu PostgreSQL local estiver na porta `5433`, basta rodar `./mvnw spring-boot:run` usando os valores padrão)_

3. Acesse **http://localhost:8080**.

### 3. Executando os Testes Automatizados (H2 em memória)

```bash
./mvnw test
```
_(ou `mvn test`)_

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

> Na rede interna do Docker Compose, o serviço `app` conecta automaticamente ao banco usando `jdbc:postgresql://db:5432/${POSTGRES_DB:-eventif}`.

---

## Usuários de Teste (Carga Inicial)

Na primeira execução com banco vazio (`DataInitializer`), são criados automaticamente os 3 perfis, 2 categorias, 2 eventos publicados com atividades e os seguintes usuários:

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

## Requisitos Atendidos, Extras e Pendências

### Requisitos Obrigatórios
- **100% implementados:** `RF01` a `RF14`, `RN01` a `RN07`, `RS01` a `RS07`, `RI01` a `RI03`, `RT01` a `RT05` e todas as 10 telas Thymeleaf.
- Arquitetura estritamente em camadas (`controller -> service -> repository`), validações com Bean Validation, proteção de rotas e de titularidade no servidor (`AccessDeniedException` → HTTP 403 com página dedicada `error/403.html`).

### Extras Implementados
- **EX02 (Choque de Horário):** Impede a inscrição de um participante em atividades cujos intervalos `[inicio, fim)` se sobreponham (permitindo atividades adjacentes).
- **EX04 (Testes Automatizados JUnit):** Suítes de integração em `src/test/java/br/edu/ifce/eventif/` usando H2 em memória, cobrindo todas as regras de negócio (`RN01`–`RN07`, `EX02`), proteção de titularidade (`RS05`/`RS06`), matriz de acesso por URL (`RS04`) e renderização das 10 telas Thymeleaf.

### O que não foi implementado / Pendências de Entrega
- **Extras opcionais não implementados:** `EX01` (lista de espera automática) e `EX03` (geração direta de arquivo `.pdf` no servidor — a emissão de certificado segue `RF14` via página HTML imprimível com `@media print` e `window.print()`).
- **Antes da entrega final:** preencher os nomes dos integrantes e o link do vídeo explicativo na seção **Equipe e Demonstração** acima e criar a tag final no repositório GitHub.
