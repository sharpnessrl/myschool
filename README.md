# Farexx School (myschool-client)

**Неофициальный клиент.** Не связан с ФГИС «Моя школа», Госуслугами (ЕСИА) и их операторами.
ПО предоставляется «AS IS», без гарантий. Используйте на свой риск и только со своей учётной записью.

- Токен хранится локально, в EncryptedSharedPreferences.
- API непубличный: эндпоинты и формат ответов могут измениться.
- Вход через WebView ЕСИА.

## Регион
Домен дневника задаётся в `gradle.properties`, параметр `mesHost`.

## Сборка
GitHub → Actions → Build APK → артефакт `app-debug`.
Локально (JDK 17 + Android SDK): `gradle :app:assembleDebug`.
