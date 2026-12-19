# Настройка постоянной подписи JARVIS

Чтобы все последующие APK устанавливались как обновления, в GitHub Actions должен использоваться один и тот же keystore.

## Один раз добавьте четыре Actions secrets

Откройте репозиторий → Settings → Secrets and variables → Actions → New repository secret.

Создайте следующие секреты:

1. `JARVIS_KEYSTORE_BASE64` — всё содержимое файла `JARVIS_KEYSTORE_BASE64.txt` из комплекта ключа (одна длинная Base64-строка).
2. `JARVIS_KEYSTORE_PASSWORD` — содержимое `JARVIS_KEYSTORE_PASSWORD.txt`.
3. `JARVIS_KEY_ALIAS` — значение `jarvis-upload`.
4. `JARVIS_KEY_PASSWORD` — содержимое `JARVIS_KEY_PASSWORD.txt`.

Не добавляйте эти значения в Issues, Discussions, исходники, README или обычные сообщения.

## Резервная копия

Скачайте и сохраните `jarvis-upload-key.jks` в двух безопасных местах, которыми вы управляете. Не теряйте файл и пароли. Без этого ключа нельзя будет подписывать обновления с тем же сертификатом.

## Проверка

После добавления всех четырёх секретов откройте Actions → Android CI → Run workflow. Сборка должна создать debug и release APK и проверить подписи обоих файлов.

Обе конфигурации APK подписываются одним alias и одним keystore. Если секреты отсутствуют, сборка намеренно останавливается вместо создания APK с временным ключом.
