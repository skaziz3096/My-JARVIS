# ASP.NET Core backend contract

Create an ASP.NET Core Web API and expose:

`POST /api/chat`

Request body:
```json
{ "message": "Hello Jarvis" }
```

Response body:
```json
{ "reply": "Hello. How can I help?" }
```

Keep provider API keys on the server, preferably in user-secrets or environment
variables. Do not embed secrets in the Android app.

For a real Android phone, configure the app URL to your PC's LAN IP and make
sure the API is bound to that interface and allowed through the development
firewall. Use HTTPS for production.
