# ☁️ Cloud Migration POC

A **Spring Boot** proof-of-concept application that demonstrates enterprise-grade data migration between cloud services — **Amazon S3**, **Microsoft OneDrive**, **Office 365 Mail**, and **Google Gmail**.

---

## 📋 Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Tech Stack](#tech-stack)
- [Features](#features)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Setup & Configuration](#setup--configuration)
- [Running the Application](#running-the-application)
- [API Endpoints](#api-endpoints)
- [Authentication Flows](#authentication-flows)
- [Learning Outcomes](#learning-outcomes)

---

## Overview

This application provides RESTful APIs to perform:

- **File Migration** — Transfer files between Amazon S3 and Microsoft OneDrive (bidirectional)
- **Email Migration** — Migrate mailboxes from Office 365 to Google Gmail
- **Cloud Storage Operations** — CRUD operations on S3 buckets and OneDrive files
- **OAuth 2.0 Authentication** — Secure access via Microsoft and Google login

---

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    REST API Layer                            │
│  AuthController │ S3Controller │ OneDriveController │        │
│                 │ MigrationController                       │
├─────────────────────────────────────────────────────────────┤
│                    Service Layer                             │
│  S3ServiceImpl │ OneDriveServiceImpl │ MigrationServiceImpl │
│                │ EmailMigrationServiceImpl                   │
├─────────────────────────────────────────────────────────────┤
│                    Client Layer                              │
│  AwsS3Client │ MicrosoftGraphClient │ Office365MailClient   │
│              │ GoogleGmailClient                             │
├─────────────────────────────────────────────────────────────┤
│                    Config Layer                              │
│  AwsConfig │ GraphConfig │ GmailConfig │ SecurityConfig      │
└─────────────────────────────────────────────────────────────┘
        │              │              │              │
   Amazon S3    Microsoft Graph   Office 365     Gmail API
```

---

## Tech Stack

| Technology | Purpose |
|---|---|
| **Java 17+** | Programming Language |
| **Spring Boot 3.2.5** | Application Framework |
| **Spring Security** | OAuth 2.0 Authentication |
| **AWS SDK v2** | Amazon S3 integration |
| **Microsoft Graph SDK** | OneDrive & Outlook integration |
| **Google Gmail API** | Gmail integration |
| **Azure Identity** | Microsoft Client Credentials |
| **Swagger/OpenAPI 3** | API Documentation |
| **Lombok** | Boilerplate code reduction |
| **Maven** | Build & Dependency Management |

---

## Features

### 🗂️ Amazon S3 Operations
- List all S3 buckets
- List objects in a bucket (with prefix filtering)
- Upload files to S3
- Download files from S3

### 📁 Microsoft OneDrive Operations
- List files and folders at any path
- Recursively list all files
- Upload files (auto-handles small ≤4MB and large >4MB files)
- Download files by item ID
- Create folders

### 🔄 File Migration
- **S3 → OneDrive**: Migrate files preserving folder structure
- **OneDrive → S3**: Reverse migration with MIME type preservation
- Smart size handling (streaming for large files)
- Per-file migration status tracking

### 📧 Email Migration (Office 365 → Gmail)
- Migrate emails across mail folders
- Automatic folder-to-label mapping (Inbox→INBOX, Sent Items→SENT, etc.)
- Attachment preservation
- MIME message reconstruction
- Per-email migration tracking with success/failure counts

### 🔐 Authentication
- OAuth 2.0 Authorization Code flow (browser-based login)
- OAuth 2.0 Client Credentials flow (server-to-server)
- Microsoft and Google provider support
- Secured API endpoints (authentication required)

---

## Project Structure

```
migration-poc/
├── src/main/java/com/poc/migration_poc/
│   ├── MigrationPocApplication.java          # Main entry point
│   ├── client/                                # External API clients
│   │   ├── AwsS3Client.java                  # AWS S3 SDK operations
│   │   ├── GoogleGmailClient.java            # Gmail API operations
│   │   ├── MicrosoftGraphClient.java         # OneDrive Graph API operations
│   │   └── Office365MailClient.java          # Outlook Graph API operations
│   ├── config/                                # Configuration classes
│   │   ├── AwsConfig.java                    # AWS S3 client setup
│   │   ├── GmailConfig.java                  # Gmail API client setup
│   │   ├── GraphConfig.java                  # Microsoft Graph client setup
│   │   ├── SecurityConfig.java               # Spring Security & OAuth2
│   │   └── SwaggerConfig.java                # OpenAPI documentation
│   ├── constant/                              # Application constants
│   ├── controller/                            # REST API controllers
│   │   ├── AuthController.java               # Authentication endpoints
│   │   ├── MigrationController.java          # Migration endpoints
│   │   ├── OneDriveController.java           # OneDrive endpoints
│   │   └── S3Controller.java                 # S3 endpoints
│   ├── dto/                                   # Data Transfer Objects
│   │   ├── request/                          # Request DTOs
│   │   └── response/                         # Response DTOs
│   ├── entity/                                # Entity classes
│   ├── exception/                             # Custom exceptions & handler
│   │   └── GlobalExceptionHandler.java       # Centralized error handling
│   ├── mapper/                                # Object mappers
│   ├── service/                               # Service interfaces
│   │   └── impl/                             # Service implementations
│   └── util/                                  # Utility classes
│       ├── MimeMessageBuilder.java           # Email MIME builder
│       ├── PathUtils.java                    # Path manipulation
│       └── StreamUtils.java                  # Stream utilities
├── src/main/resources/
│   ├── application.properties                 # Application configuration
│   ├── application.yml                        # YAML configuration (alternative)
│   └── logback-spring.xml                    # Logging configuration
├── .env.example                               # Environment variable template
├── .gitignore                                 # Git ignore rules
└── pom.xml                                    # Maven dependencies
```

---

## Prerequisites

- **Java 17** or higher (Java 21 recommended)
- **Maven 3.8+**
- **AWS Account** with S3 access (Access Key + Secret Key)
- **Microsoft Azure AD App** registration with Graph API permissions
- **Google Cloud Project** with Gmail API enabled
- **IntelliJ IDEA** (recommended) or any Java IDE

---

## Setup & Configuration

### 1. Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/migration-poc.git
cd migration-poc
```

### 2. Create Environment File

Copy the example file and fill in your credentials:

```bash
cp .env.example env.properties
```

Edit `env.properties` with your actual values:

```properties
# AWS
AWS_ACCESS_KEY_ID=your-aws-access-key
AWS_SECRET_ACCESS_KEY=your-aws-secret-key
AWS_REGION=ap-south-1

# Microsoft Azure
MICROSOFT_CLIENT_ID=your-client-id
MICROSOFT_CLIENT_SECRET=your-client-secret-value
MICROSOFT_TENANT_ID=your-tenant-id

# Google
GOOGLE_CLIENT_ID=your-google-client-id.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=your-google-client-secret
```

### 3. Google Credentials File

Place your `credentials.json` (downloaded from Google Cloud Console) in:

```
src/main/resources/credentials.json
```

### 4. Azure App Registration

In the Azure Portal, register an app with the following API permissions:

| Permission | Type |
|---|---|
| `Files.ReadWrite.All` | Delegated |
| `Mail.Read` | Delegated |
| `Mail.ReadWrite` | Delegated |
| `User.Read` | Delegated |

Set the redirect URI to: `http://localhost:8080/login/oauth2/code/microsoft`

### 5. Google Cloud Setup

In Google Cloud Console:

1. Enable the **Gmail API**
2. Create **OAuth 2.0 Client ID** (Desktop app)
3. Download `credentials.json`
4. Set authorized redirect URI: `http://localhost:8080/login/oauth2/code/google`

---

## Running the Application

### Using Maven

```bash
mvn clean compile
mvn spring-boot:run
```

### Using IDE

1. Open the project in IntelliJ IDEA
2. Click **Build → Rebuild Project**
3. Run `MigrationPocApplication.java`

### Access Points

| URL | Description |
|---|---|
| `http://localhost:8080` | Application root |
| `http://localhost:8080/swagger-ui.html` | Swagger API documentation |
| `http://localhost:8080/v3/api-docs` | OpenAPI JSON spec |

---

## API Endpoints

### 🔐 Authentication

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/auth/user` | Get current authenticated user info |
| `GET` | `/api/auth/success` | OAuth success callback |
| `GET` | `/api/auth/failure` | OAuth failure callback |

### 🪣 Amazon S3

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/s3/buckets` | List all S3 buckets |
| `GET` | `/api/s3/files?bucketName=&prefix=` | List files in bucket |
| `POST` | `/api/s3/upload` | Upload file to S3 |
| `GET` | `/api/s3/download?bucketName=&key=` | Download file from S3 |

### 📁 Microsoft OneDrive

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/onedrive/files?folderPath=` | List files at path |
| `GET` | `/api/onedrive/files/recursive?folderPath=` | List all files recursively |
| `POST` | `/api/onedrive/upload` | Upload file to OneDrive |
| `GET` | `/api/onedrive/download?itemId=` | Download file by ID |
| `POST` | `/api/onedrive/folder` | Create folder |

### 🔄 Migration

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/migration/s3-to-onedrive` | Migrate files S3 → OneDrive |
| `POST` | `/api/migration/onedrive-to-s3` | Migrate files OneDrive → S3 |
| `POST` | `/api/migration/o365-to-gmail` | Migrate emails O365 → Gmail |

#### Sample Request: S3 → OneDrive Migration

```json
{
  "sourceBucket": "my-bucket-name",
  "sourcePrefix": "documents/",
  "destinationFolder": "Migration/FromS3"
}
```

#### Sample Response

```json
{
  "success": true,
  "message": "Migration COMPLETED — 5/5 files succeeded in 12 sec",
  "data": {
    "totalFiles": 5,
    "successCount": 5,
    "failedCount": 0,
    "skippedCount": 0,
    "status": "COMPLETED",
    "duration": "12 sec",
    "fileResults": [
      {
        "sourcePath": "s3://my-bucket/documents/report.pdf",
        "destinationPath": "onedrive:/Migration/FromS3/report.pdf",
        "sizeBytes": 245760,
        "status": "SUCCESS",
        "duration": "2 sec"
      }
    ]
  }
}
```

---

## Authentication Flows

### 1. Authorization Code Flow (Browser Login)

Used for user-facing OAuth2 login via Microsoft or Google:

```
User → Browser → Microsoft/Google Login → Consent → Redirect back with token
```

**Configuration**: `SecurityConfig.java` + `application.properties`

### 2. Client Credentials Flow (Server-to-Server)

Used for backend API calls without user interaction:

```
App → Azure AD (Client ID + Secret) → Access Token → Graph API
```

**Configuration**: `GraphConfig.java`

### 3. Gmail OAuth (Local Server)

Gmail uses a local receiver for the initial OAuth authorization:

```
App starts mini server on port 8888 → Opens browser → Google login → Token saved locally
```

**Configuration**: `GmailConfig.java`

---

## Learning Outcomes

This project demonstrates practical understanding of:

- ✅ **OAuth 2.0** authentication flows (Authorization Code, Client Credentials)
- ✅ **Microsoft Graph API** for OneDrive file operations and Outlook email access
- ✅ **Google Gmail API** for label management and email import
- ✅ **AWS S3 SDK** for bucket and object operations
- ✅ **Enterprise migration patterns** — cloud service interaction and data transfer
- ✅ **File transfer workflows** — bidirectional migration with error handling
- ✅ **Mailbox migration workflows** — folder mapping, MIME reconstruction, attachment handling
- ✅ **API-based development** — REST design, DTOs, validation, Swagger documentation

---

## ⚠️ Important Notes

- **Never commit secrets**: The `env.properties`, `.env`, `credentials.json`, and `tokens/` are excluded via `.gitignore`
- **Microsoft Client Secret**: Use the secret **Value** (not the Secret ID) from Azure Portal
- **OneDrive paths**: Do not include "My files" in paths — start directly with folder names (e.g., `Documents/file.pdf`)
- **Large file uploads**: Files >4MB are automatically handled via upload sessions (OneDrive) or streaming (S3)

---

## 📄 License

This project is developed as a POC assessment and is not licensed for production use.
