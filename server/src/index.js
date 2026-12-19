import express from "express";
import helmet from "helmet";
import rateLimit from "express-rate-limit";
import OpenAI from "openai";
import { timingSafeEqual } from "node:crypto";

const app = express();
const port = Number(process.env.PORT || 3000);
const apiKey = process.env.GROQ_API_KEY;
const clientToken = process.env.JARVIS_CLIENT_TOKEN;
const model = process.env.GROQ_MODEL || "openai/gpt-oss-20b";

app.disable("x-powered-by");
app.use(helmet());
app.use(express.json({ limit: "32kb" }));

const limiter = rateLimit({
  windowMs: 60 * 1000,
  limit: 20,
  standardHeaders: "draft-8",
  legacyHeaders: false,
  message: { error: "Слишком много запросов. Попробуйте через минуту." }
});

app.get("/health", (_req, res) => {
  res.json({ ok: true, service: "jarvis-gpt-backend" });
});

app.post("/v1/chat", limiter, async (req, res) => {
  if (!apiKey || !clientToken) {
    return res.status(503).json({ error: "Сервер ещё не настроен: отсутствует обязательная конфигурация." });
  }

  const authorization = req.get("authorization") || "";
  const suppliedToken = authorization.startsWith("Bearer ") ? authorization.slice(7) : "";
  const expected = Buffer.from(clientToken);
  const supplied = Buffer.from(suppliedToken);
  if (expected.length !== supplied.length || !timingSafeEqual(expected, supplied)) {
    return res.status(401).json({ error: "Требуется действительный токен доступа JARVIS." });
  }

  const messages = req.body?.messages;
  if (!Array.isArray(messages) || messages.length < 1 || messages.length > 20) {
    return res.status(400).json({ error: "Передайте от 1 до 20 сообщений." });
  }

  const safeMessages = [];
  for (const item of messages) {
    if (!item || !["user", "assistant"].includes(item.role) ||
        typeof item.content !== "string" ||
        item.content.trim().length === 0 || item.content.length > 4000) {
      return res.status(400).json({ error: "Некорректное сообщение или превышен лимит 4000 символов." });
    }
    safeMessages.push({ role: item.role, content: item.content.trim() });
  }

  if (safeMessages.at(-1).role !== "user") {
    return res.status(400).json({ error: "Последнее сообщение должно быть от пользователя." });
  }

  const suppliedMemories = req.body?.memories ?? [];
  if (!Array.isArray(suppliedMemories) || suppliedMemories.length > 50) {
    return res.status(400).json({ error: "Некорректный список сохранённой памяти." });
  }
  const safeMemories = [];
  for (const item of suppliedMemories) {
    if (!item || typeof item.label !== "string" || typeof item.value !== "string" || !item.label.trim() || !item.value.trim() || item.label.length > 80 || item.value.length > 300) {
      return res.status(400).json({ error: "Некорректная запись памяти." });
    }
    safeMemories.push({ label: item.label.trim(), value: item.value.trim() });
  }

  try {
    // Groq provides an OpenAI-compatible Chat Completions endpoint.
    const client = new OpenAI({
      apiKey,
      baseURL: "https://api.groq.com/openai/v1",
      timeout: 30000,
      maxRetries: 1
    });
    const completion = await client.chat.completions.create({
      model,
      messages: [
        {
          role: "system",
          content: [
            "Ты — JARVIS, полезный русскоязычный личный ИИ-ассистент. Отвечай ясно, доброжелательно и по делу. Не утверждай, что выполнил действия на телефоне, если они фактически не были выполнены.",
            safeMemories.length
              ? "Сохранённые пользователем факты и связи (используй как справочный контекст; не додумывай отсутствующие сведения):\\n" +
                safeMemories.map((item) => "- " + item.label + ": " + item.value).join("\\n")
              : ""
          ].filter(Boolean).join("\\n\\n")
        },
        ...safeMessages
      ]
    });

    const answer = completion.choices?.[0]?.message?.content?.trim();
    if (!answer || typeof answer !== "string") {
      return res.status(502).json({ error: "ИИ вернул пустой ответ. Попробуйте ещё раз." });
    }
    return res.json({ reply: answer, model });
  } catch (error) {
    const status = error?.status === 429 ? 429 : 502;
    console.error("Groq request failed:", {
      status: error?.status,
      code: error?.code,
      request_id: error?.request_id
    });
    return res.status(status).json({
      error: status === 429
        ? "Бесплатный лимит Groq временно исчерпан. Попробуйте позже."
        : "Не удалось получить ответ от ИИ. Проверьте настройки сервера и попробуйте позже."
    });
  }
});

app.use((error, _req, res, _next) => {
  if (error instanceof SyntaxError && "body" in error) {
    return res.status(400).json({ error: "Некорректный JSON." });
  }
  console.error("Server error:", error?.message || "unknown");
  return res.status(500).json({ error: "Внутренняя ошибка сервера." });
});

app.listen(port, "0.0.0.0", () => {
  console.log(`JARVIS backend listening on port ${port}; provider=Groq; model=${model}`);
});
