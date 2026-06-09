# GeoKMP — App Multiplataforma com Geolocalização

Projeto desenvolvido para a disciplina **Programação para Dispositivos Móveis II** — UNIVALI.

## 📱 Funcionalidades

- Verificação e solicitação de permissão de localização
- Obtenção de coordenadas (Latitude e Longitude) via botão
- Rastreamento contínuo em tempo real com indicador visual

## 🏗️ Arquitetura

Separação clara em três camadas:

| Camada | Localização | Responsabilidade |
|--------|-------------|-----------------|
| **Domain** | `commonMain` | `LocationRepository` (interface) + `LocationData` (modelo) |
| **Data** | `androidMain` / `iosMain` | Implementações nativas (`AndroidLocationRepository`, `IosLocationRepository`) |
| **Presentation** | `commonMain` | `LocationViewModel` com `StateFlow` |
| **UI** | `commonMain` | Compose Multiplatform (`App.kt`) |

## 🛠️ Stack Técnica

- **Kotlin Multiplatform 2.0** + **Compose Multiplatform 1.7**
- **Android**: `FusedLocationProviderClient` (Google Play Services)
- **iOS**: `CLLocationManager` (CoreLocation nativo via `kotlinx.cinterop`)
- **Coroutines**: `Flow`, `callbackFlow`, `suspendCancellableCoroutine`

## ⚠️ Dificuldades Encontradas

### 1. Escolha da Biblioteca de Geolocalização
A MOKO Geo ainda não tem suporte estável para Kotlin 2.x. A decisão foi usar as APIs nativas de cada plataforma diretamente via `expect/actual` e `kotlinx.cinterop` no iOS, mantendo 100% do código de UI e ViewModel compartilhado.

### 2. Gerenciamento de Permissões
No Android, o `ActivityResultLauncher` precisa ser registrado no ciclo de vida da `Activity`, então o `MainActivity` expõe uma `suspend fun` que é passada como lambda para o repositório — desacoplando a lógica de permissão sem vazamento de contexto.

No iOS, o fluxo de permissão é assíncrono via delegate (`locationManagerDidChangeAuthorization`), que é conectado a um `suspendCancellableCoroutine`.

### 3. Rastreamento Contínuo no iOS
O `callbackFlow` cria um segundo delegate temporário para o `startUpdatingLocation()`, evitando conflito com o delegate principal usado para `requestLocation()`.

## 🚀 Como Rodar

### Android
1. Abra o projeto no Android Studio
2. Rode o target `composeApp` em um emulador ou dispositivo

### iOS
1. Execute `./gradlew :composeApp:generateDummyFramework` para gerar o framework
2. Abra `iosApp/iosApp.xcodeproj` no Xcode
3. Rode no simulador ou dispositivo
