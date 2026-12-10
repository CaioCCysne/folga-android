# Fap-organizer (Android nativo)

Organizador da faculdade. App Android nativo em Kotlin + Jetpack Compose para controlar faltas, atestados e notas do semestre.

- Matérias editáveis: aulas por dia, % por aula e limite de faltas
- Faltas e atestados contados em dias; cada dia de atestado anula um dia de falta
- Situação por cor: lima (tranquilo), tangerina (atenção), coral (limite)
- Aba **Notas**: média parcial do semestre (AVP1 × 0,4 + AVP2 × 0,4 + média dos 4 TDEs × 0,2), nota necessária na AVP2 e média de aprovação ajustável
- Backup por código, compatível com a versão web
- Modo claro e escuro, ícone adaptativo, vibração ao marcar falta

## Baixar o APK

Cada envio para `main` gera um APK pelo GitHub Actions e publica em **Releases**.
No celular, abra a release mais recente, baixe `fap-organizer.apk` e instale
(o Android pede para permitir a instalação de apps do navegador).

## Compilar localmente

Abra a pasta no Android Studio e use **Build → Build APK(s)**, ou rode `gradle assembleRelease` com JDK 17 e o Android SDK 35.

## Sobre a chave de assinatura

`app/folga.keystore` é uma chave criada só para este app, com senha no `app/build.gradle.kts`,
para que cada nova versão instale por cima da anterior. Serve para uso pessoal.
Para publicar na Play Store, gere uma chave nova e guarde a senha em Secrets do GitHub.
