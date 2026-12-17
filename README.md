# VM Vision AI

Visão computacional no aparelho, em duas versões:

- **Web (PC e celular):** https://vilsonmeira.github.io/VM-Vision-AI/ — câmera com detecção de objetos e contagem de pessoas (COCO-SSD/TensorFlow.js), nomes em português, confiança, pausar, trocar câmera e modo econômico.
- **Android (Kotlin + CameraX + ML Kit):** câmera em tempo real, detecção de objetos e localização de rostos, cadastro de pessoas com consentimento registrado localmente.

## O que o app faz — e o que não faz
- Detecta objetos e conta pessoas/rostos.
- **Não identifica quem é a pessoa**, não armazena biometria e não guarda fotos.
- Processamento local: as imagens não são enviadas para servidor.

## Privacidade e segurança
- Cadastro somente com consentimento explícito, armazenado localmente e com opção de exclusão.
- Não usar para vigilância secreta ou identificação de pessoas sem autorização.
