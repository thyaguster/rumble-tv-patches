$ErrorActionPreference = 'Stop'
$testDir = Join-Path $PSScriptRoot 'build/video-scaling-test'
$fixtures = @{
    'local/rumbletv/RuntimeSettings.java' = 'package local.rumbletv; public final class RuntimeSettings { public static boolean fill=true; public static boolean fillScreenEnabled() { return fill; } }'
    'android/content/Context.java' = 'package android.content; public class Context {}'
    'android/content/ContextWrapper.java' = 'package android.content; public class ContextWrapper extends Context { private final Context base; public ContextWrapper(Context base) { this.base=base; } public Context getBaseContext() { return base; } }'
    'android/app/Activity.java' = 'package android.app; public class Activity extends android.content.ContextWrapper { public boolean pip; public int checks; public Activity(boolean pip) { super(null); this.pip=pip; } public boolean isInPictureInPictureMode() { checks++; return pip; } }'
    'android/os/Build.java' = 'package android.os; public final class Build { public static final class VERSION { public static int SDK_INT=36; } }'
    'android/view/View.java' = 'package android.view; public class View { private final android.content.Context context; public View(android.content.Context context) { this.context=context; } public android.content.Context getContext() { return context; } }'
    'local/rumbletv/FakeMode.java' = 'package local.rumbletv; public enum FakeMode { FIT, ZOOM, OTHER }'
}
foreach ($fixture in $fixtures.GetEnumerator()) {
    $path = Join-Path $testDir $fixture.Key
    New-Item -ItemType Directory (Split-Path $path) -Force | Out-Null
    [IO.File]::WriteAllText($path, $fixture.Value)
}
# Production code with only the app-specific enum bridge replaced by a fixture.
$source = Get-Content "$PSScriptRoot/extension/src/main/java/local/rumbletv/VideoScaling.java" -Raw
$bridge = 'public static Object zoomMode() { return null; }'
if (!$source.Contains($bridge)) { throw 'Unexpected enum bridge; review the fixture' }
$source = $source.Replace($bridge, 'public static Object zoomMode() { return FakeMode.ZOOM; }')
[IO.File]::WriteAllText("$testDir/local/rumbletv/VideoScaling.java", $source)
$tests = @'
import android.app.Activity;
import android.content.*;
import android.os.Build;
import android.view.View;
import local.rumbletv.*;
public class VideoScalingTest {
    private static void same(Object expected, Object result) {
        if (result != expected) throw new AssertionError("Expected " + expected + ", got " + result);
    }
    private static Object mode(Context context, int width, int height, Object current) {
        return VideoScaling.resizeMode(new View(context), width, height, current);
    }
    public static void main(String[] args) {
        Context plain = new Context();
        same(FakeMode.ZOOM, mode(plain, 1280, 720, FakeMode.FIT));
        same(FakeMode.FIT, mode(plain, 720, 1280, FakeMode.FIT));
        same(FakeMode.FIT, mode(plain, 720, 720, FakeMode.FIT));
        same(FakeMode.FIT, mode(plain, 1280, 0, FakeMode.FIT));
        same(FakeMode.FIT, mode(plain, 0, 720, FakeMode.FIT));
        same(FakeMode.FIT, mode(plain, -1, 720, FakeMode.FIT));
        same(FakeMode.OTHER, mode(plain, 1280, 720, FakeMode.OTHER));
        same(FakeMode.ZOOM, mode(plain, 1280, 720, FakeMode.ZOOM));
        Object unknown = new Object();
        same(unknown, mode(plain, 1280, 720, unknown));
        same(null, mode(plain, 1280, 720, null));
        Activity pip = new Activity(true);
        same(FakeMode.FIT, mode(pip, 1280, 720, FakeMode.FIT));
        same(FakeMode.FIT, mode(new ContextWrapper(new ContextWrapper(pip)), 1280, 720, FakeMode.FIT));
        pip.pip = false;
        same(FakeMode.ZOOM, mode(new ContextWrapper(pip), 1280, 720, FakeMode.FIT));
        Build.VERSION.SDK_INT = 25;
        pip.pip = true;
        pip.checks = 0;
        same(FakeMode.ZOOM, mode(pip, 1280, 720, FakeMode.FIT));
        if (pip.checks != 0) throw new AssertionError("Called API 26 method on older SDK");
        Build.VERSION.SDK_INT = 36;
        ContextWrapper cycle = new ContextWrapper(null) {
            @Override public Context getBaseContext() { return this; }
        };
        same(FakeMode.ZOOM, mode(cycle, 1280, 720, FakeMode.FIT));
        RuntimeSettings.fill=false;
        same(FakeMode.FIT, mode(plain, 1280, 720, FakeMode.FIT));
        System.out.println("Video scaling assertions passed: orientation, dimensions, existing modes, PiP, wrapped contexts and SDK guard.");
    }
}
'@
[IO.File]::WriteAllText("$testDir/VideoScalingTest.java", $tests)
$jdk = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin' } else {
    Split-Path (Get-Command javac -ErrorAction Stop).Source
}
$javaFiles = Get-ChildItem -LiteralPath $testDir -Recurse -Filter *.java | ForEach-Object FullName
& "$jdk/javac.exe" -d $testDir @javaFiles
if ($LASTEXITCODE -ne 0) { throw 'Scaling test compilation failed' }
& "$jdk/java.exe" -cp $testDir VideoScalingTest
if ($LASTEXITCODE -ne 0) { throw 'Scaling assertions failed' }
