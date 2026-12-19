# JARVIS AI backend

Node.js server that keeps the AI provider API key off the Android device. The backend now uses GroqCloud through its OpenAI-compatible Chat Completions API.

## Deploy on Render

1. Create a GroqCloud account at https://console.groq.com/ and create an API key at https://console.groq.com/keys.
2. Keep the Groq API key private. Never put it in GitHub files, Android code, or chat messages.
3. In the Render service environment settings, add `GROQ_API_KEY` with the Groq API key.
4. Keep `JARVIS_CLIENT_TOKEN` set to the current private JARVIS client token. Never share it in chat.
5. Set `GROQ_MODEL` to `openai/gpt-oss-20b`.
6. Remove the old `OPENAI_API_KEY` and `OPENAI_MODEL` environment variables after the Groq deployment is working.
7. Deploy. Wait for the service to become Live.
8. Open `https://YOUR-SERVICE.onrender.com/health`. Expected response: `{"ok":true,"service":"jarvis-gpt-backend"}`.

Render's free web service may sleep when idle and take time to wake up. Groq's Free tier has request and token limits; availability and limits can change. A 429 response means the free quota or rate limit was reached; wait for its reset rather than enabling paid billing.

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
  "model": "openai/gpt-oss-20b"
}
```

The backend validates message roles and lengths, limits history to 20 messages, limits each IP to 20 requests per minute, applies security headers, and does not return provider error details or credentials.

## Important production note

This first backend milestone is a private-key-safe proxy, not yet a complete abuse-resistant public service. IP rate limiting is not user authentication. Before public release, add per-install authentication (for example Firebase App Check), quotas, monitoring, and stricter abuse controls. Do not treat a token embedded in the APK as a secret.
