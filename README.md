# NOVER — Projeto Android Nativo (Kotlin + Jetpack Compose + Material You + Shizuku)

Este projeto gera o **APK real e instalável** do aplicativo NOVER com execução de comandos privilegiados via **Shizuku**.

## Como gerar o APK sem PC (pelo GitHub Actions)
1. Crie um repositório no [GitHub](https://github.com/new) (ex.: `nover-optimizer`).
2. Envie todos os arquivos desta pasta para o repositório (inclusive `.github/workflows/build-apk.yml`).
3. Abra a aba **Actions** do repositório → selecione **Build NOVER APK** → clique em **Run workflow**.
4. Ao finalizar, baixe o artefato **`NOVER-debug-apk`** (`app-debug.apk`) e instale no celular.

## Como gerar pelo Android Studio (PC)
1. Extraia o `.zip` e abra a pasta no **Android Studio (Ladybug ou superior)**.
2. Aguarde o **Gradle Sync** baixar as dependências.
3. Clique em **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Como ativar os comandos no celular
1. Instale o app **Shizuku** e ative-o via **Depuração por Wi-Fi**.
2. Abra o **NOVER**, toque em **Conectar Shizuku** e autorize a permissão.
