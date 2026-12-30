$ErrorActionPreference = 'Stop'
# Run the production list/filter code on the JVM, substituting only the four
# app-specific/configuration bridges that the Morphe patches fill in DEX.
$root = $PSScriptRoot
$testDir = Join-Path $root 'build/home-filter-test'
New-Item -ItemType Directory "$testDir/local/rumbletv" -Force | Out-Null
$source = Get-Content "$root/extension/src/main/java/local/rumbletv/HomeFilters.java" -Raw
$source = $source.Replace('StreamFilters.hidden(video)', 'false') # Separate policy has its own tests.
$source = $source.Replace('return false; }', 'return ((Boolean) video).booleanValue(); }')
$source = $source.Replace('sectionKind(Object section) { return "";', 'sectionKind(Object section) { return ((String[]) section)[0];')
$source = $source.Replace('sectionTitle(Object section) { return "";', 'sectionTitle(Object section) { return ((String[]) section)[1];')
$source = $source.Replace('hiddenTitles() { return "";', 'hiddenTitles() { return " Featured , , SPORTS ";')
[IO.File]::WriteAllText("$testDir/local/rumbletv/HomeFilters.java", $source)
$tests = @'
import java.util.*;
import local.rumbletv.HomeFilters;
public class HomeFiltersTest {
    private static void check(boolean valid) { if (!valid) throw new AssertionError(); }
    public static void main(String[] args) {
        check(HomeFilters.filterVideos(null) == null);
        check(HomeFilters.filterSections(null) == null);
        List<Object> videos = Collections.unmodifiableList(Arrays.asList(false, true, false, null));
        check(HomeFilters.filterVideos(videos).equals(Arrays.asList(false, false, null)));
        check(videos.size() == 4);
        check(HomeFilters.filterVideos(Arrays.asList(true, true)).isEmpty());
        check(HomeFilters.filterVideos(Collections.emptyList()).isEmpty());
        String[] normal = {"videos", "Trending"};
        String[] partialTitle = {"videos", "Featured creators"};
        List<Object> sections = Collections.unmodifiableList(Arrays.asList(
            new String[]{"SHORTS", "Clips"}, new String[]{"videos", "featured"},
            normal, new String[]{"creators", " Sports "}, partialTitle, null));
        check(HomeFilters.filterSections(sections).equals(Arrays.asList(normal, partialTitle, null)));
        check(sections.size() == 6);
        check(HomeFilters.filterSections(Collections.emptyList()).isEmpty());
        System.out.println("Home filter assertions passed (null, empty, promoted, kind/title, order, immutable inputs).");
    }
}
'@
[IO.File]::WriteAllText("$testDir/HomeFiltersTest.java", $tests)
$jdk = if ($env:JAVA_HOME) {
    Join-Path $env:JAVA_HOME 'bin'
} else {
    Split-Path (Get-Command javac -ErrorAction Stop).Source
}
& "$jdk/javac.exe" -d $testDir "$testDir/local/rumbletv/HomeFilters.java" "$testDir/HomeFiltersTest.java"
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed' }
& "$jdk/java.exe" -cp $testDir HomeFiltersTest
if ($LASTEXITCODE -ne 0) { throw 'Home filter assertions failed' }
