package app.droidforge;
import org.junit.Test;
import static org.junit.Assert.*;
public class DroidForgeModuleRegistryTest {
 @Test public void registryContainsUniqueStableIds(){java.util.HashSet<String> ids=new java.util.HashSet<>();for(int i=0;i<DroidForgeModuleRegistry.size();i++){assertTrue(ids.add(DroidForgeModuleRegistry.idAt(i)));assertFalse(DroidForgeModuleRegistry.labelAt(i).isEmpty());}}
 @Test public void containsKnownAndUnknownModules(){assertTrue(DroidForgeModuleRegistry.contains("git_tools"));assertTrue(DroidForgeModuleRegistry.contains("diagnostics"));assertFalse(DroidForgeModuleRegistry.contains("unknown"));}
}