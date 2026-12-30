import dalvik.system.DexClassLoader;
import java.lang.reflect.*;
import java.util.*;

/** ART probe against the actual patched APK. Fixtures never run app constructors/network code. */
public final class FeedFilterProbe {
    private static ClassLoader loader;
    private static Object unsafe;
    private static Method allocate;
    private static int assertions;

    private static Class<?> type(String name) throws Exception { return loader.loadClass(name); }
    private static Object fixture(String name) throws Exception { return allocate.invoke(unsafe, type(name)); }
    private static void set(Object object, String field, Object value) throws Exception {
        Field f = object.getClass().getDeclaredField(field);
        f.setAccessible(true);
        f.set(object, value);
    }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        assertions++;
    }
    private static void sameItems(List<?> actual, Object... expected) {
        check(actual.size() == expected.length, "size");
        for (int i = 0; i < expected.length; i++) check(actual.get(i) == expected[i], "identity/order " + i);
    }

    public static void main(String[] args) throws Exception {
        loader = new DexClassLoader(args[0], args[1], null, FeedFilterProbe.class.getClassLoader());
        Class<?> u = Class.forName("sun.misc.Unsafe");
        Field singleton = u.getDeclaredField("theUnsafe");
        singleton.setAccessible(true);
        unsafe = singleton.get(null);
        allocate = u.getMethod("allocateInstance", Class.class);

        String domain = "com.rumble.domain.feed.domain.domainmodel.video.";
        String dto = "com.rumble.network.dto.video.";
        Object organic = fixture(domain + "VideoEntity");
        Object promoted = fixture(domain + "VideoEntity");
        set(promoted, "R0", fixture(domain + "BoostedEntity"));
        Class<?> search = type("com.rumble.domain.channels.channeldetails.domain.domainmodel.VideoSearchResult");
        Constructor<?> wrapper = search.getConstructor(type(domain + "VideoEntity"));
        Object organicSearch = wrapper.newInstance(organic);
        Object promotedSearch = wrapper.newInstance(promoted);
        Object organicDto = fixture(dto + "Video");
        Object promotedDto = fixture(dto + "Video");
        set(promotedDto, "boosted", fixture(dto + "Boosted"));
        Object unknown = new Object();
        List<Object> mixed = Collections.unmodifiableList(Arrays.asList(
            promoted, organic, promotedSearch, organicSearch, unknown, null, promotedDto, organicDto));
        Method filter = type("local.rumbletv.FeedFilters").getMethod("filter", List.class);
        sameItems((List<?>) filter.invoke(null, mixed), organic, organicSearch, unknown, null, organicDto);
        check(mixed.size() == 8, "input not mutated");
        check(filter.invoke(null, new Object[]{null}) == null, "null list");
        List<Object> ordinary = Arrays.asList(organic, unknown, null);
        check(filter.invoke(null, ordinary) == ordinary, "unchanged list identity");

        Class<?> page = type("w4.H");
        Constructor<?> primary = page.getConstructor(int.class, int.class, Integer.class, List.class);
        Object result = primary.newInstance(17, 91, Integer.valueOf(40), mixed);
        sameItems((List<?>) page.getField("d").get(result), organic, organicSearch, unknown, null, organicDto);
        check(page.getField("e").get(result).equals(40), "mixed nextKey");
        check(page.getField("i").getInt(result) == 17, "itemsBefore");
        check(page.getField("v").getInt(result) == 91, "itemsAfter");
        List<Object> allAds = Arrays.asList(promoted, promotedSearch, promotedDto);
        Object emptyPage = page.getConstructor(List.class, Integer.class).newInstance(allAds, Integer.valueOf(80));
        check(((List<?>) page.getField("d").get(emptyPage)).isEmpty(), "all-promoted page");
        check(page.getField("e").get(emptyPage).equals(80), "empty filtered page retains nextKey");
        Object lastPage = primary.newInstance(0, 0, null, allAds);
        check(page.getField("e").get(lastPage) == null, "last page stays last");
        Object unrelated = primary.newInstance(0, 0, null, ordinary);
        check(page.getField("d").get(unrelated) == ordinary, "unrelated page identity");
        try {
            primary.newInstance(-1, 0, null, ordinary);
            throw new AssertionError("negative count accepted");
        } catch (InvocationTargetException expected) {
            check(expected.getCause() instanceof IllegalArgumentException, "native count validation");
        }

        List<Object> related = Collections.unmodifiableList(Arrays.asList(promotedDto, organicDto));
        set(organicDto, "related", related);
        sameItems((List<?>) type(dto + "Video").getMethod("z").invoke(organicDto), organicDto);
        check(related.size() == 2, "related input not mutated");
        Object relatedData = fixture(dto + "RelatedVideoData");
        set(relatedData, "videos", related);
        List<String> experiments = Arrays.asList("experiment-a", "experiment-b");
        set(relatedData, "experiments", experiments);
        sameItems((List<?>) type(dto + "RelatedVideoData").getMethod("c").invoke(relatedData), organicDto);
        check(type(dto + "RelatedVideoData").getMethod("b").invoke(relatedData) == experiments,
            "experiments untouched");
        if ((Boolean) type("local.rumbletv.HomeFilters").getMethod("isBoosted", Object.class).invoke(null, promotedDto)) {
            Object section = fixture("com.rumble.network.dto.home.HomeSectionDto");
            set(section, "videos", related);
            Method home = section.getClass().getMethod("l");
            sameItems((List<?>) home.invoke(section), organicDto);
            check(related.size() == 2, "Home input not mutated");
            set(section, "videos", Collections.singletonList(promotedDto));
            check(((List<?>) home.invoke(section)).isEmpty(), "all-promoted Home section");
        }
        System.out.println("FeedFilterProbe passed " + assertions + " assertions on actual patched DEX.");
    }
}
