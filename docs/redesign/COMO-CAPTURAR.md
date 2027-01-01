# Como capturar as telas (antes × depois do redesign)

As capturas saem de um teste JVM (Robolectric + Roborazzi), sem emulador:
`app/src/test/java/com/unasp/sobra/screenshots/ScreenshotTest.kt`.
Cada `@Test` desenha **uma tela** com dados fictícios pt-BR (renda R$ 5.200, gastos R$ 3.480,
disponível R$ 1.720) e grava `<tela>.png` (ex.: `home.png`, `gastos.png`, `novo-gasto.png`).

## Rodar

```bash
export ANDROID_HOME=/opt/android-sdk
./gradlew --no-daemon :app:testDebugUnitTest --tests '*ScreenshotTest*'
```

Por padrão as imagens vão para `app/build/screenshots/`.

Para gravar direto em outra pasta (caminho relativo à raiz do repositório):

```bash
# "depois" do redesign
./gradlew --no-daemon :app:testDebugUnitTest --tests '*ScreenshotTest*' -Psobra.screenshots.dir=docs/redesign/depois
```

Uma tela só: `--tests '*ScreenshotTest.home'`.

## Pastas

| Pasta | O que é |
|---|---|
| `docs/redesign/antes/` | Telas antes do redesign (não altere) |
| `docs/redesign/depois/` | Telas depois do redesign (gere com o comando acima) |

Os nomes dos arquivos e das funções de teste são estáveis: `antes/home.png` se compara com
`depois/home.png`. Ao redesenhar uma tela, mantenha o `@Test` dela (ajuste só os parâmetros se a
assinatura do composable mudar). Tela nova = `@Test` novo.

## Detalhes

- Tamanho: 393 × 852 dp em xxhdpi (1179 × 2556 px). As versões `-completa`/`-completo`
  usam uma tela de 2400 dp de altura para mostrar o conteúdo abaixo da dobra.
- As telas rodam com `LocalInspectionMode = true` (como nos `@Preview`): sem animação de
  entrada e sem ViewModel.
- `excluir-conta.png` é um `Dialog` de verdade; é capturado com `captureScreenRoboImage` (tela
  inteira). No Robolectric o diálogo ocupa a largura toda (no aparelho tem margens laterais).
- `contas*.png` e o card "Contas do mês" da Home usam o mês atual (`YearMonth.now()`), então as
  datas mudam conforme o dia em que o teste roda. O resto usa datas fixas (dezembro de 2026).

## Erro 429 ao baixar o Robolectric

O Maven Central limita downloads por IP dos jars grandes do Robolectric
(`nativeruntime-dist-compat`, `android-all`). Se o build falhar com `429 Too Many Requests`,
coloque o espelho oficial do Google na frente, só na sua máquina, em
`~/.gradle/init.d/robolectric-mirror.init.gradle.kts`:

```kotlin
settingsEvaluated {
    val repos = dependencyResolutionManagement.repositories
    val mirror = repos.maven {
        name = "CentralGoogleMirror"
        url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        content { includeGroup("org.robolectric") }
    }
    repos.remove(mirror)
    repos.addFirst(mirror)
}
```
