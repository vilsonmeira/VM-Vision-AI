# Plano de evolução — VM Vision AI

**Repositório:** `vilsonmeira/VM-Vision-AI`  
**Plataforma:** Android nativo, Kotlin, Jetpack Compose  
**Branch deste documento:** `docs/roadmap-modulos-ia`

## 1. Estado atual verificado

A implementação existente deve ser preservada. No código atual:

- A tela principal usa Jetpack Compose e possui as abas **Câmera** e **Pessoas**.
- CameraX abre a câmera traseira e envia quadros para análise.
- ML Kit Object Detection classifica objetos no fluxo da câmera.
- ML Kit Face Detection localiza e conta rostos; isso **não identifica a identidade**.
- O cadastro de pessoas guarda nome, identificador e data de consentimento em SharedPreferences.
- O cadastro atual não guarda fotos biométricas nem cria modelos/embeddings faciais.
- O Gradle já inclui CameraX, ML Kit Object Detection e Face Detection.

Observação: o README menciona histórico e relatórios como objetivos, mas eles ainda não estão implementados no código atual. Este plano separa claramente recursos existentes de recursos futuros.

## 2. Princípios de implementação

1. Não substituir a tela atual nem remover as abas Câmera/Pessoas; evoluí-las gradualmente.
2. Manter análise local como padrão e permitir sincronização remota somente quando configurada pelo usuário.
3. Separar captura, inferência, persistência e interface em módulos para evitar concentrar toda a lógica em MainActivity.kt.
4. Usar modelos leves e execução assíncrona, com controle de taxa de quadros e consumo de bateria.
5. Não gravar vídeo continuamente por padrão. Guardar apenas eventos e miniaturas quando a pessoa ativar essa opção.
6. Para reconhecimento facial, exigir consentimento explícito, opção de revogação e exclusão; proteger modelos biométricos com chave do Android Keystore. Não identificar pessoas desconhecidas nominalmente.
7. Placas e imagens de câmeras são dados sensíveis no contexto de vigilância: restringir acesso, limitar retenção e registrar a finalidade.
8. Detecção de queda é um alerta automatizado sujeito a falsos positivos/negativos; não apresentar como diagnóstico nem substituir socorro humano.

## 3. Arquitetura proposta

Organizar o código por responsabilidade, mantendo o namespace `br.com.vmvisionai`:

- `camera/`: CameraX, seleção de lente, fontes de vídeo e ciclo de vida.
- `vision/objects/`: detector de objetos ML Kit/TFLite/YOLO.
- `vision/faces/`: detecção existente e, em etapa separada, correspondência local consentida.
- `vision/motion/`: movimento, zonas e permanência.
- `vision/vehicles/`: detector de veículos, região de placa e OCR.
- `vision/pose/`: pontos corporais e regras de possível queda.
- `voice/`: comandos, reconhecimento de fala e Text-to-Speech.
- `data/local/`: Room, DAO, entidades e migrações.
- `data/security/`: criptografia, Android Keystore e política de retenção.
- `data/sync/`: sincronização opcional, isolada da operação offline.
- `ui/`: telas Compose e componentes.

Criar interfaces comuns para os analisadores, por exemplo `FrameAnalyzer`, `DetectionResult` e `CameraSource`, para permitir trocar modelos sem reescrever a interface. A análise deve usar uma fila limitada (KEEP_ONLY_LATEST) e fechar cada ImageProxy em todos os caminhos de sucesso/erro.

## 4. Fases e entregas

### Fase 0 — Fundação e regressão
- Manter o comportamento atual da câmera, detecção de objetos, detecção facial e cadastro autorizado.
- Extrair a análise de quadros e os detectores de MainActivity para classes próprias.
- Criar testes unitários para persistência de pessoas e testes instrumentados para permissões/ciclo de vida da câmera.
- Configurar CI para compilar Debug e executar testes.

**Aceite:** o app compila; a câmera abre/fecha sem travar; objetos e rostos continuam aparecendo; cadastrar e excluir pessoa continua funcionando.

### Fase 1 — Pessoas e objetos
- Evoluir cadastro para incluir captura de amostra somente após consentimento específico para reconhecimento facial.
- Criar fluxo de revisão, recaptura, revogação e exclusão de amostras.
- Implementar comparação facial local com limiar configurável e opção “não reconhecido”; nunca forçar correspondência.
- Exibir caixas delimitadoras, rótulos e confiança dos objetos na prévia.
- Avaliar modelo de detecção de objetos TFLite/YOLO compatível com a licença e com o desempenho dos aparelhos.

**Aceite:** reconhecimento só compara com cadastros consentidos; dados biométricos não são enviados à nuvem; objetos são rotulados sem bloquear a prévia.

### Fase 2 — Assistente por voz
- Adicionar botão de microfone com estados visíveis (ouvindo/processando/falha).
- Comandos locais: iniciar/parar análise, alternar câmera, ler resumo da cena, consultar eventos recentes.
- Respostas por Text-to-Speech.
- Verificar disponibilidade de reconhecimento de fala no dispositivo; oferecer fallback sem voz e não prometer offline quando o mecanismo instalado depender de rede.

**Aceite:** comandos permitidos funcionam com feedback visual e podem ser cancelados.

### Fase 3 — Segurança e movimento
- Implementar detecção de movimento por comparação de quadros, com limiar e estabilização.
- Permitir zonas de interesse configuráveis e detecção de permanência.
- Criar regras de alerta e silenciamento, sem enviar notificações sem autorização.
- Diferenciar “movimento detectado” de “pessoa identificada”.

**Aceite:** alertas configuráveis, com redução de falsos disparos e histórico de eventos.

### Fase 4 — Veículos e placas
- Detectar categorias de veículos com modelo local.
- Recortar região provável da placa e executar OCR.
- Mostrar leitura como sugestão com confiança; permitir correção manual.
- Não inferir proprietário, endereço ou identidade a partir da placa.

**Aceite:** veículo e texto detectados localmente; leituras incertas são marcadas como incertas.

### Fase 5 — Histórico e memória visual
- Introduzir Room com entidades para eventos, fonte de câmera, tipo de detecção, horário, confiança e caminho de miniatura.
- Filtros por data, câmera e categoria; busca por texto OCR.
- Retenção configurável e botão para apagar eventos e miniaturas.
- Exportação de relatório somente por ação explícita do usuário.

**Aceite:** histórico persiste após reinício, respeita retenção e exclusão remove os arquivos associados.

### Fase 6 — Múltiplas câmeras
- Criar cadastro de fontes: câmera traseira/frontal do aparelho e câmeras IP compatíveis, quando configuradas.
- Para câmeras locais, consultar suporte de câmera simultânea do hardware antes de abrir duas lentes.
- Para câmeras IP, implementar adaptador de rede e autenticação segura; não armazenar senhas em texto puro.
- Limitar número de fluxos simultâneos conforme memória, temperatura e desempenho.

**Aceite:** usuário consegue adicionar/remover fontes e ver claramente quais estão conectadas. Não prometer simultaneidade em aparelhos que não a suportam.

### Fase 7 — Detecção de quedas
- Usar estimativa de pose corporal (por exemplo, modelo MediaPipe/TFLite validado para Android).
- Combinar orientação do corpo, mudança brusca e período de imobilidade; permitir ajuste de sensibilidade.
- Exigir confirmação do usuário quando possível e disponibilizar cancelar/falso alarme.
- Notificação de emergência só após configuração explícita de contatos e consentimento.

**Aceite:** eventos são apresentados como “possível queda”, nunca como certeza clínica; testar em cenários controlados e documentar limitações.

### Fase 8 — Modo offline e sincronização opcional
- Empacotar modelos essenciais no app e verificar seu checksum/versão.
- Garantir que câmera, detecção local, cadastro autorizado, eventos e histórico funcionem sem internet.
- Colocar sincronização Supabase atrás de uma configuração explícita, com autenticação, criptografia em trânsito e política de conflito.
- Mostrar claramente o estado offline/sincronização pendente.

**Aceite:** desligar internet não impede os recursos locais; nenhuma imagem/biometria é enviada sem configuração e ação autorizada.

## 5. Dependências a avaliar antes de adicionar

- Room e KSP para banco local.
- AndroidX Security Crypto ou criptografia baseada em Android Keystore, escolhendo solução atualmente mantida.
- ML Kit Text Recognition para OCR.
- Modelo TFLite/YOLO para detecção de veículos/placas, validando licença, tamanho e desempenho.
- MediaPipe Tasks Vision ou alternativa TFLite para pose.
- WorkManager para tarefas de sincronização que possam esperar conectividade.

As versões finais devem ser escolhidas em conjunto e testadas com o Gradle/AGP/Kotlin já usados pelo projeto. Evitar adicionar todas as dependências de uma só vez.

## 6. Estratégia de testes

- Build Debug em CI a cada alteração.
- Testes unitários de persistência, retenção, regras de movimento e interpretação de comandos.
- Testes instrumentados de permissões, rotação, pausa/retomada e encerramento da câmera.
- Testes em aparelho real para temperatura, bateria, FPS e memória.
- Testes de falso positivo/negativo para reconhecimento facial, placas e quedas.
- Teste offline com Wi-Fi e dados móveis desativados.
- Teste de migração do cadastro atual de SharedPreferences antes de qualquer mudança de armazenamento.

## 7. Ordem recomendada

Implementar uma fase por vez, em branches pequenas e revisáveis:

1. Fundação e testes de regressão.
2. Pessoas/objetos com resultados visuais.
3. Voz.
4. Movimento e alertas.
5. Veículos e OCR.
6. Histórico Room.
7. Múltiplas câmeras.
8. Possível queda.
9. Offline completo e sincronização opcional.

**Primeiro marco de desenvolvimento:** concluir a Fase 0 sem alterar o comportamento atual e, em seguida, entregar a Fase 1. Não iniciar reconhecimento facial nominal antes de concluir o fluxo de consentimento, proteção, revogação e exclusão.
