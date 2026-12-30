$ErrorActionPreference='Stop'
$testDir=Join-Path $PSScriptRoot 'build/sleep-timer-test'
$fixtures=@{
 'android/os/Looper.java'='package android.os; public class Looper { public static Looper getMainLooper(){return new Looper();} }'
 'android/os/SystemClock.java'='package android.os; public class SystemClock { public static long now; public static long elapsedRealtime(){return now;} }'
 'android/os/Handler.java'=@'
package android.os;
import java.util.*;
public class Handler {
 public static List<Runnable> queue=new ArrayList<>();
 public Handler(Looper l){}
 public boolean postDelayed(Runnable r,long delay){if(delay<=0)throw new AssertionError(); queue.add(r);return true;}
 public void removeCallbacks(Runnable r){queue.removeIf(x->x==r);}
 public static void next(){Runnable r=queue.remove(0);r.run();}
}
'@
 'local/rumbletv/TimerTest.java'=@'
package local.rumbletv;
import android.os.*;
public class TimerTest {
 static int pauses; static Object last;
 static void check(boolean v){if(!v)throw new AssertionError();}
 public static void main(String[] args){
  Object first=new Object(),second=new Object();
  check(!SleepTimer.active()&&SleepTimer.status().equals("Off"));
  SystemClock.now=1000; SleepTimer.bind(first); SleepTimer.start(15);
  check(SleepTimer.remainingMillis()==900000&&SleepTimer.status().equals("15:00 remaining"));
  SystemClock.now+=1000; Handler.next(); check(pauses==0&&SleepTimer.remainingMillis()==899000);
  try{SleepTimer.start(0);throw new AssertionError();}catch(IllegalArgumentException expected){}
  check(SleepTimer.active());
  SleepTimer.bind(second); SleepTimer.unbind(first); SystemClock.now+=899000; Handler.next();
  check(pauses==1&&last==second&&!SleepTimer.active()&&Handler.queue.isEmpty());
  SleepTimer.start(1); SleepTimer.cancel(); check(Handler.queue.isEmpty()&&!SleepTimer.active());
  SleepTimer.start(1); SystemClock.now+=30000; SleepTimer.start(2); SystemClock.now+=60000;
  Handler.next(); check(pauses==1&&SleepTimer.remainingMillis()==60000&&Handler.queue.size()==1);
  SystemClock.now+=60000; Handler.next(); check(pauses==2&&!SleepTimer.active());
  SleepTimer.bind(first); SleepTimer.unbind(first); SleepTimer.start(1); SystemClock.now+=120000; Handler.next();
  check(pauses==2&&!SleepTimer.active());
  System.out.println("Sleep timer passed: deadline, replacement, cancellation, player changes, expiry once, missing player and invalid input.");
 }
}
'@
}
foreach($fixture in $fixtures.GetEnumerator()){
 $path=Join-Path $testDir $fixture.Key
 New-Item -ItemType Directory (Split-Path $path) -Force | Out-Null
 [IO.File]::WriteAllText($path,$fixture.Value)
}
$source=Get-Content "$PSScriptRoot/extension/src/main/java/local/rumbletv/SleepTimer.java" -Raw
$source=$source.Replace('public static void pause(Object current) { }','public static void pause(Object current) { TimerTest.pauses++; TimerTest.last=current; }')
[IO.File]::WriteAllText("$testDir/local/rumbletv/SleepTimer.java",$source)
$jdk=if($env:JAVA_HOME){Join-Path $env:JAVA_HOME 'bin'}else{Split-Path (Get-Command javac).Source}
$sources=@(Get-ChildItem $testDir -Filter '*.java' -Recurse | ForEach-Object FullName)
& "$jdk/javac.exe" -d $testDir @sources
if($LASTEXITCODE -ne 0){throw 'Timer test compilation failed'}
& "$jdk/java.exe" -cp $testDir local.rumbletv.TimerTest
if($LASTEXITCODE -ne 0){throw 'Timer assertions failed'}
