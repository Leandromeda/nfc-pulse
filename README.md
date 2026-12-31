# NFC Pulse

**Suite Android moderna, completa e open-source de engenharia NFC** — construída em Kotlin + Jetpack Compose + Material 3 para ir além do NFC Tools, sem anúncios e sem plugins pagos.

- **Site Oficial (GitHub Pages):** https://leandromeda.github.io/nfc-pulse/
- **Download Direto do APK Assinado:** https://github.com/Leandromeda/nfc-pulse/releases/latest/download/NFC-Pulse-latest.apk
- **Desenvolvido por:** [Leandro G. Rosa (`@Leandromeda`)](https://github.com/Leandromeda)

## Principais Funcionalidades

- **Chameleon Ultra & Lite Integrado (BLE + USB-C OTG + Modo Demo):** Protocolo binário nativo compatível com o firmware oficial — controle visual dos 8 slots HF/LF (16 tags simultâneas), leitor e clonador Dual-Band (13.56 MHz ISO 14443-A/MIFARE + 125 kHz EM410X, HID Prox, Viking, PAC, ioProx, Jablotron, T5577), MFKey32, Sniffers HF/LF, editor/limpador de senha T55xx, console bruto, LEDs, botões A/B, PIN BLE e modo DFU — tudo com animações temáticas do camaleão.
- **Leitor & Inspetor Avançado:** Identificação automática de fabricante (ISO/IEC 7816-6), chip (NTAG213/215/216, MIFARE Classic/Ultralight, DESFire, ISO-DEP/EMV, FeliCa, ISO 15693), UID em 3 formatos, uso de memória e exportação JSON.
- **Gravador NDEF Multi-Registro (16+ tipos):** Texto, URL, Wi-Fi (WSC binário real), Bluetooth OOB, Contato vCard 3.0, Social, E-mail, Telefone, SMS, GPS, App Android (AAR), Smart Poster, Cartão de Emergência (ICE), PIX/Cripto, MIME, Externo, perfis reutilizáveis e gravação em lote (Multi-Write).
- **Ferramentas & Segurança:** Clonagem 1:1 e 1:N, Apagar, Formatar, Limpeza de Memória Bruta, Senha NTAG21x (PWD/PACK reversível), Bloqueio Permanente (com dupla confirmação), Leitor Hex + Dicionário MIFARE Classic, Console APDU (ISO-DEP) e Benchmark RF.
- **Emulação de Cartão (HCE):** Emulador de Tag NFC Forum Type 4 (`D2760000850101`) e AID personalizado (`F04E464350554C5345`) com monitor APDU em tempo real.
- **Motor de Automações:** 12 ações nativas (Lanterna, Volume, Som, Voz TTS, Apps, Links, Clipboard, Notificações, Webhooks HTTP para Home Assistant/IoT, Painéis, Vibração e Delay) acionadas por UID ou tag de automação.
- **Animações Explicativas & Splash Screen:** Animações vetoriais/Canvas amigáveis ilustrando cada operação NFC e splash screen animada com bobina indutiva.
- **Atualizador Dentro do App:** Verifica novas releases no GitHub, faz download atômico com validação de tamanho, cabeçalho APK e SHA-256, e inicia a instalação com a mesma assinatura permanente.

## Assinatura Permanente & CI/CD

Este repositório utiliza uma keystore permanente RSA-4096 salva nos **GitHub Actions Secrets** (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`), garantindo que todas as builds futuras mantenham exatamente a mesma assinatura criptográfica para atualizações contínuas.

Para publicar uma nova versão:
1. Atualize `versionCode` e `versionName` em `app/build.gradle.kts`.
2. Crie e envie uma tag semântica (ex: `git tag v1.1.0 && git push origin v1.1.0`).
3. O workflow `Build & Release Signed APK` compilará, assinará, verificará com `apksigner`, gerará o SHA-256 e publicará a Release automaticamente — pronta para o atualizador interno do aplicativo!
