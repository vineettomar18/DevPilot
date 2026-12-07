# 🚀 DevPilot — AI-Powered Developer Assistant

DevPilot is an AI-powered developer assistant designed to help developers understand, analyze, and improve their code repositories using Generative AI and Retrieval-Augmented Generation (RAG).

It integrates GitHub repositories with AI-powered tools to provide code reviews, architecture visualization, and automated unit test generation.

---

## ✨ Features

### 1. AI Code Review
- Analyze source code using AI.
- Identify potential bugs and code-quality issues.
- Generate actionable suggestions.
- Display relevant source citations.

### 2. AI Architecture Generator
- Analyze repository code context.
- Generate architecture diagrams using Mermaid.
- Visualize components and their relationships.
- Explore source files through GitHub links.

### 3. AI Test Generator
- Generate JUnit 5 unit test cases.
- Generate Java test code.
- Cover normal, boundary, and negative scenarios.
- Copy or download generated test files.

### 4. GitHub Integration
- Authenticate using GitHub OAuth2.
- Connect GitHub repositories.
- Index repository source code.
- Retrieve relevant code context for AI analysis.

### 5. RAG-Based Code Understanding
- Store code embeddings in PostgreSQL with pgvector.
- Retrieve relevant code chunks using semantic search.
- Provide repository-aware context to AI features.

---

## 🛠️ Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | Next.js, React, TypeScript |
| UI | Tailwind CSS, shadcn/ui |
| Backend | Java 21, Spring Boot |
| AI Integration | Spring AI, Google Gemini |
| Embeddings | Gemini Embedding |
| Database | PostgreSQL |
| Vector Database | pgvector |
| Authentication | GitHub OAuth2 |
| API Communication | REST APIs |
| Containerization | Docker, Docker Compose |
| Architecture Diagrams | Mermaid |

---

## 🏗️ Project Structure

```text
DevPilot/
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/devpilot/
│   │   │   │   ├── config/
│   │   │   │   ├── controllers/
│   │   │   │   ├── dto/
│   │   │   │   ├── entity/
│   │   │   │   ├── exceptions/
│   │   │   │   ├── repository/
│   │   │   │   ├── security/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   └── test/
│   └── pom.xml
│
├── client/
│   └── devpilot-frontend/
│       ├── app/
│       ├── components/
│       ├── hooks/
│       ├── lib/
│       └── public/
│
├── docker/
│   └── postgres/
│       └── init-extensions.sql
│
├── docker-compose.yml
├── .gitignore
└── README.md
```

---

## ⚙️ Prerequisites

Install the following before running DevPilot:

- Java 21 or later
- Node.js and npm
- Docker Desktop
- Git
- IntelliJ IDEA or another Java IDE
- VS Code
- Google Gemini API key
- GitHub OAuth application credentials

---

## 🚀 Getting Started

### 1. Clone the Repository

```bash
git clone https://github.com/vineettomar18/DevPilot.git
cd DevPilot
```

### 2. Configure Environment Variables

Create a `.env` file in the project root.

Add your own credentials:

```env
# PostgreSQL
POSTGRES_DB=devpilot_db
POSTGRES_USER=devpilot
POSTGRES_PASSWORD=your_database_password

# Google Gemini
GEMINI_API_KEY=your_gemini_api_key

# GitHub OAuth
GITHUB_CLIENT_ID=your_github_client_id
GITHUB_CLIENT_SECRET=your_github_client_secret

# Application Security
TOKEN_ENCRYPTOR_PASSWORD=your_secure_encryption_password
TOKEN_ENCRYPTOR_SALT=your_secure_salt

# Frontend
FRONTEND_URL=http://localhost:3000
CORS_ALLOWED_ORIGINS=http://localhost:3000
```

**Important:** Never commit `.env` files, API keys, OAuth secrets, or production credentials to GitHub.

Configure the same required environment variables in your backend run configuration if you launch Spring Boot directly through IntelliJ IDEA.

### 3. Start PostgreSQL Using Docker

From the project root:

```bash
docker compose up -d
```

Verify the container:

```bash
docker ps
```

### 4. Run the Backend

Open the `backend` folder in IntelliJ IDEA.

Configure the required environment variables and run:

`DevpilotBackendApplication.java`

Backend URL:

```text
http://localhost:8080
```

### 5. Run the Frontend

Open a terminal in the frontend directory:

```bash
cd client/devpilot-frontend
```

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm run dev
```

Frontend URL:

```text
http://localhost:3000
```

---

## 🧠 How DevPilot Works

1. The developer authenticates through GitHub OAuth2.
2. A GitHub repository is selected.
3. DevPilot indexes the repository source files.
4. Code is divided into chunks and converted into vector embeddings.
5. Embeddings are stored in PostgreSQL using pgvector.
6. When an AI tool is requested, relevant repository context is retrieved.
7. Google Gemini processes the context and generates the requested output.

---

## 🔌 API Overview

| Feature | Method | Endpoint |
|---|---|---|
| AI Code Review | POST | `/api/code-review` |
| Architecture Generator | POST | `/api/architecture/generate` |
| Test Generator | POST | `/api/test-generator/generate` |

---

## 🔮 Future Improvements

- Improve repository-wide code understanding.
- Add additional programming language support.
- Improve generated test validation and execution.
- Add more advanced code-quality analysis.
- Improve indexing performance for large repositories.

---

## 👨‍💻 Author

**Vineet Taumar**

GitHub: [@vineettomar18](https://github.com/vineettomar18)

---

## 📄 License

This project is currently available without a declared open-source license. All rights are reserved by the author unless a license is added.
