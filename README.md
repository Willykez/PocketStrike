# PocketStrike (Android)

Native **Kotlin + Jetpack Compose** rewrite of **PocketStrike** — an executive multi-provider and offline AI agent workstation for Android.

## Core Features
- **3-Way Workstation Modes**: Switch seamlessly between **Chat**, **Agent** (ReAct loop with 17 built-in tools & confirmation safety policies), and **Local** (curated GGUF catalog + FLUX/procedural image studio).
- **Multi-Provider Gateway**: OpenAI, Anthropic (Claude), Google Gemini, Groq, OpenRouter, Ollama, OpenCode Zen, NVIDIA NIM, Custom OpenAI-compatible, and offline Demo mock — with **Android Keystore AES-256-GCM** encrypted API keys.
- **MCP Integration**: Manage custom Streamable HTTP / SSE Model Context Protocol servers, probe tools live, or add from the 11-preset Marketplace.
- **Hermes Self-Evolving Memory**: Editable `USER.md`, `MEMORY.md`, and `SOUL.md` injected into context with auto-evolve toggles.
- **Scheduled Tasks & Gallery**: In-app reminder scheduler, AI image generation (`/image <prompt>`), and adaptive 2/3-column gallery with full-screen preview and delete.
- **Local Persistence**: **Room** SQLite database for conversations, messages, personas, MCP servers, providers, and agent run traces, plus **DataStore Preferences** for settings.
- **OLED Dark & Blue Light Themes**: Pure black (`#000000`) & white glass dark mode, crisp `#FAFAFC` & `#2979FF` light mode, or follow System.
- **Telegram Bridge Settings**: Encrypted BotFather token storage and live `getMe` verification.

## Tech Stack
- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- Room (KSP), DataStore Preferences, Android Keystore AES-256-GCM
- OkHttp (SSE streaming, HuggingFace downloads, MCP JSON-RPC, Telegram Bot API), Coil
- Local bundled **Manrope** & **JetBrains Mono** fonts

## Pending TODOs / Known Limitations
- **Native `llama.cpp` GGUF inference**: Model catalog, OkHttp downloader, file import, and configuration sliders are complete, but the native C++/NDK `llama.cpp` `.so` bridge is not bundled in this build. Local mode currently supports image generation (Pollinations FLUX + procedural fallback) and displays a clear notice for GGUF chat prompts.
- **Telegram background polling service**: Bot token storage and `getMe` verification are wired; an always-on Android foreground service for continuous `getUpdates` polling is not yet bundled.
- **Voice dictation**: Mic toggle UI is wired, ready to hook into Android `SpeechRecognizer`.

## Credits
Original PocketStrike concept & design by **Mohd Abuzar** ([GitHub](https://github.com/AbuZar-Ansarii) · [YouTube](https://www.youtube.com/@thevoidkernel)).
