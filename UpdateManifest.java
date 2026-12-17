import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

/**
 * Regenerates plugins.json from the jars in the release/ folder.
 * Usage (JDK 11+), from the repository root:   java UpdateManifest.java
 * If several versions of the same plugin are in release/, only the highest version is listed.
 */
public class UpdateManifest
{
	public static void main(String[] args) throws Exception
	{
		File dir = new File("release");
		File[] jars = dir.listFiles((d, n) -> n.endsWith(".jar"));
		if (jars == null || jars.length == 0)
		{
			System.err.println("No jars found in ./release (run this from the repository root)");
			System.exit(1);
		}
		Pattern p = Pattern.compile("^(.+)-(\\d+(?:\\.\\d+)*)\\.jar$");
		Map<String, File> best = new TreeMap<>();
		Map<String, String> bestVersion = new HashMap<>();
		for (File jar : jars)
		{
			Matcher m = p.matcher(jar.getName());
			if (!m.matches())
			{
				System.err.println("Skipping " + jar.getName() + " (expected name-1.2.3.jar)");
				continue;
			}
			String id = m.group(1), version = m.group(2);
			if (!best.containsKey(id) || compare(version, bestVersion.get(id)) > 0)
			{
				best.put(id, jar);
				bestVersion.put(id, version);
			}
		}

		StringBuilder sb = new StringBuilder("{\n  \"plugins\": [\n");
		int i = 0;
		for (Map.Entry<String, File> e : best.entrySet())
		{
			File jar = e.getValue();
			Properties props = properties(jar);
			String name = props.getProperty("displayName", e.getKey()).replaceAll("<[^>]*>", "").trim();
			if (props.getProperty("plugins") == null)
			{
				System.err.println("WARNING: " + jar.getName() + " has no runelite-plugin.properties 'plugins=' line; the loader cannot load it");
			}
			sb.append("    {\n")
				.append("      \"id\": ").append(q(e.getKey())).append(",\n")
				.append("      \"name\": ").append(q(name)).append(",\n")
				.append("      \"version\": ").append(q(bestVersion.get(e.getKey()))).append(",\n")
				.append("      \"file\": ").append(q("release/" + jar.getName())).append(",\n")
				.append("      \"sha256\": ").append(q(sha256(jar))).append("\n")
				.append("    }").append(++i < best.size() ? "," : "").append("\n");
		}
		sb.append("  ]\n}\n");
		Files.write(new File("plugins.json").toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
		System.out.println("Wrote plugins.json with " + best.size() + " plugin(s):");
		for (Map.Entry<String, File> e : best.entrySet())
		{
			System.out.println("  " + e.getKey() + " " + bestVersion.get(e.getKey()));
		}
	}

	private static int compare(String a, String b)
	{
		String[] x = a.split("\\."), y = b.split("\\.");
		for (int i = 0; i < Math.max(x.length, y.length); i++)
		{
			int xi = i < x.length ? Integer.parseInt(x[i]) : 0, yi = i < y.length ? Integer.parseInt(y[i]) : 0;
			if (xi != yi)
			{
				return Integer.compare(xi, yi);
			}
		}
		return 0;
	}

	private static Properties properties(File jar) throws Exception
	{
		Properties props = new Properties();
		try (ZipFile z = new ZipFile(jar))
		{
			ZipEntry e = z.getEntry("runelite-plugin.properties");
			if (e != null)
			{
				try (InputStream in = z.getInputStream(e))
				{
					props.load(in);
				}
			}
		}
		return props;
	}

	private static String sha256(File f) throws Exception
	{
		MessageDigest md = MessageDigest.getInstance("SHA-256");
		StringBuilder sb = new StringBuilder();
		for (byte b : md.digest(Files.readAllBytes(f.toPath())))
		{
			sb.append(String.format("%02x", b));
		}
		return sb.toString();
	}

	private static String q(String s)
	{
		return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}
}
