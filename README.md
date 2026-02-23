# 🤝 ReferralBridge

> **The referral network that levels the playing field for job seekers.**

Getting a job referral is the #1 way to get hired — but most people don't know anyone inside the companies they want to work at. **ReferralBridge** fixes that. It connects job seekers with verified employees who are willing to refer them, using a smart matching engine to surface the best connections.

---

## 🎯 Problem It Solves

- **For Job Seekers:** Stop sending resumes into the void. Find real people inside your target companies who are willing to refer you.
- **For Employees:** Help talented people get their shot. Manage your referral bandwidth and build your professional reputation.

---

## ✨ Features

### Core
- 🔐 **JWT Authentication** — Secure login/register with access + refresh tokens, email verification, and password reset
- 👤 **Role-based Access** — Separate flows for Job Seekers, Employees, and Admins
- 📨 **Referral Lifecycle** — Full tracking from request → accepted → referred → hired
- ⭐ **Reputation System** — Dynamic scoring system with badges (Newcomer → Active → Trusted → Champion → Legend)

### Smart Matching Engine
- 📊 **Multi-factor scoring algorithm** across company match, role alignment, reputation, and slot availability
- 🎯 **Ranked recommendations** — Job seekers see employees sorted by compatibility score
- 🔍 **Company discovery** — Browse companies with active referrers

### Operations
- 📧 **Email Notifications** — Triggered emails for every state transition (request, accept, reject, referred, hired)
- ⏰ **Scheduled Jobs** — Auto-expire stale requests, reset monthly referral quotas
- 📖 **Swagger UI** — Full interactive API docs at `/swagger-ui.html`
- 🐳 **Docker Ready** — Local dev with docker-compose, production with AWS ECR + EC2
- 🔄 **CI/CD Pipeline** — GitHub Actions: test → build → push to ECR → deploy to EC2

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| Auth | Spring Security + JWT (JJWT) |
| Database | PostgreSQL 15 |
| ORM | Spring Data JPA / Hibernate |
| Testing | JUnit 5 + Mockito + Spring Test |
| Docs | SpringDoc OpenAPI (Swagger UI) |
| Build | Maven |
| Container | Docker + Docker Compose |
| CI/CD | GitHub Actions |
| Cloud | AWS EC2 + RDS + ECR |
| Email | JavaMailSender (SMTP) |

---

## 🚀 Quick Start (Local with Docker)

### Prerequisites
- Docker & Docker Compose installed

```bash
# 1. Clone
git clone https://github.com/yourusername/referralbridge.git
cd referralbridge

# 2. Start everything (app + postgres + mailhog)
docker-compose up --build

# 3. API is ready at:
#    http://localhost:8080/swagger-ui.html  ← interactive docs
#    http://localhost:8025                  ← email catcher (MailHog)
```

That's it! 🎉

---

## 💻 Local Development (without Docker)

### Prerequisites
- Java 17+
- Maven 3.8+
- PostgreSQL running locally

```bash
# 1. Create the database
psql -U postgres -c "CREATE DATABASE referralbridge;"

# 2. Set environment variables (or update application.yml)
export DB_URL=jdbc:postgresql://localhost:5432/referralbridge
export DB_USERNAME=postgres
export DB_PASSWORD=postgres

# 3. Run
mvn spring-boot:run

# 4. Run tests
mvn test
```

---

## ☁️ AWS Deployment Guide

### Infrastructure Setup

1. **Create RDS PostgreSQL instance**
   - Engine: PostgreSQL 15
   - Instance: db.t3.micro (free tier)
   - Note the endpoint URL

2. **Create EC2 instance**
   - AMI: Ubuntu 22.04 LTS
   - Type: t3.micro (free tier)
   - Open ports: 22 (SSH), 80 (HTTP), 8080 (App), 443 (HTTPS)
   - Install Docker: `sudo apt install docker.io`

3. **Create ECR Repository**
   ```bash
   aws ecr create-repository --repository-name referralbridge --region ap-south-1
   ```

### GitHub Secrets Setup

Go to your repo → Settings → Secrets and add:

| Secret | Value |
|--------|-------|
| `AWS_ACCESS_KEY_ID` | Your IAM user access key |
| `AWS_SECRET_ACCESS_KEY` | Your IAM user secret key |
| `ECR_REGISTRY` | `<account-id>.dkr.ecr.ap-south-1.amazonaws.com` |
| `EC2_HOST` | Your EC2 public IP |
| `EC2_USER` | `ubuntu` |
| `EC2_SSH_KEY` | Contents of your `.pem` file |
| `DB_URL` | `jdbc:postgresql://<rds-endpoint>:5432/referralbridge` |
| `DB_USERNAME` | Your RDS username |
| `DB_PASSWORD` | Your RDS password |
| `JWT_SECRET` | 32+ char secret key |
| `MAIL_HOST` | `smtp.gmail.com` |
| `MAIL_USERNAME` | Your Gmail address |
| `MAIL_PASSWORD` | Your Gmail App Password |
| `FRONTEND_URL` | Your frontend URL |

### Deploy
```bash
git push origin main
# GitHub Actions handles the rest!
```

---

## 📡 API Endpoints

### Authentication
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/v1/auth/register` | ❌ | Register (JOB_SEEKER or EMPLOYEE) |
| POST | `/api/v1/auth/login` | ❌ | Login, returns JWT |
| POST | `/api/v1/auth/refresh` | ❌ | Refresh access token |
| POST | `/api/v1/auth/logout` | ✅ | Invalidate tokens |
| GET | `/api/v1/auth/me` | ✅ | Get current user |
| POST | `/api/v1/auth/forgot-password` | ❌ | Send reset email |
| POST | `/api/v1/auth/reset-password` | ❌ | Reset with token |

### Profiles
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/v1/employee/profile` | EMPLOYEE | Create/update profile |
| GET | `/api/v1/employee/profile/me` | EMPLOYEE | Get my profile |
| POST | `/api/v1/jobseeker/profile` | JOB_SEEKER | Create/update profile |
| GET | `/api/v1/jobseeker/profile/me` | JOB_SEEKER | Get my profile |
| GET | `/api/v1/jobseeker/matches` | JOB_SEEKER | Get smart-matched employees |
| GET | `/api/v1/public/companies` | ❌ | Companies with referrers |
| GET | `/api/v1/public/employees/search?company=X` | ❌ | Search employees |

### Referrals
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/v1/referrals/send` | JOB_SEEKER | Send referral request |
| POST | `/api/v1/referrals/{id}/respond` | EMPLOYEE | Accept or reject |
| POST | `/api/v1/referrals/{id}/mark-referred` | EMPLOYEE | Mark as submitted |
| POST | `/api/v1/referrals/{id}/mark-hired` | BOTH | Report hire |
| POST | `/api/v1/referrals/{id}/withdraw` | JOB_SEEKER | Withdraw request |
| GET | `/api/v1/referrals/my-requests` | JOB_SEEKER | My sent requests |
| GET | `/api/v1/referrals/incoming` | EMPLOYEE | My received requests |
| GET | `/api/v1/referrals/dashboard` | BOTH | Stats + reputation |

---

## 🧮 Smart Matching Algorithm

When a job seeker requests matches, each employee is scored out of 100:

```
Score = Company Match (30pts)
      + Role Alignment (25pts)
      + Employee Reputation (20pts)
      + Slot Availability (15pts)
      + Profile Completeness (10pts)
```

- **Company Match:** Exact company name = 30pts, partial match = 15pts
- **Role Alignment:** How well the employee's referring roles match seeker's target roles
- **Reputation:** Based on response rate and successful hire history
- **Slot Availability:** Penalizes employees nearing their monthly referral limit
- **Profile Completeness:** Rewards fully filled profiles (LinkedIn, resume, bio)

---

## 🏆 Reputation & Badges

| Badge | Requirement |
|-------|-------------|
| 🆕 Newcomer | New user, default badge |
| ⚡ Active | Score ≥ 40 |
| ✅ Trusted | Score ≥ 60, 5+ interactions |
| 🏆 Champion | Score ≥ 75, 10+ interactions |
| 👑 Legend | Score ≥ 90, 20+ interactions |

---

## 📁 Project Structure

```
src/
├── main/java/com/referralbridge/
│   ├── ReferralBridgeApplication.java
│   ├── config/
│   │   ├── SecurityConfig.java        # Spring Security + CORS
│   │   └── SwaggerConfig.java         # OpenAPI docs
│   ├── controller/
│   │   ├── AuthController.java        # Auth endpoints
│   │   ├── ProfileController.java     # Profile + matching endpoints
│   │   └── ReferralController.java    # Referral lifecycle endpoints
│   ├── dto/
│   │   ├── request/                   # Validated input DTOs
│   │   └── response/                  # API response DTOs
│   ├── entity/
│   │   ├── User.java                  # Base user (implements UserDetails)
│   │   ├── EmployeeProfile.java       # Employee data
│   │   ├── JobSeekerProfile.java      # Job seeker data
│   │   ├── ReferralRequest.java       # Core referral entity
│   │   ├── ReputationScore.java       # Scoring + badges
│   │   └── RefreshToken.java          # JWT refresh tokens
│   ├── exception/                     # Custom exceptions + global handler
│   ├── repository/                    # Spring Data JPA repositories
│   ├── security/
│   │   ├── JwtUtil.java               # Token generation/validation
│   │   └── JwtAuthFilter.java         # Request filter
│   └── service/impl/
│       ├── AuthService.java           # Auth business logic
│       ├── ProfileService.java        # Profile management
│       ├── ReferralService.java       # Referral lifecycle + scheduled jobs
│       ├── MatchingEngineService.java # Smart matching algorithm ⭐
│       └── EmailService.java          # Async email notifications
└── test/
    ├── MatchingEngineServiceTest.java  # Unit tests
    └── AuthIntegrationTest.java       # Integration tests
```

---

## 🧪 Testing

```bash
# Run all tests
mvn test

# Run with coverage report
mvn test jacoco:report
# View report: target/site/jacoco/index.html
```

---

## 👨‍💻 Author

Built by [Your Name] — a Java backend developer who built this because getting referrals shouldn't require knowing the right people.

---

## 📄 License

MIT License — feel free to use, modify, and distribute.
