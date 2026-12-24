$ErrorActionPreference = "Stop"

$appRoot = "desktopApp/build/compose/binaries/main/app/BitChord"
$appDirectory = Join-Path $appRoot "app"
$moduleDirectory = Join-Path $appDirectory "javafx"
$launcherConfig = Join-Path $appDirectory "BitChord.cfg"
$runtime = Join-Path $appRoot "runtime/bin/java.exe"
$javac = Join-Path $env:JAVA_HOME "bin/javac.exe"

foreach ($path in @($moduleDirectory, $launcherConfig, $runtime, $javac)) {
    if (-not (Test-Path -LiteralPath $path)) {
        throw "JavaFX packaged-runtime check is missing: $path"
    }
}

$expectedModules = @("base", "graphics", "controls", "media", "web")
$moduleJars = @(Get-ChildItem -LiteralPath $moduleDirectory -Filter "javafx-*.jar" -File)
foreach ($module in $expectedModules) {
    $matches = @($moduleJars | Where-Object { $_.Name -match "^javafx-$module-.*-win-.*\.jar$" })
    if ($matches.Count -ne 1) {
        throw "Expected one packaged Windows JavaFX module JAR for $module; found $($matches.Count)"
    }
}
if ($moduleJars.Count -ne $expectedModules.Count) {
    throw "Expected exactly five JavaFX modules in the packaged module path; found $($moduleJars.Count)"
}

$configLines = @(Get-Content -LiteralPath $launcherConfig)
if (@($configLines | Where-Object { $_ -match '^app\.classpath=.*javafx-' }).Count -ne 0) {
    throw "JavaFX modules must not remain on the packaged application classpath"
}
if ($configLines -notcontains 'java-options=--module-path=$APPDIR/javafx') {
    throw "The packaged launcher is missing its JavaFX module path"
}
if ($configLines -notcontains 'java-options=--add-modules=javafx.web') {
    throw "The packaged launcher is missing javafx.web activation"
}

$tempRoot = Join-Path $env:RUNNER_TEMP "bitchord-javafx-webview-smoke"
New-Item -ItemType Directory -Force -Path $tempRoot | Out-Null
$sourcePath = Join-Path $tempRoot "FxWebViewSmoke.java"
$source = @'
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.scene.web.WebView;

public final class FxWebViewSmoke {
    public static void main(String[] args) throws Exception {
        CountDownLatch initialized = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.startup(() -> {
            try {
                WebView view = new WebView();
                if (view.getEngine() == null) {
                    throw new IllegalStateException("JavaFX WebEngine was not created");
                }
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                initialized.countDown();
            }
        });
        if (!initialized.await(20, TimeUnit.SECONDS)) {
            throw new AssertionError("JavaFX toolkit did not initialize within 20 seconds");
        }
        Platform.exit();
        if (failure.get() != null) {
            throw new AssertionError("JavaFX WebView initialization failed", failure.get());
        }
        System.out.println("PASS: packaged JavaFX toolkit and WebView initialized");
    }
}
'@
Set-Content -LiteralPath $sourcePath -Value $source -Encoding utf8

$classes = Join-Path $tempRoot "classes"
New-Item -ItemType Directory -Force -Path $classes | Out-Null
& $javac --module-path $moduleDirectory --add-modules javafx.web -d $classes $sourcePath
if ($LASTEXITCODE -ne 0) {
    throw "JDK 21 could not compile the JavaFX WebView smoke test"
}

& $runtime -Dprism.order=sw --module-path $moduleDirectory --add-modules javafx.web -cp $classes FxWebViewSmoke
if ($LASTEXITCODE -ne 0) {
    throw "The packaged runtime failed to initialize JavaFX WebView"
}

Write-Host "PASS: slim packaged runtime resolves named JavaFX modules and starts WebView"
