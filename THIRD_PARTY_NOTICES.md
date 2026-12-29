# Сторонние компоненты

## tinyasr (TelegramMessenger/TinyASR)

- Репозиторий: https://github.com/dkaraush/tinyasr
- Модель: https://huggingface.co/TelegramMessenger/TinyASR
- Лицензия: Apache License 2.0 (текст — `app/src/main/assets/voice/LICENSE-tinyasr.txt`)

В приложение встроены:
- нативная библиотека `libtinyasr_jni.so` (сборка `tinyasr` через Rust/NDK, только `arm64-v8a`);
- языковой пакет `en-ru-uk.tzf.gz` (модель TinyASR, 75 языков, квантование INT4);
- VAD-модель Silero `silero_vad.onnx.gz` (входит в поставку TinyASR).

Распознавание речи выполняется полностью на устройстве; аудио не сохраняется и не отправляется в сеть.
