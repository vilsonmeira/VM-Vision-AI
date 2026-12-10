# VM Vision AI

Aplicativo Android de visão computacional para:
- visualizar a câmera em tempo real;
- detectar objetos e apresentar rótulos;
- cadastrar pessoas com consentimento e comparar rostos localmente;
- manter histórico e gerar relatórios.

## Estado atual
**Etapa 1 — estrutura Android e câmera.** Esta primeira versão prepara o projeto e a visualização da câmera. Os modelos de IA, cadastro biométrico e relatórios serão adicionados nas próximas etapas.

## Privacidade e segurança
- O reconhecimento facial será restrito a pessoas cadastradas com consentimento explícito.
- Dados biométricos devem ser armazenados com proteção e opção de exclusão.
- A detecção de objetos deve priorizar processamento local.
- Não usar o app para vigilância secreta ou identificação de pessoas sem autorização.

## Abrir no Android Studio
Abra a pasta do projeto no Android Studio e aguarde a sincronização do Gradle. O projeto usa Kotlin, Jetpack Compose e CameraX.
