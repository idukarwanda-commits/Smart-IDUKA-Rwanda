# IDUKA Shop Management System

IDUKA is an owner-focused shop management application for recording and reviewing everyday shop activity. The system combines a Spring Boot backend with a React web interface and PostgreSQL storage.

## What the system helps with

- Review shop activity and alerts from the Overview.
- Manage products, stock quantities, low-stock levels, and stock adjustments.
- Record sales and see their payment status and outstanding balances.
- Keep customer credit, expenses, and payment records together.
- Set up owner profile details, including a profile photo and customer-facing Mobile Money, MoMo Pay, and Airtel Money information.
- Use the interface in English or Kinyarwanda, and adjust appearance preferences.

For the full project description, problem-solving approach, system workflow, and supplied screenshots, see the [PDF project documentation](docs/IDUKA_Project_Documentation_Kwizera_Ngendahayo_Josias_26135.pdf) or its [editable Markdown source](docs/README.md).

## Project layout

- `src/` — Spring Boot backend.
- `REAL-APPLICATION/Smart IDUKA Frontend React APP/` — React and Vite frontend.
- `docs/README.md` — user guide and screenshot gallery.
- `REAL-APPLICATION/IDUKA-product-requirements.md` — broader product requirements, including planned capabilities.

The requirements describe the intended product and distinguish it from the current implementation. Do not assume every planned capability is already available.

## Run locally

### Prerequisites

- Java 25
- PostgreSQL
- Node.js and npm

Configure the backend's local PostgreSQL connection before starting it. Keep database passwords and other credentials private; do not commit them to source control.

### Start the backend

From the project root in PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

The frontend's Vite development server proxies API requests to `http://localhost:8081`.

### Start the frontend

In another PowerShell terminal:

```powershell
Set-Location 'REAL-APPLICATION\Smart IDUKA Frontend React APP'
npm ci
npm run dev
```

Open the local URL printed by Vite (normally `http://localhost:5173`).

## Validation

Backend, from the project root:

```powershell
.\mvnw.cmd test
```

Frontend, from `REAL-APPLICATION\Smart IDUKA Frontend React APP`:

```powershell
npm test
npm run lint
npm run build
```

## Deployment and feature boundaries

- Serve the frontend and backend over HTTPS in production.
- Configure and protect production database credentials separately from source code.
- The Mobile Money, MoMo Pay, and Airtel details in the owner profile are shop payment references; they do not themselves connect to or verify transactions with a payment provider.
- IDUKA documentation does not claim official Rwandan fiscal-receipt or e-invoicing compliance. Confirm applicable requirements and authorized integrations before relying on such behavior.
- Offline synchronization and other future requirements are described in the product requirements; availability must be confirmed in the running implementation before relying on them.
