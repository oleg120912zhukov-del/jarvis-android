# JARVIS GPT backend

Node.js server that keeps the OpenAI API key off the Android device.

## Deploy on Render

1. Create a Render account and choose **New → Blueprint**.
2. Connect this GitHub repository and select the branch containing this folder.
3. Render reads the root `render.yaml` and creates `jarvis-gpt-backend`.
4. In the service environment settings, add `OPENAI_API_KEY` with your OpenAI API key, and `JARVIS_CLIENT_TOKEN` with a long random token (at least 32 random bytes). Keep both values private; never put them in GitHub files, Android code, or chat messages. The client token will be entered into the app separately and can be rotated by changing the server environment value.
5. Deploy. Wait for the service to become Live.
6. Open `https://YOUR-SERVICE.onrender.com/health`. Expected response: `{"ok":true,"service":"jarvis-gpt-backend"}`.

The free Render service may sleep when idle and take time to wake up. OpenAI API usage is billed separately from ChatGPT and requires API billing/credits.

## API

`POST /v1/chat`

Request:
```json
{
  "messages": [
    {"role": "user", "content": "Привет, JARVIS!"}
  ]
}
```

Response:
```json
{
  "reply": "Здравствуйте! Чем могу помочь?",
  "model": "gpt-4.1-mini"
}
```

The backend validates message roles and lengths, limits history to 20 messages, limits each IP to 20 requests per minute, applies security headers, and does not return provider error details or credentials.

## Important production note

This first backend milestone is a private-key-safe proxy, not yet a complete abuse-resistant public service. IP rate limiting is not user authentication. Before public release, add per-install authentication (for example Firebase App Check), quotas, monitoring, and stricter cost controls. Do not treat a token embedded in the APK as a secret.
