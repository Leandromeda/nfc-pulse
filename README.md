# NFC Pulse

**Suite Android moderna, completa e open-source de NFC & RFID (HF 13,56 MHz no celular + LF 125 kHz via Chameleon Ultra)** — construída em Kotlin + Jetpack Compose + Material 3 para ir muito além do NFC Tools, sem anúncios e sem plugins pagos.

- **Site Oficial (GitHub Pages):** https://leandromeda.github.io/nfc-pulse/
- **Download Direto do APK Assinado:** https://github.com/Leandromeda/nfc-pulse/releases/latest/download/NFC-Pulse-latest.apk
- **Desenvolvido por:** [Leandro G. Rosa (`@Leandromeda`)](https://github.com/Leandromeda) — *Projeto open-source feito por um entusiasta. ❤️*

## Escopo NFC vs. RFID

- **Somente com o celular (NFC — HF 13,56 MHz):** leitura, gravação NDEF, NTAG21x, MIFARE Ultralight/Classic, ISO-DEP/APDU, ISO 15693, emulação HCE, originalidade NXP, cofre AES-256, QR Code de backup e automações.
- **Com Chameleon Ultra / Lite ou arquivos `.nfc` do CardPuter Adv / Flipper (RFID HF 13,56 MHz + LF 125 kHz):** emulação e clonagem de chaveiros/crachás 125 kHz (**EM410X**, **HID Prox**, **Viking**, **T5577**) além de tags HF em 8 slots duplos.
- **Fora do escopo:** RFID UHF (860–960 MHz), que exige leitores UHF dedicados.

## Principais Funcionalidades

- **Chameleon Ultra & Lite Integrado (BLE com autoconexão + USB-C OTG + Modo Demo):** Protocolo binário nativo compatível com o firmware oficial — 8 slots HF/LF (16 tags simultâneas), leitor/clonador Dual-Band (13,56 MHz + 125 kHz), MFKey32, Sniffers HF/LF, atualização de firmware, editor/limpador T55xx, LEDs, botões A/B, PIN BLE e animações temáticas do camaleão.
- **Ponte CardPuter Adv / Flipper (`.nfc`):** Importação e exportação compatível com arquivos `.nfc` (Bruce / Flipper Zero) e diagnóstico de hardware unificado (celular + acessórios conectados).
- **Leitor, Originalidade NXP & Comparador Diff:** Identifica fabricante (ISO/IEC 7816-6) e chip (NTAG213/215/216, MIFARE Classic/Ultralight, DESFire, ISO-DEP/EMV, FeliCa, ISO 15693), verifica assinatura ECC de fábrica NXP (`GET_VERSION` + `READ_SIG` 32B) e contador de leituras (`READ_CNT`), compara duas tags lado a lado (**Diff**) e gera **QR Code de backup** com compartilhamento PNG.
- **Gravador Inteligente Multi-Registro (25+ tipos):** Wi-Fi (com captura do SSID atual), Bluetooth OOB (com seletor de pareados), Contatos vCard/SMS/Telefone/WhatsApp/ICE (com seletor nativo da agenda), Endereços/Mapas/Destino (com GPS atual e geocodificação reversa), Apps Android AAR (com seletor de instalados), Nota Criptografada **AES-256-GCM**, Filamento 3D, PIX/Cripto, Link-in-Bio, importação CSV, colar em 1 toque, edição direta nos rascunhos e Multi-Write em lote.
- **Ferramentas & Segurança:** Clonagem 1:1 e 1:N, Apagar, Formatar, Limpeza de Memória Bruta, Senha NTAG21x (PWD/PACK reversível), Bloqueio Permanente (com dupla confirmação), Leitor Hex + Dicionário MIFARE Classic, Console APDU (ISO-DEP) e Benchmark RF.
- **Emulação de Cartão (HCE):** Emulador de Tag NFC Forum Type 4 (`D2760000850101`) e AID personalizado (`F04E464350554C5345`) com monitor APDU em tempo real.
- **Motor de Automações Condicionais & Atalhos:** 17 ações nativas (incluindo Não Perturbe, Play/Pause, Alarme, Timer, Navegação GPS, Webhooks HTTP/IoT, TTS, Lanterna, Volume e mais) com condições `SE` (Horário, Dias da Semana, Bateria, Carregando, Wi-Fi) e atalhos fixáveis na tela inicial.
- **Mascote Interativo & Atualizador Dentro do App:** Animações educativas em Compose Canvas com mascote próprio (inclusive reativo ao status de atualização), ícone adaptativo do mascote e atualização direta pelo GitHub Releases com validação SHA-256 e assinatura permanente.

## Assinatura Permanente & CI/CD

Este repositório utiliza uma keystore permanente RSA-4096 salva nos **GitHub Actions Secrets** (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`), garantindo que todas as builds futuras mantenham exatamente a mesma assinatura criptográfica para atualizações contínuas.

Para publicar uma nova versão:
1. Atualize `versionCode` e `versionName` em `app/build.gradle.kts`.
2. Crie e envie uma tag semântica (ex: `git tag -a v1.8.2 -m "NFC Pulse v1.8.2" && git push origin v1.8.2`).
3. O workflow `Build & Release Signed APK` compilará, assinará, verificará com `apksigner`, gerará o SHA-256 e publicará a Release automaticamente — pronta para o atualizador interno do aplicativo!
