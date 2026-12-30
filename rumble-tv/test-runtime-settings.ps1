$ErrorActionPreference='Stop'
$testDir=Join-Path $PSScriptRoot 'build/runtime-settings-test'
$fixtures=@{
 'android/content/Context.java'=@'
package android.content;
public abstract class Context {
 public static final int MODE_PRIVATE=0;
 public Context getApplicationContext() { return this; }
 public abstract SharedPreferences getSharedPreferences(String name, int mode);
}
'@
 'android/content/SharedPreferences.java'=@'
package android.content;
public interface SharedPreferences {
 boolean getBoolean(String key, boolean fallback);
 int getInt(String key, int fallback);
 String getString(String key, String fallback);
 Editor edit();
 interface Editor { Editor putBoolean(String key, boolean value); Editor putInt(String key, int value); Editor putString(String key, String value); Editor clear(); void apply(); }
}
'@
 'local/rumbletv/TestState.java'='package local.rumbletv; public class TestState { public static boolean installed; }'
}
foreach ($fixture in $fixtures.GetEnumerator()) {
 $path=Join-Path $testDir $fixture.Key
 New-Item -ItemType Directory (Split-Path $path) -Force | Out-Null
 [IO.File]::WriteAllText($path,$fixture.Value)
}
# Production code with only the patch-filled settings/default bridges substituted.
$source=Get-Content "$PSScriptRoot/extension/src/main/java/local/rumbletv/RuntimeSettings.java" -Raw
$source=$source.Replace('settingsInstalled() { return false; }','settingsInstalled() { return TestState.installed; }')
$source=$source.Replace('defaultSkipSeconds() { return 30; }','defaultSkipSeconds() { return 15; }')
$source=$source.Replace('defaultQualityHeight() { return 1080; }','defaultQualityHeight() { return 720; }')
[IO.File]::WriteAllText("$testDir/local/rumbletv/RuntimeSettings.java",$source)
$tests=@'
import android.content.*;
import java.util.*;
import local.rumbletv.*;
public class RuntimeSettingsTest {
 static class Prefs implements SharedPreferences, SharedPreferences.Editor {
  Map<String,Object> data=new HashMap<>();
  public boolean getBoolean(String k,boolean d) { return data.containsKey(k)?(Boolean)data.get(k):d; }
  public int getInt(String k,int d) { return data.containsKey(k)?(Integer)data.get(k):d; }
  public String getString(String k,String d) { return data.containsKey(k)?(String)data.get(k):d; }
  public Editor edit() { return this; }
  public Editor putBoolean(String k,boolean v) { data.put(k,v); return this; }
  public Editor putInt(String k,int v) { data.put(k,v); return this; }
  public Editor putString(String k,String v) { data.put(k,v); return this; }
  public Editor clear() { data.clear(); return this; }
  public void apply() {}
 }
 static class App extends Context {
  final Prefs prefs=new Prefs();
  public SharedPreferences getSharedPreferences(String name,int mode) {
   if (!name.equals("rumble_tv_patch_settings") || mode!=MODE_PRIVATE) throw new AssertionError("Preference isolation changed");
   return prefs;
  }
 }
 static void check(boolean ok) { if (!ok) throw new AssertionError(); }
 public static void main(String[] args) {
  check(RuntimeSettings.skipSeconds()==15 && RuntimeSettings.qualityHeight()==720);
  App app=new App(); RuntimeSettings.initialize(app);
  RuntimeSettings.setInt(RuntimeSettings.SKIP,10); RuntimeSettings.setInt(RuntimeSettings.QUALITY,480);
  RuntimeSettings.setBoolean(RuntimeSettings.FILL,false); RuntimeSettings.setBoolean(RuntimeSettings.RELATED,false);
  RuntimeSettings.setText("hidden_channels", "Example");
  check(RuntimeSettings.text("hidden_channels").isEmpty());
  check(RuntimeSettings.skipMillis()==15000 && RuntimeSettings.qualityHeight()==720);
  check(RuntimeSettings.fillScreenEnabled() && RuntimeSettings.hideRelatedEnabled());
  TestState.installed=true;
  RuntimeSettings.setText("hidden_channels", "Example, Another");
  check(RuntimeSettings.text("hidden_channels").equals("Example, Another"));
  app.prefs.data.put("hidden_channels", 7);
  check(RuntimeSettings.text("hidden_channels").isEmpty());
  check(RuntimeSettings.skipMillis()==10000 && RuntimeSettings.qualityHeight()==480);
  check(!RuntimeSettings.fillScreenEnabled() && !RuntimeSettings.hideRelatedEnabled());
  RuntimeSettings.initialize(app);
  check(RuntimeSettings.skipSeconds()==10 && RuntimeSettings.qualityHeight()==480);
  RuntimeSettings.setInt(RuntimeSettings.QUALITY,0);
  check(RuntimeSettings.startingHeight(360)==360 && RuntimeSettings.adaptiveQuality(true));
  check(!RuntimeSettings.adaptiveQuality(false));
  RuntimeSettings.setInt(RuntimeSettings.QUALITY,1080);
  check(RuntimeSettings.startingHeight(360)==1080 && !RuntimeSettings.adaptiveQuality(true));
  RuntimeSettings.setInt(RuntimeSettings.SKIP,0); RuntimeSettings.setInt(RuntimeSettings.QUALITY,123);
  check(RuntimeSettings.skipSeconds()==15 && RuntimeSettings.qualityHeight()==720);
  app.prefs.data.put(RuntimeSettings.SKIP,"bad"); app.prefs.data.put(RuntimeSettings.QUALITY,true);
  app.prefs.data.put(RuntimeSettings.FILL,123);
  check(RuntimeSettings.skipSeconds()==15 && RuntimeSettings.qualityHeight()==720 && RuntimeSettings.fillScreenEnabled());
  RuntimeSettings.reset();
  check(app.prefs.data.isEmpty() && RuntimeSettings.skipSeconds()==15 && RuntimeSettings.qualityHeight()==720);
  check(RuntimeSettings.fillScreenEnabled() && RuntimeSettings.hideRelatedEnabled());
  System.out.println("Runtime settings assertions passed: defaults, opt-in isolation, stored values, invalid types, Auto passthrough and reset.");
 }
}
'@
[IO.File]::WriteAllText("$testDir/RuntimeSettingsTest.java",$tests)
$jdk=if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin' } else { Split-Path (Get-Command javac -ErrorAction Stop).Source }
$files=Get-ChildItem $testDir -Recurse -Filter *.java | ForEach-Object FullName
& "$jdk/javac.exe" -d $testDir @files
if ($LASTEXITCODE -ne 0) { throw 'Runtime settings test compilation failed' }
& "$jdk/java.exe" -cp $testDir RuntimeSettingsTest
if ($LASTEXITCODE -ne 0) { throw 'Runtime settings assertions failed' }
