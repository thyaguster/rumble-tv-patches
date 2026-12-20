$ErrorActionPreference = 'Stop'
$testDir = Join-Path $PSScriptRoot 'build/player-ui-test'
New-Item -ItemType Directory "$testDir/local/rumbletv" -Force | Out-Null
# Production filter with only the typed app-field bridge replaced by a fixture.
$source = Get-Content "$PSScriptRoot/extension/src/main/java/local/rumbletv/PlayerUi.java" -Raw
$bridge = 'public static Enum<?> playlistType(Object playlist) { return null; }'
if (!$source.Contains($bridge)) { throw 'Unexpected playlist bridge; review the fixture' }
$source = $source.Replace($bridge,
    'public static Enum<?> playlistType(Object playlist) { return ((FixturePlaylist) playlist).kind; }')
[IO.File]::WriteAllText("$testDir/local/rumbletv/PlayerUi.java", $source)
[IO.File]::WriteAllText("$testDir/local/rumbletv/RuntimeSettings.java", 'package local.rumbletv; public final class RuntimeSettings { public static boolean hide=true; public static boolean hideRelatedEnabled() { return hide; } }')
$fixture = @'
package local.rumbletv;
import java.util.List;
public final class FixturePlaylist {
    public enum Kind {
        PlayList, Other, UpNext {
            @Override public String toString() { return "Localized Up Next"; }
        }
    }
    public final Kind kind;
    public final List<String> videos;
    public FixturePlaylist(Kind kind, List<String> videos) { this.kind=kind; this.videos=videos; }
}
'@
[IO.File]::WriteAllText("$testDir/local/rumbletv/FixturePlaylist.java", $fixture)
$tests = @'
import java.util.*;
import local.rumbletv.*;
public class PlayerUiTest {
    private static void same(Object expected, Object result) {
        if (result != expected) throw new AssertionError("Playlist identity changed");
    }
    public static void main(String[] args) {
        List<String> queue = Collections.unmodifiableList(Arrays.asList("first", "next"));
        FixturePlaylist related = new FixturePlaylist(FixturePlaylist.Kind.UpNext, queue);
        FixturePlaylist named = new FixturePlaylist(FixturePlaylist.Kind.PlayList, queue);
        FixturePlaylist unknown = new FixturePlaylist(FixturePlaylist.Kind.Other, queue);
        FixturePlaylist noKind = new FixturePlaylist(null, queue);
        same(null, PlayerUi.visiblePlaylist(null));
        same(null, PlayerUi.visiblePlaylist(related));
        same(named, PlayerUi.visiblePlaylist(named));
        same(unknown, PlayerUi.visiblePlaylist(unknown));
        same(noKind, PlayerUi.visiblePlaylist(noKind));
        same(queue, related.videos);
        same(queue, named.videos);
        if (!queue.equals(Arrays.asList("first", "next"))) throw new AssertionError("Queue was modified");
        FixturePlaylist empty = new FixturePlaylist(FixturePlaylist.Kind.PlayList, Collections.emptyList());
        same(empty, PlayerUi.visiblePlaylist(empty));
        RuntimeSettings.hide=false;
        same(related, PlayerUi.visiblePlaylist(related));
        System.out.println("Player UI assertions passed: related hidden, named/unknown/null kinds preserved, queue identity and enum names retained.");
    }
}
'@
[IO.File]::WriteAllText("$testDir/PlayerUiTest.java", $tests)
$jdk = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin' } else {
    Split-Path (Get-Command javac -ErrorAction Stop).Source
}
& "$jdk/javac.exe" -d $testDir "$testDir/local/rumbletv/PlayerUi.java" "$testDir/local/rumbletv/RuntimeSettings.java" "$testDir/local/rumbletv/FixturePlaylist.java" "$testDir/PlayerUiTest.java"
if ($LASTEXITCODE -ne 0) { throw 'Player UI test compilation failed' }
& "$jdk/java.exe" -cp $testDir PlayerUiTest
if ($LASTEXITCODE -ne 0) { throw 'Player UI assertions failed' }
