$ErrorActionPreference = "Stop"

$appRoot = "desktopApp/build/compose/binaries/main/app/BitChord"
$appDirectory = Join-Path $appRoot "app"
$moduleDirectory = Join-Path $appDirectory "javafx"
$launcherConfig = Join-Path $appDirectory "BitChord.cfg"
$runtimeImage = Join-Path $appRoot "runtime"
$javac = Join-Path $env:JAVA_HOME "bin/javac.exe"
$jarTool = Join-Path $env:JAVA_HOME "bin/jar.exe"
$jpackage = Join-Path $env:JAVA_HOME "bin/jpackage.exe"

foreach ($requiredPath in @($moduleDirectory, $launcherConfig, $runtimeImage, $javac, $jarTool, $jpackage)) {
    if (-not (Test-Path -LiteralPath $requiredPath)) {
        throw "JavaFX packaged-runtime check is missing: $requiredPath"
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

# The production jlink image intentionally contains no java.exe/javaw.exe launcher.
# BitChord.exe starts the JVM directly. Build a tiny jpackage app-image with this
# exact runtime image so the test exercises the same JVM/modules as the real app.
$tempRoot = Join-Path $env:RUNNER_TEMP "bitchord-javafx-webview-smoke"
$inputDirectory = Join-Path $tempRoot "input"
$classes = Join-Path $tempRoot "classes"
$outputDirectory = Join-Path $tempRoot "output"
$inputJavaFx = Join-Path $inputDirectory "javafx"
New-Item -ItemType Directory -Force -Path $inputDirectory, $classes, $inputJavaFx, $outputDirectory | Out-Null
$moduleJars | ForEach-Object {
    Copy-Item -LiteralPath $_.FullName -Destination $inputJavaFx
}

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

& $javac --module-path $moduleDirectory --add-modules javafx.web -d $classes $sourcePath
if ($LASTEXITCODE -ne 0) {
    throw "JDK 21 could not compile the JavaFX WebView smoke test"
}

$jarPath = Join-Path $inputDirectory "FxWebViewSmoke.jar"
& $jarTool --create --file $jarPath --main-class FxWebViewSmoke -C $classes .
if ($LASTEXITCODE -ne 0) {
    throw "Could not create the JavaFX WebView smoke-test JAR"
}

$jpackageArguments = @(
    "--type", "app-image",
    "--dest", $outputDirectory,
    "--name", "FxWebViewSmoke",
    "--input", $inputDirectory,
    "--main-jar", "FxWebViewSmoke.jar",
    "--main-class", "FxWebViewSmoke",
    "--runtime-image", $runtimeImage,
    "--java-options", "--module-path=$APPDIR/javafx",
    "--java-options", "--add-modules=javafx.web",
    "--java-options", "-Dprism.order=sw",
    "--win-console"
)
& $jpackage @jpackageArguments
if ($LASTEXITCODE -ne 0) {
    throw "Could not create the WebView smoke app-image using the BitChord jlink runtime"
}

$smokeExe = Join-Path $outputDirectory "FxWebViewSmoke/FxWebViewSmoke.exe"
if (-not (Test-Path -LiteralPath $smokeExe -PathType Leaf)) {
    throw "The JavaFX smoke launcher was not created: $smokeExe"
}

& $smokeExe
if ($LASTEXITCODE -ne 0) {
    throw "The BitChord jlink runtime failed to initialize JavaFX WebView (exit code $LASTEXITCODE)"
}

Write-Host "PASS: BitChord jlink runtime resolves named JavaFX modules and starts WebView"
