import android.content.SharedPreferences;
import java.lang.reflect.*;
import java.util.*;
import dalvik.system.DexClassLoader;

/** Checks production type bridges and filtering against an actual patched TV APK. */
public final class FilterRulesProbe {
    private static ClassLoader loader;
    private static Object unsafe;
    private static Method allocate, hidden, pageFilter, homeFilter;
    private static int checks;
    static final class Prefs implements SharedPreferences {
        final Map<String,String> values = new HashMap<>();
        public Map<String,?> getAll(){return values;}
        public String getString(String k,String d){return values.containsKey(k)?values.get(k):d;}
        public Set<String> getStringSet(String k,Set<String>d){return d;}
        public int getInt(String k,int d){return d;}
        public long getLong(String k,long d){return d;}
        public float getFloat(String k,float d){return d;}
        public boolean getBoolean(String k,boolean d){return d;}
        public boolean contains(String k){return values.containsKey(k);}
        public Editor edit(){throw new UnsupportedOperationException();}
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l){}
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l){}
    }
    static Class<?> type(String name)throws Exception{return loader.loadClass(name);}
    static Object fixture(String name)throws Exception{return allocate.invoke(unsafe,type(name));}
    static void set(Object obj,String name,Object value)throws Exception{
        Field f=obj.getClass().getDeclaredField(name);f.setAccessible(true);f.set(obj,value);
    }
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    static boolean hides(Object item)throws Exception{return (Boolean)hidden.invoke(null,item);}
    public static void main(String[] args)throws Exception{
        loader=new DexClassLoader(args[0],args[1],null,FilterRulesProbe.class.getClassLoader());
        Class<?> u=Class.forName("sun.misc.Unsafe");Field f=u.getDeclaredField("theUnsafe");f.setAccessible(true);
        unsafe=f.get(null);allocate=u.getMethod("allocateInstance",Class.class);
        Prefs prefs=new Prefs();Field settings=type("local.rumbletv.RuntimeSettings").getDeclaredField("preferences");
        settings.setAccessible(true);settings.set(null,prefs);
        hidden=type("local.rumbletv.StreamFilters").getMethod("hidden",Object.class);
        pageFilter=type("local.rumbletv.FeedFilters").getMethod("filter",List.class);
        homeFilter=type("com.rumble.network.dto.home.HomeSectionDto").getMethod("l");
        String domain="com.rumble.domain.feed.domain.domainmodel.";
        String dto="com.rumble.network.dto.";
        Object video=fixture(domain+"video.VideoEntity");set(video,"I","Example Channel");set(video,"O","A SPACE update");
        set(video,"k0",Arrays.asList("Astronomy","Stars"));
        Object category=type(domain+"category.VideoCategoryEntity").getConstructor(String.class,String.class).newInstance("science","Science");
        set(video,"l0",new ArrayList<>(Arrays.asList(category)));
        Object videoDto=fixture(dto+"video.Video"),source=fixture(dto+"video.VideoSource");
        set(source,"name","Example Channel");set(videoDto,"videoSource",source);set(videoDto,"title","A SPACE update");
        set(videoDto,"tags",Arrays.asList("Astronomy","Stars"));
        Object categories=fixture(dto+"categories.Categories"),categoryDto=fixture(dto+"categories.VideoCategory");
        set(categoryDto,"title","Science");set(categories,"secondary",categoryDto);set(videoDto,"categories",categories);
        Class<?> wrapper=type("com.rumble.domain.channels.channeldetails.domain.domainmodel.VideoSearchResult");
        Object result=wrapper.getConstructor(type(domain+"video.VideoEntity")).newInstance(video);
        Object unknown=new Object();
        check(!hides(video)&&!hides(videoDto)&&!hides(result),"empty rules keep videos");
        for(String key:Arrays.asList("hidden_channels","hidden_categories","hidden_words")){
            prefs.values.clear();prefs.values.put(key,key.equals("hidden_channels")?"other, EXAMPLE CHANNEL":key.equals("hidden_categories")?"sports\n science":"space");
            check(hides(video)&&hides(videoDto)&&hides(result),"domain/DTO/search rules "+key);
            check(!hides(unknown)&&!hides(null),"unknown/null passthrough");
        }
        prefs.values.put("hidden_words","astronomy");check(hides(video)&&hides(videoDto),"tag match");
        prefs.values.clear();prefs.values.put("hidden_channels","Example");check(!hides(video)&&!hides(videoDto),"channel exact, not substring");
        prefs.values.clear();prefs.values.put("hidden_categories","Sci");check(!hides(video),"category exact");
        prefs.values.clear();prefs.values.put("hidden_words",".*");check(!hides(video),"literal, not regex");
        Locale original=Locale.getDefault();Locale.setDefault(new Locale("tr","TR"));
        prefs.values.put("hidden_words","SCIENCE, SPACE");check(hides(video),"locale-independent case");Locale.setDefault(original);
        List<Object> mixed=Collections.unmodifiableList(Arrays.asList(unknown,video,null,result,videoDto));
        List<?> kept=(List<?>)pageFilter.invoke(null,mixed);check(kept.size()==2&&kept.get(0)==unknown&&kept.get(1)==null,"mixed filtering order");
        check(mixed.size()==5,"immutable input unchanged");
        Class<?> page=type("w4.H");Object empty=page.getConstructor(List.class,Integer.class).newInstance(Arrays.asList(video,result),40);
        check(((List<?>)page.getField("d").get(empty)).isEmpty()&&page.getField("e").get(empty).equals(40),"all-hidden page keeps next key");
        Object section=fixture(dto+"home.HomeSectionDto");set(section,"videos",Collections.singletonList(videoDto));
        check(((List<?>)homeFilter.invoke(section)).isEmpty(),"initial Home shares rules");
        Object unrelated=fixture(dto+"video.Video");set(videoDto,"related",Arrays.asList(videoDto,unrelated));
        check(((List<?>)type(dto+"video.Video").getMethod("z").invoke(videoDto)).size()==1,"related shares rules");
        prefs.values.clear();check(pageFilter.invoke(null,mixed)==mixed,"clear rules restores original list");
        check(((List<?>)homeFilter.invoke(section)).size()==1,"cleared rules restore Home");
        System.out.println("FilterRulesProbe passed "+checks+" assertions on actual patched DEX.");
    }
}
