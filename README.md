# Calculadora de Preços de Medicamentos - Service

## 📋 Descrição do Projeto

O **Calculadora de Medicamentos Service** é uma aplicação backend desenvolvida em **Java 17** com **Spring Boot 2.6.4** que implementa o cálculo e conversão de preços de medicamentos conforme as regras da **ANVISA** (Agência Nacional de Vigilância Sanitária) e da **CMED** (Câmara de Regulação do Mercado de Medicamentos).

Este serviço é uma versão **standalone** que utiliza um banco de dados embarcado **H2** para armazenamento das alíquotas e parâmetros de conversão, não requerendo dependências externas ou autenticação para funcionamento.

---

## 🎯 Propósito

O sistema tem como objetivo principal:

1. **Calcular preços de medicamentos** conforme as diferentes alíquotas de ICMS vigentes no Brasil
2. **Converter preços entre diferentes modalidades**: PF (Preço de Fábrica), PMC (Preço Máximo ao Consumidor) e PMVG (Preço Máximo de Venda ao Governo)
3. **Aplicar regras de negócio específicas** da CMED, incluindo o CAP (Coeficiente de Adequação de Preço)
4. **Gerar listas de preços** nos formatos oficiais PMC e PMVG com indicadores especiais

---

## 🏗️ Arquitetura

### Estrutura de Camadas

```
┌─────────────────────────────────────────────────────────┐
│                    Controller Layer                      │
│              ConversaoPrecoController                    │
└─────────────────────────┬───────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────┐
│                    Service Layer                         │
│  ConversaoPrecoService │ ConsultarListaService │ CapService
└─────────────────────────┬───────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────┐
│              Strategy Layer (Padrão Strategy)            │
│  PFConversionStrategy │ PMCConversionStrategy │ PMVG... │
└─────────────────────────┬───────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────┐
│                  Repository Layer                        │
│    AliquotaRepository │ ParametrizacaoCapRepository     │
└─────────────────────────┬───────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────┐
│                   Database (H2)                          │
│                   Schema: CALCP                          │
└─────────────────────────────────────────────────────────┘
```

---

## 📊 Modelo de Dados

### Entidades Principais

| Entidade | Tabela | Descrição |
|----------|--------|-----------|
| `Aliquota` | `TB_ALIQUOTA` | Alíquotas de ICMS para cálculo de preços |
| `TipoAliquota` | `TD_TIPO_ALIQUOTA` | Tipos de alíquota (0%, 12%, 17%, 18%, etc.) |
| `TipoLcct` | `TD_TIPO_LCCT` | Tipos de LCCT (Positiva, Negativa, Neutra) |
| `TipoPreco` | `TD_TIPO_PRECO` | Tipos de preço (Fábrica, Máximo ao Consumidor) |
| `ParametrizacaoCap` | `TD_PARAMETRIZACAO_CAP` | Coeficiente de Adequação de Preço (CAP) |

### Relacionamentos

```
TB_ALIQUOTA
    ├── CO_TIPO_ALIQUOTA → TD_TIPO_ALIQUOTA (FK)
    ├── CO_TIPO_LCCT     → TD_TIPO_LCCT (FK)
    └── CO_TIPO_PRECO    → TD_TIPO_PRECO (FK)
```

---

## 📜 Regras de Negócio

### 1. Tipos de Preço

| Sigla | Nome Completo | Descrição |
|-------|---------------|-----------|
| **PF** | Preço de Fábrica | Preço de venda do fabricante ao distribuidor/varejista |
| **PMC** | Preço Máximo ao Consumidor | Preço máximo permitido ao consumidor final |
| **PMVG** | Preço Máximo de Venda ao Governo | Preço máximo para compras governamentais (com desconto CAP) |

### 2. Tipo de LCCT (Lista de Comercialização com Crédito Tributário)

| Código | Descrição | Aplicação |
|--------|-----------|-----------|
| **Positiva** | Lista Positiva | Medicamentos com benefício fiscal |
| **Negativa** | Lista Negativa | Medicamentos sem benefício fiscal |
| **Neutra** | Lista Neutra | Medicamentos neutros |

### 3. Fórmulas de Conversão

#### 3.1 Conversão PF (Preço de Fábrica)
```
PF = PF0 × Fator de Conversão (Alíquota)
```
Onde:
- `PF0` = Preço de Fábrica com 0% de ICMS
- `Fator de Conversão` = Valor da alíquota obtido do banco de dados

#### 3.2 Conversão PMC (Preço Máximo ao Consumidor)
```
PMC = PF ÷ Fator de Conversão PMC
```
Onde:
- `PF` = Preço de Fábrica já convertido para a alíquota desejada
- `Fator de Conversão PMC` = Fator específico para conversão ao consumidor

#### 3.3 Conversão PMVG (Preço Máximo de Venda ao Governo)
```
PMVG = PF × (1 - CAP)
```
Ou equivalentemente:
```
PMVG = PF - (PF × CAP)
```
Onde:
- `PF` = Preço de Fábrica convertido
- `CAP` = Coeficiente de Adequação de Preço (ex: 0,2153 = 21,53%)

### 4. CAP (Coeficiente de Adequação de Preço)

O **CAP** é um desconto obrigatório aplicado às compras de medicamentos pelo governo. O valor é armazenado na tabela `TD_PARAMETRIZACAO_CAP` como fração decimal (ex: 0,2153 para 21,53%).

**Aplicação:**
- Compras por órgãos da administração pública direta e indireta
- Fundações e organizações sociais
- Entidades filantrópicas

### 5. Regras Especiais para Lista PMC

| Condição | Regra |
|----------|-------|
| **Confaz 87** | Adiciona indicador "*" aos preços PF |
| **ICMS 0%** | Adiciona indicador "*" aos preços PF e PMC |
| **Restrição Hospitalar** | Oculta preços PMC (exceto GGREMs especiais) |

### 6. Regras Especiais para Lista PMVG

| Condição | Regra |
|----------|-------|
| **Alíquota 0%** | PF0 e PMVG0 apresentados sem formatação especial |
| **Confaz 87 ou ICMS 0%** | Adiciona indicador "*" aos demais preços |

---

## 🔌 API REST - Endpoints

### Base URL
```
http://localhost:8080/api/v1/calculadora
```

### Endpoints Disponíveis

#### 1. Conversão Simples
```http
GET /converter/simples
```
**Parâmetros:**
| Nome | Tipo | Obrigatório | Descrição |
|------|------|-------------|-----------|
| `precoPF0` | BigDecimal | Sim | Preço de fábrica com 0% de imposto |
| `dsTipoAliquota` | String | Sim | Tipo de alíquota (ex: "0%", "18%", "20%") |
| `dsTipoLcct` | String | Sim | Tipo LCCT (Positiva, Negativa, Neutra) |
| `dsTipoPreco` | String | Sim | Tipo de preço (Fábrica, Máximo ao Consumidor, Máximo ao Governo) |

**Exemplo:**
```bash
curl "http://localhost:8080/api/v1/calculadora/converter/simples?precoPF0=100.00&dsTipoAliquota=18%25&dsTipoLcct=Positiva&dsTipoPreco=Fábrica"
```

---

#### 2. Conversão para Todas as Alíquotas
```http
GET /converter/todas-aliquotas
```
**Parâmetros:**
| Nome | Tipo | Obrigatório | Descrição |
|------|------|-------------|-----------|
| `precoPF0` | BigDecimal | Sim | Preço de fábrica com 0% de imposto |
| `dsTipoLcct` | String | Sim | Tipo LCCT (Positiva, Negativa, Neutra) |

**Retorno:** Lista completa com PF, PMC e PMVG para todas as alíquotas vigentes.

---

#### 3. Conversão para Lista PMC
```http
GET /converter/todas-aliquotas/listaPMC
```
**Parâmetros:**
| Nome | Tipo | Obrigatório | Default | Descrição |
|------|------|-------------|---------|-----------|
| `precoPF0` | BigDecimal | Sim | - | Preço de fábrica com 0% de imposto |
| `dsTipoLcct` | String | Sim | - | Tipo LCCT |
| `confaz87` | String | Não | "Não" | Produto sob Convênio Confaz 87 |
| `icms0pc` | String | Não | "Não" | Produto com ICMS 0% |
| `restricaoHospitalar` | String | Não | "Não" | Restrição hospitalar |
| `codigoGgrem` | String | Não | - | Código GGREM do produto |

---

#### 4. Conversão para Lista PMVG
```http
GET /converter/todas-aliquotas/listaPMVG
```
**Parâmetros:**
| Nome | Tipo | Obrigatório | Default | Descrição |
|------|------|-------------|---------|-----------|
| `precoPF0` | BigDecimal | Sim | - | Preço de fábrica com 0% de imposto |
| `dsTipoLcct` | String | Sim | - | Tipo LCCT |
| `confaz87` | String | Não | "Não" | Produto sob Convênio Confaz 87 |
| `icms0pc` | String | Não | "Não" | Produto com ICMS 0% |

---

#### 5. Consultar Todas as Alíquotas
```http
GET /resgatarAliquotas/todas
```
**Retorno:** Lista de todas as alíquotas cadastradas com suas descrições.

---

## 🛠️ Tecnologias Utilizadas

| Tecnologia | Versão | Finalidade |
|------------|--------|------------|
| Java | 17 | Linguagem de programação |
| Spring Boot | 2.6.4 | Framework principal |
| Spring Data JPA | - | Acesso a dados |
| H2 Database | Runtime | Banco de dados embarcado |
| Lombok | 1.18.34 | Redução de boilerplate |
| SpringDoc OpenAPI | 1.8.0 | Documentação da API (Swagger) |
| Maven | - | Gerenciamento de dependências |

---

## 🚀 Como Executar

### Pré-requisitos
- Java 17 ou superior
- Maven 3.6+

### Compilação
```bash
mvn clean package
```

### Execução
```bash
java -jar target/calculadora-standalone-1.0.0.jar
```

### Acessos
| Recurso | URL |
|---------|-----|
| API | http://localhost:8080/api/v1/calculadora |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| H2 Console | http://localhost:8080/h2-console |
| Health Check | http://localhost:8080/actuator/health |

---

## 📁 Estrutura do Projeto

```
calculadora-medicamentos-service/
├── src/
│   └── main/
│       ├── java/org/carlossousa/
│       │   ├── Application.java           # Ponto de entrada
│       │   ├── config/                    # Configurações (CORS, OpenAPI)
│       │   ├── controller/                # Controllers REST
│       │   ├── dto/                       # Data Transfer Objects
│       │   ├── entity/                    # Entidades JPA
│       │   ├── repository/                # Repositórios Spring Data
│       │   ├── service/                   # Serviços de negócio
│       │   │   └── strategy/              # Estratégias de conversão
│       │   └── util/                      # Utilitários
│       └── resources/
│           ├── application.yaml           # Configurações da aplicação
│           ├── schema.sql                 # DDL do banco de dados
│           └── data.sql                   # Dados iniciais
├── data/                                  # Banco H2 persistido
├── pom.xml                                # Dependências Maven
└── AI-RULES.txt                           # Regras para desenvolvimento
```

---

## 🔒 Licença

Este projeto está licenciado sob a **GNU General Public License v3.0**.

---

## 👤 Autor

**Carlos Sousa**  
GitHub: [@stereothread](https://github.com/stereothread)

---

## 📝 Notas Adicionais

### Modo de Compatibilidade Oracle
O banco H2 está configurado no modo Oracle (`MODE=Oracle`) para manter compatibilidade com o banco de dados de produção da ANVISA.

### Cache de Alíquotas
O sistema implementa cache em memória para as alíquotas e o valor do CAP, melhorando a performance em operações de batch.

### Padrão Strategy
A conversão de preços utiliza o **padrão Strategy**, permitindo extensibilidade fácil para novos tipos de preço no futuro.
