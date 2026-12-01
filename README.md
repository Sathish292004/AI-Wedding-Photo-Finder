# 📸 AI Wedding Photo Finder

A microservices-based platform for wedding photographers to manage events and automatically upload wedding photos. The long-term goal is to let guests find their own photos with AI face recognition.

> **Status:** In development. Photographer onboarding, event management, photo storage and a desktop auto-upload tool are implemented. AI face search is planned.

## ✨ Features

- 🔐 **JWT authentication** with role-based access (`ADMIN`, `PHOTOGRAPHER`)
- 📝 **Photographer onboarding**: apply → admin approves/rejects → activation link by email → account activated
- 👤 **User profiles** created automatically when a photographer is activated (via RabbitMQ events)
- 💍 **Wedding event management** per photographer
- 🖼️ **Photo service**: upload, thumbnails, image retrieval, delete
  - JPEG/PNG only, max 15 MB, validated by file signature
  - Thumbnail generation with Thumbnailator
- 🖥️ **Photo Automation desktop app** (Java Swing): login, pick an event, watch a folder (or import from an Android phone over MTP) and auto-upload new photos
- 🌐 **API Gateway** with JWT filter and **Eureka** service discovery

## 🏗️ Architecture

| Module | Responsibility |
|--------|----------------|
| `eureka-server` | Service discovery |
| `api-gateway` | Single entry point, JWT validation, routing |
| `auth-service` | Login, photographer applications, admin review, account activation, email, publishes events to RabbitMQ |
| `user-service` | User profiles, consumes `PhotographerActivated` events |
| `event-service` | Create and view wedding events |
| `photo-service` | Photo upload, validation, thumbnails, storage metadata |
| `photo-automation` | Desktop client that watches folders and uploads photos |

## 🛠️ Tech Stack

- **Language:** Java 21
- **Framework:** Spring Boot 4.2.0, Spring Cloud 2026.0.0
- **Gateway / Discovery:** Spring Cloud Gateway (WebFlux), Netflix Eureka
- **Security:** Spring Security, JWT (jjwt)
- **Database:** PostgreSQL with Flyway migrations
- **Messaging:** RabbitMQ (Spring AMQP)
- **Email:** Spring Mail
- **Images:** Thumbnailator
- **Desktop client:** Java Swing, Jackson, JNA
- **Build:** Maven (wrapper included)

## 📋 Prerequisites

- JDK 21
- PostgreSQL
- RabbitMQ
- An SMTP account (for activation emails)
- Windows (for the Android/MTP import feature in `photo-automation`)

## 🚀 Getting Started

### 1. Clone
```bash
git clone https://github.com/Sathish292004/AI-Wedding-Photo-Finder.git
cd AI-Wedding-Photo-Finder/backend
```

### 2. Configure
`application.yml` files are git-ignored because they contain secrets, so create one in each service's `src/main/resources/` with:

- PostgreSQL URL, username and password (a separate database per service is recommended)
- RabbitMQ connection details
- SMTP settings (`auth-service`)
- The same JWT secret across the gateway and all services
- Eureka server URL
- Admin account provisioning values (`auth-service`)

### 3. Start services in this order
```bash
cd eureka-server && ./mvnw spring-boot:run      # 1. Service discovery
cd auth-service  && ./mvnw spring-boot:run      # 2. Auth
cd user-service  && ./mvnw spring-boot:run      # 3. Users
cd event-service && ./mvnw spring-boot:run      # 4. Events
cd photo-service && ./mvnw spring-boot:run      # 5. Photos
cd api-gateway   && ./mvnw spring-boot:run      # 6. Gateway
```
Flyway runs the database migrations automatically on startup.

### 4. Run the desktop uploader
```bash
cd photo-automation
./mvnw compile exec:java
```
Before running, change the hard-coded `PHOTO_FOLDER` path in `PhotoAutomationApplication.java` to a folder on your machine.

## 🔌 API Overview

| Method | Endpoint | Access |
|--------|----------|--------|
| POST | `/api/v1/photographer-applications` | Public |
| POST | `/api/v1/auth/login` | Public |
| POST | `/api/v1/auth/activate-account` | Public (activation token) |
| GET | `/api/v1/admin/photographer-applications/pending` | Admin |
| PATCH | `/api/v1/admin/photographer-applications/{id}/approve` | Admin |
| PATCH | `/api/v1/admin/photographer-applications/{id}/reject` | Admin |
| GET / PUT | `/api/v1/users/me` | Authenticated |
| POST / GET | `/api/v1/events` | Photographer |
| GET | `/api/v1/events/{eventId}` | Photographer |
| POST | `/api/v1/photos` | Photographer |
| GET | `/api/v1/photos/events/{eventId}` | Photographer |
| GET | `/api/v1/photos/{photoId}/image` | Photographer |
| GET | `/api/v1/photos/{photoId}/thumbnail` | Photographer |
| DELETE | `/api/v1/photos/{photoId}` | Photographer |

## 🔄 Photographer Onboarding Flow

1. Photographer submits an application.
2. Admin reviews and approves it.
3. An activation email is sent.
4. Photographer sets up their account via the activation link.
5. `auth-service` publishes a `PhotographerActivated` event to RabbitMQ.
6. `user-service` consumes the event and creates the user profile.

## 🗺️ Roadmap

- [ ] Face detection and embedding generation for uploaded photos
- [ ] Guest selfie upload and face matching
- [ ] Guest-facing gallery and QR code access per event
- [ ] Web frontend
- [ ] Docker Compose setup
- [ ] Support for HEIC and larger file types
- [ ] Remove hard-coded paths and add config for the desktop app

## 📄 License

Educational Use Only. See [LICENSE](LICENSE) for details.

## 👤 Author

**Sathish Kumar B**
GitHub: [@Sathish292004](https://github.com/Sathish292004)
