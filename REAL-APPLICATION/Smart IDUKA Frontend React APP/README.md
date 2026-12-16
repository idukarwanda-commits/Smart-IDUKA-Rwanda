# IDUKA shop management frontend

For an overview of the complete system and a screenshot-backed user guide, see the [project README](../../README.md) and the [IDUKA user guide](../../docs/README.md).

The React app gives a shop owner one place to review inventory, sales, customer
credit, payments and stock history. It opens in a light theme and supports
Kinyarwanda and English, with appearance and language settings in the top
settings panel.

## Run locally

From this directory:

```sh
npm ci
npm run dev
```

The Vite development server proxies `/api/*` to the Spring Boot service at
`http://localhost:8081/*` and removes the `/api` prefix. Start the backend before
signing in or registering a shop. To use a different backend in development,
set `VITE_API_BASE_URL` to its API base URL.

The owner account uses the backend's HTTP Basic authentication. Credentials are
kept in React memory for the current page session and are not written to browser
storage. Production deployments must serve the frontend and API over HTTPS.
Product photos are entered as public HTTP(S) image URLs, matching the backend
contract.

## Checks

```sh
npm test
npm run lint
npm run build
```
