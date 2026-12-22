package app.droidforge;
import org.junit.Test;
import static org.junit.Assert.*;
public class BuildConfigPolicyTest {
 @Test public void extractsAndroidAndGradleValues(){String s="compileSdk 35\nminSdk 26\ntargetSdk 35\nversionCode 24\nversionName '4.3.0'";String out=BuildConfigPolicy.summarize(s,null,null,"distributionUrl=https://services.gradle.org/distributions/gradle-8.7-bin.zip",null);assertTrue(out.contains("compileSdk: 35"));assertTrue(out.contains("versionName: 4.3.0"));assertTrue(out.contains("Gradle wrapper: 8.7"));}
 @Test public void missingValuesAreExplicit(){assertTrue(BuildConfigPolicy.summarize(null,null,null,null,null).contains("Not detected"));}
}